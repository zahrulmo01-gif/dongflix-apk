package com.dongflix

import android.net.Uri
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.regex.Pattern

object StreamExtractorHelper {

    interface ExtractionCallback {
        fun onSuccess(qualityLabels: ArrayList<String>, streamUrls: ArrayList<String>, referer: String, dmCookie: String)
        fun onNeedSniffer(snifferUrl: String, referer: String)
    }

    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

    @JvmStatic
    fun normalizeResolutionToP(raw: String?): String {
        if (raw == null) return "720p"
        val s = raw.trim().lowercase(Locale.US)
        if (s.isEmpty()) return "720p"
        if (s == "auto" || s == "hls" || s == "master") return "Auto"

        when (s) {
            "mobile", "ultra_low" -> return "144p"
            "lowest", "very_low" -> return "240p"
            "low" -> return "360p"
            "medium", "sd", "standard" -> return "480p"
            "high", "hd" -> return "720p"
            "full", "fullhd", "full hd", "fhd" -> return "1080p"
            "2k", "qhd", "quad" -> return "1440p"
            "4k", "uhd", "ultra" -> return "2160p"
        }

        val mp = Pattern.compile("(?<![0-9])(\\d{3,4})p").matcher(s)
        if (mp.find()) {
            try {
                var v = mp.group(1)!!.toInt()
                if (v == 380) v = 360
                if (v in 144..4320) return "${v}p"
            } catch (_: Exception) {
            }
        }

        val m = Pattern.compile("(?<![0-9])(2160|1440|1080|720|540|480|380|360|240|144)(?![0-9])").matcher(s)
        if (m.find()) {
            var num = m.group(1)!!
            if ("380" == num) num = "360"
            return "${num}p"
        }

        if (s.length <= 8) {
            val digitsOnly = s.replace(Regex("[^0-9]"), "")
            if (digitsOnly.isNotEmpty() && digitsOnly.length <= 4) {
                try {
                    val value = digitsOnly.toInt()
                    if (value in 144..4320) return "${value}p"
                } catch (_: Exception) {
                }
            }
        }
        return "720p"
    }

    @JvmStatic
    fun extract(server: String?, targetUrl: String?, rawCallback: ExtractionCallback?) {
        if (targetUrl.isNullOrBlank() || rawCallback == null) return

        var cleanUrl = targetUrl.trim()
        if (cleanUrl.startsWith("//")) {
            cleanUrl = "https:$cleanUrl"
        } else if (!cleanUrl.startsWith("http")) {
            cleanUrl = "https://$cleanUrl"
        }

        val finalTargetUrl = cleanUrl
        val serverKey = server?.trim()?.lowercase(Locale.US) ?: ""
        val lowerUrl = finalTargetUrl.lowercase(Locale.US)
        val mainHandler = Handler(Looper.getMainLooper())
        val callback = onceOnly(rawCallback)
        val type = detectServer(serverKey, lowerUrl)

        if ("ok" != type && "okdirect" != type) {
            val embedUrl = buildEmbedUrlForNonOk(type, finalTargetUrl)
            val ref = getRefererForType(type, finalTargetUrl)
            postSniffer(mainHandler, callback, embedUrl, ref)
            return
        }

        Thread {
            try {
                if ("okdirect" == type) {
                    val names = ArrayList<String>()
                    val urls = ArrayList<String>()
                    addUniqueQuality(names, urls, "720p", finalTargetUrl)
                    postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", "")
                } else {
                    extractOkRu(finalTargetUrl, mainHandler, callback)
                }
            } catch (_: Throwable) {
                postSniffer(mainHandler, callback, finalTargetUrl, "https://ok.ru/")
            }
        }.start()
    }

