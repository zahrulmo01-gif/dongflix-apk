package com.dongflix

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object TelegramReportHelper {
    private const val FIREBASE_SETTINGS_URL =
        "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app/settings.json"
    private const val FALLBACK_TOKEN = "9267448781:AAH2nBl4ajhCtTV1xg8_xi9-Qp05VU7kgVA"
    private const val FALLBACK_CHAT_ID = "1163053213"
    private const val PREF_NAME = "dongflix_tg_cfg"

    fun interface ReportCallback {
        fun onResult(success: Boolean)
    }

    @JvmStatic
    fun sendMessage(ctx: Context?, text: String?, callback: ReportCallback?) {
        Thread {
            var ok = false
            try {
                var token = FALLBACK_TOKEN
                var chatId = FALLBACK_CHAT_ID
                if (ctx != null) {
                    val sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    val cachedTok = sp.getString("telebot_token", "") ?: ""
                    val cachedChat = sp.getString("chat_id", "") ?: ""
                    if (cachedTok.isNotEmpty()) token = cachedTok
                    if (cachedChat.isNotEmpty()) chatId = cachedChat
                }

                try {
                    val cfgConn = URL(FIREBASE_SETTINGS_URL).openConnection() as HttpURLConnection
                    cfgConn.requestMethod = "GET"
                    cfgConn.connectTimeout = 6000
                    cfgConn.readTimeout = 6000
                    if (cfgConn.responseCode in 200..299) {
                        val sb = StringBuilder()
                        BufferedReader(InputStreamReader(cfgConn.inputStream, "UTF-8")).use { br ->
                            var line: String?
                            while (br.readLine().also { line = it } != null) {
                                sb.append(line)
                            }
                        }
                        val obj = JSONObject(sb.toString())
                        val fbToken = obj.optString("telebot_token", "").trim()
                        val fbChat = obj.optString("chat_id", "").trim()
                        if (fbToken.isNotEmpty()) token = fbToken
                        if (fbChat.isNotEmpty()) chatId = fbChat
                        if (ctx != null) {
                            ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                                .putString("telebot_token", token)
                                .putString("chat_id", chatId)
                                .apply()
                        }
                    }
                    cfgConn.disconnect()
                } catch (_: Exception) {
                }

                var body = text ?: ""
                if (body.length > 3800) {
                    body = body.substring(0, 3800) + "\n\n...(terpotong)"
                }
                val url = URL("https://api.telegram.org/bot$token/sendMessage")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 12000
                conn.readTimeout = 12000
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")

                val postData = "chat_id=${URLEncoder.encode(chatId, "UTF-8")}&text=${URLEncoder.encode(body, "UTF-8")}"
                conn.outputStream.use { os ->
                    os.write(postData.toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                val code = conn.responseCode
                conn.disconnect()
                ok = code in 200..299
            } catch (_: Exception) {
            }

            val finalOk = ok
            if (callback != null) {
                Handler(Looper.getMainLooper()).post {
                    callback.onResult(finalOk)
                }
            }
        }.start()
    }
}