    private fun buildEmbedUrlForNonOk(type: String, url: String): String {
        if ("daily" == type) {
            try {
                val parsedUri = Uri.parse(url)
                var dailyId = ""
                val playerId = "xid0t"
                val qId = parsedUri.getQueryParameter("id")
                val qVideo = parsedUri.getQueryParameter("video")
                if (!qId.isNullOrBlank()) {
                    dailyId = qId.trim()
                } else if (!qVideo.isNullOrBlank()) {
                    dailyId = qVideo.trim()
                } else if (url.contains("/video/")) {
                    val parts = url.split("/video/")
                    if (parts.size > 1) dailyId = parts[1].split(Regex("[?&#_/]"))[0].trim()
                } else if (url.contains("dai.ly/")) {
                    val parts = url.split("dai.ly/")
                    if (parts.size > 1) dailyId = parts[1].split(Regex("[?&#]"))[0].trim()
                }
                if (dailyId.isNotEmpty()) {
                    return "https://geo.dailymotion.com/player/$playerId.html?video=${Uri.encode(dailyId)}"
                }
            } catch (_: Exception) {
            }
        }
        return url
    }

    private fun getRefererForType(type: String, url: String): String {
        return when (type) {
            "daily" -> "https://geo.dailymotion.com/"
            "dtube" -> "https://d.tube/"
            "rumble" -> "https://rumble.com/"
            "odysee" -> "https://odysee.com/"
            else -> url
        }
    }

    private fun detectServer(serverKey: String, lowerUrl: String): String {
        var host = ""
        try {
            host = Uri.parse(lowerUrl).host ?: ""
        } catch (_: Exception) {
        }

        if (host.contains("okcdn") || host.contains("mycdn.me")) return "okdirect"
        if (host == "ok.ru" || host.endsWith(".ok.ru") || host.contains("odnoklassniki")) return "ok"
        if (host.contains("dailymotion") || host == "dai.ly" || lowerUrl.contains("dongflix-dailymotion")) return "daily"
        if (host == "d.tube" || host.endsWith(".d.tube")) return "dtube"
        if (host == "rumble.com" || host.endsWith(".rumble.com")) return "rumble"
        if (host.endsWith("odysee.com") || host.endsWith("odycdn.com") || host.contains("lbryplayer")) return "odysee"

        if (serverKey.matches(Regex("^ok($|[^a-z].*|ru.*)")) || serverKey.contains("odnoklassniki") || serverKey.contains("df server")) return "ok"
        if (serverKey.contains("daily")) return "daily"
        if (serverKey.contains("d-tube") || serverKey.contains("dtube")) return "dtube"
        if (serverKey.contains("rumble")) return "rumble"
        if (serverKey.contains("odysee")) return "odysee"
        return "generic"
    }

    private fun onceOnly(cb: ExtractionCallback): ExtractionCallback {
        val done = AtomicBoolean(false)
        return object : ExtractionCallback {
            override fun onSuccess(qualityLabels: ArrayList<String>, streamUrls: ArrayList<String>, referer: String, dmCookie: String) {
                if (done.compareAndSet(false, true)) cb.onSuccess(qualityLabels, streamUrls, referer, dmCookie)
            }

            override fun onNeedSniffer(snifferUrl: String, referer: String) {
                if (done.compareAndSet(false, true)) cb.onNeedSniffer(snifferUrl, referer)
            }
        }
    }

    private fun extractOkId(url: String): String {
        var m = Pattern.compile("(?:videoembed|video|live)/(\\d+)").matcher(url)
        if (m.find()) return m.group(1) ?: ""
        m = Pattern.compile("[?&](?:mid|id|video)=(\\d+)").matcher(url)
        if (m.find()) return m.group(1) ?: ""
        m = Pattern.compile("(\\d{6,})").matcher(url)
        if (m.find()) return m.group(1) ?: ""
        return ""
    }

    private fun extractOkRu(finalTargetUrl: String, mainHandler: Handler, callback: ExtractionCallback) {
        val vidId = extractOkId(finalTargetUrl)
        val embedUrl = if (vidId.isNotEmpty()) "https://ok.ru/videoembed/$vidId" else finalTargetUrl

        val names = ArrayList<String>()
        val urls = ArrayList<String>()
        var cookie = ""
        var hls = ""

        val pages = ArrayList<String>()
        pages.add(embedUrl)
        if (vidId.isNotEmpty()) pages.add("https://ok.ru/video/$vidId")

        for (page in pages) {
            if (urls.isNotEmpty()) break
            try {
                val r = fetchHttp(page, "https://ok.ru/", true)
                if (cookie.isEmpty() && r.cookie.isNotEmpty()) cookie = r.cookie
                val foundHls = parseOkHtml(r.body, names, urls)
                if (hls.isEmpty()) hls = foundHls
            } catch (_: Exception) {
            }
        }

        if (urls.isEmpty() && vidId.isNotEmpty()) {
            try {
                val api = postHttp(
                    "https://ok.ru/dk?cmd=videoPlayerMetadata",
                    "cmd=videoPlayerMetadata&mid=$vidId",
                    "application/x-www-form-urlencoded",
                    "https://ok.ru/"
                )
                if (api.isNotBlank()) {
                    val foundHls = parseOkMetadata(JSONObject(api), names, urls)
                    if (hls.isEmpty()) hls = foundHls
                }
            } catch (_: Exception) {
            }
        }

        if (urls.isEmpty() && hls.isNotEmpty()) {
            addUniqueQuality(names, urls, "Auto", hls)
        }

        if (urls.isNotEmpty()) {
            postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", cookie)
        } else {
            postSniffer(mainHandler, callback, embedUrl, "https://ok.ru/")
        }
    }

    private fun parseOkHtml(html: String?, names: ArrayList<String>, urls: ArrayList<String>): String {
        var hls = ""
        if (html.isNullOrEmpty()) return hls

        val m = Pattern.compile("data-options=([\"'])(.*?)\\1", Pattern.DOTALL).matcher(html)
        while (m.find()) {
            val raw = m.group(2) ?: continue
            if (!raw.contains("flashvars") && !raw.contains("metadata")) continue
            try {
                val opt = JSONObject(htmlUnescape(raw))
                val foundHls = parseOkOptions(opt, names, urls)
                if (hls.isEmpty()) hls = foundHls
                if (urls.isNotEmpty()) break
            } catch (_: Exception) {
            }
        }

        val unescaped = htmlUnescape(html.replace("\\/", "/").replace("\\u0026", "&"))

        if (hls.isEmpty()) {
            val mh = Pattern.compile("\"(?:hlsMasterPlaylistUrl|hlsManifestUrl|ondemandHls)\"\\s*:\\s*\"(https?://[^\"]+)\"").matcher(unescaped)
            if (mh.find()) hls = cleanUrl(mh.group(1))
        }

        if (urls.isEmpty()) {
            val mJson = Pattern.compile("\"url\"\\s*:\\s*\"(https?://[^\"]*(?:okcdn\\.ru|mycdn\\.me)[^\"]*)\"").matcher(unescaped)
            while (mJson.find()) {
                val u = cleanUrl(mJson.group(1))
                if (!urls.contains(u)) addUniqueQuality(names, urls, guessLabel(u, names.size), u)
                if (urls.size >= 6) break
            }
        }

        if (urls.isEmpty()) {
            val mOk = Pattern.compile("(https?://[^\"'\\s<>\\\\]*(?:okcdn\\.ru|mycdn\\.me)[^\"'\\s<>\\\\]*)").matcher(unescaped)
            while (mOk.find()) {
                val u = cleanUrl(mOk.group(1))
                if (!urls.contains(u)) addUniqueQuality(names, urls, guessLabel(u, names.size), u)
                if (urls.size >= 6) break
            }
        }
        return hls
    }

    private fun parseOkOptions(opt: JSONObject, names: ArrayList<String>, urls: ArrayList<String>): String {
        val fv = opt.optJSONObject("flashvars")
        val mObj: Any? = when {
            fv != null && fv.has("metadata") -> fv.opt("metadata")
            opt.has("metadata") -> opt.opt("metadata")
            else -> null
        }

        var hls = ""
        if (mObj != null) {
            val md = toJsonObject(mObj)
            if (md != null) hls = parseOkMetadata(md, names, urls)
        }
        if (hls.isEmpty() && fv != null) {
            hls = cleanUrl(
                firstNonEmpty(
                    fv.optString("hlsMasterPlaylistUrl", ""),
                    fv.optString("hlsManifestUrl", ""),
                    fv.optString("ondemandHls", "")
                )
            )
        }
        return hls
    }

    private fun parseOkMetadata(md: JSONObject, names: ArrayList<String>, urls: ArrayList<String>): String {
        val videos = md.optJSONArray("videos")
        if (videos != null) {
            for (k in 0 until videos.length()) {
                val v = videos.optJSONObject(k) ?: continue
                val u = cleanUrl(v.optString("url", ""))
                if (u.isEmpty()) continue
                addUniqueQuality(names, urls, normalizeResolutionToP(v.optString("name", "")), u)
            }
        }
        return cleanUrl(
            firstNonEmpty(
                md.optString("hlsMasterPlaylistUrl", ""),
                md.optString("hlsManifestUrl", ""),
                md.optString("ondemandHls", "")
            )
        )
    }

    private fun toJsonObject(o: Any): JSONObject? {
        if (o is JSONObject) return o
        return try {
            JSONObject(o.toString())
        } catch (_: Exception) {
            null
        }
    }

    private fun guessLabel(u: String, index: Int): String {
        val m = Pattern.compile("(?<![0-9])(\\d{3,4})p(?![a-z0-9])").matcher(u)
        if (m.find()) return normalizeResolutionToP("${m.group(1)}p")
        val resOrder = arrayOf("1080p", "720p", "480p", "360p", "240p", "144p")
        return resOrder[minOf(index, resOrder.size - 1)]
    }

    private fun addUniqueQuality(names: ArrayList<String>, urls: ArrayList<String>, label: String, url: String?) {
        if (url.isNullOrBlank()) return
        val cleanLabel = if ("Auto".equals(label.trim(), ignoreCase = true)) "Auto" else normalizeResolutionToP(label)
        val existingIdx = names.indexOf(cleanLabel)
        if (existingIdx >= 0) {
            urls[existingIdx] = url
        } else {
            names.add(cleanLabel)
            urls.add(url)
        }
    }

    private fun qualityValue(label: String?): Int {
        if (label == null || "Auto".equals(label.trim(), ignoreCase = true)) return 999999
        return try {
            label.replace("p", "").replace(Regex("[^0-9]"), "").toInt()
        } catch (_: Exception) {
            0
        }
    }

    private fun sortQualities(names: ArrayList<String>, urls: ArrayList<String>) {
        if (names.size != urls.size) return
        for (i in 1 until names.size) {
            val n = names[i]
            val u = urls[i]
            val valNum = qualityValue(n)
            var j = i - 1
            while (j >= 0 && qualityValue(names[j]) > valNum) {
                names[j + 1] = names[j]
                urls[j + 1] = urls[j]
                j--
            }
            names[j + 1] = n
            urls[j + 1] = u
        }
    }

    private fun cleanUrl(u: String?): String {
        if (u == null) return ""
        var r = u.trim().replace("\\/", "/").replace("\\u0026", "&").replace("&amp;", "&")
        if (r.startsWith("//")) r = "https:$r"
        return r
    }

    private fun htmlUnescape(s: String): String {
        return s.replace("&quot;", "\"").replace("&#34;", "\"")
            .replace("&#39;", "'").replace("&#x27;", "'")
            .replace("&lt;", "<").replace("&gt;", ">")
            .replace("&amp;", "&")
    }

    private fun firstNonEmpty(vararg values: String?): String {
        for (v in values) {
            if (!v.isNullOrBlank() && "null" != v) return v
        }
        return ""
    }

    private fun postSuccess(
        handler: Handler,
        callback: ExtractionCallback,
        names: ArrayList<String>,
        urls: ArrayList<String>,
        referer: String,
        cookie: String
    ) {
        sortQualities(names, urls)
        handler.post { callback.onSuccess(names, urls, referer, cookie) }
    }

    private fun postSniffer(
        handler: Handler,
        callback: ExtractionCallback,
        snifferUrl: String,
        referer: String
    ) {
        handler.post { callback.onNeedSniffer(snifferUrl, referer) }
    }

    private class HttpFetchResult(body: String?, cookie: String?) {
        val body: String = body ?: ""
        val cookie: String = cookie ?: ""
    }

    private fun fetchHttp(targetUrl: String, referer: String?, saveCookies: Boolean): HttpFetchResult {
        var currentUrl = targetUrl
        val jar = LinkedHashMap<String, String>()

        for (redirectCount in 0 until 6) {
            val url = URL(currentUrl)
            val conn = url.openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "GET"
                conn.connectTimeout = 6500
                conn.readTimeout = 6500
                conn.instanceFollowRedirects = false
                conn.setRequestProperty("User-Agent", UA)
                conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8")
                if (!referer.isNullOrEmpty()) conn.setRequestProperty("Referer", referer)
                if (jar.isNotEmpty()) conn.setRequestProperty("Cookie", joinCookies(jar))

                val code = conn.responseCode
                collectCookies(conn, jar)

                if (code == HttpURLConnection.HTTP_MOVED_TEMP || code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_SEE_OTHER || code == 307 || code == 308
                ) {
                    val loc = conn.getHeaderField("Location")
                    if (loc.isNullOrEmpty()) break
                    currentUrl = URL(url, loc).toString()
                    continue
                }

                val body = if (code in 200..299) readAll(conn.inputStream) else ""
                return HttpFetchResult(body, if (saveCookies) joinCookies(jar) else "")
            } finally {
                conn.disconnect()
            }
        }
        return HttpFetchResult("", if (saveCookies) joinCookies(jar) else "")
    }

    private fun collectCookies(conn: HttpURLConnection, jar: MutableMap<String, String>) {
        val hf = conn.headerFields ?: return
        for ((key, value) in hf) {
            if (key == null || !key.equals("Set-Cookie", ignoreCase = true) || value == null) continue
            for (c in value) {
                val main = c.split(";")[0]
                val eq = main.indexOf('=')
                if (eq > 0) jar[main.substring(0, eq).trim()] = main.substring(eq + 1).trim()
            }
        }
    }

    private fun joinCookies(jar: Map<String, String>): String {
        return jar.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    private fun readAll(input: InputStream): String {
        BufferedReader(InputStreamReader(input, "UTF-8")).use { reader ->
            val sb = StringBuilder()
            val buf = CharArray(8192)
            var n: Int
            while (reader.read(buf).also { n = it } != -1) {
                sb.append(buf, 0, n)
                if (sb.length > 2500000) break
            }
            return sb.toString()
        }
    }

    private fun postHttp(apiUrl: String, payload: String, contentType: String, referer: String?): String {
        val url = URL(apiUrl)
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 6500
            conn.readTimeout = 6500
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", contentType)
            conn.setRequestProperty("Accept", "application/json,*/*;q=0.8")
            conn.setRequestProperty("User-Agent", UA)
            if (!referer.isNullOrEmpty()) {
                conn.setRequestProperty("Referer", referer)
                val r = URL(referer)
                conn.setRequestProperty("Origin", "${r.protocol}://${r.host}")
            }

            conn.outputStream.use { os ->
                os.write(payload.toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val respCode = conn.responseCode
            if (respCode !in 200..299) return ""
            return readAll(conn.inputStream)
        } finally {
            conn.disconnect()
        }
    }
}
