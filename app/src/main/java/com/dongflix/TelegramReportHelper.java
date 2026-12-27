package com.dongflix;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import org.json.JSONObject;

public class TelegramReportHelper {

	private static final String FIREBASE_SETTINGS_URL =
		"https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app/settings.json";
	private static final String FALLBACK_TOKEN = "9267448781:AAH2nBl4ajhCtTV1xg8_xi9-Qp05VU7kgVA";
	private static final String FALLBACK_CHAT_ID = "1163053213";
	private static final String PREF_NAME = "dongflix_tg_cfg";
	public static final String ADMIN_EMAIL = "zahrulms01@gmail.com";
	public static final String REPORT_CARD_PREFIX = "[REPORT_CARD]";

	public interface ReportCallback {
		void onResult(boolean success);
	}

	public static String getReportPreview(String rawMessage) {
		if (rawMessage == null) return "Laporan baru";
		String body = rawMessage.startsWith(REPORT_CARD_PREFIX)
			? rawMessage.substring(REPORT_CARD_PREFIX.length()).trim()
			: rawMessage.trim();
		String title = "Laporan Baru";
		String extra = "";
		String[] lines = body.split("\\r?\\n");
		for (String rawLine : lines) {
			String line = rawLine.trim();
			if (line.isEmpty()) continue;
			if (!line.contains(":") && "Laporan Baru".equals(title)) {
				title = prettifyReportTitle(line);
				continue;
			}
			int colon = line.indexOf(':');
			if (colon > 0 && extra.isEmpty()) {
				String key = line.substring(0, colon).trim().toLowerCase(java.util.Locale.US);
				String val = line.substring(colon + 1).trim();
				if (!val.isEmpty() && !"-".equals(val) && (key.equals("judul") || key.equals("alasan") || key.equals("pengirim") || key.equals("dilaporkan") || key.equals("nama") || key.equals("isi pesan"))) {
					extra = val;
				}
			}
		}
		return extra.isEmpty() ? title : (title + " • " + extra);
	}

	public static String prettifyReportTitle(String rawTitle) {
		if (rawTitle == null || rawTitle.trim().isEmpty()) return "Laporan Baru";
		String low = rawTitle.trim().toLowerCase(java.util.Locale.US);
		if (low.contains("episode")) return "Laporan Episode";
		if (low.contains("komentar")) return "Laporan Komentar";
		if (low.contains("pesan") || low.contains("chat")) return "Laporan Pesan";
		if (low.contains("pengguna") || low.contains("user") || low.contains("profil")) return "Laporan Pengguna";
		if (low.contains("donasi") || low.contains("donation")) return "Laporan Donasi";
		if (low.contains("crash") || low.contains("error") || low.contains("log")) return "Laporan Error";
		String cleaned = rawTitle.replace("DONGFLIX", "").trim();
		return cleaned.isEmpty() ? "Laporan Baru" : cleaned;
	}

	private static void sendAdminReportCard(String rawText) {
		try {
			if (rawText == null || rawText.trim().isEmpty()) return;
			String sender = "sistem@dongflix.app";
			try {
				com.google.firebase.auth.FirebaseUser fu = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
				if (fu != null && fu.getEmail() != null && !fu.getEmail().trim().isEmpty()) {
					sender = fu.getEmail().trim().toLowerCase(java.util.Locale.US);
				}
			} catch (Throwable ignored) {}
			String content = rawText.trim();
			if (content.length() > 3000) {
				content = content.substring(0, 3000) + "\n...(terpotong)";
			}
			String payload = REPORT_CARD_PREFIX + "\n" + content;
			FeedStorageConfig.sendPrivateMessageToSupabase(sender, ADMIN_EMAIL, payload, "", null);
		} catch (Throwable ignored) {}
	}

	public static void sendMessage(final Context ctx, final String text, final ReportCallback callback) {
		// Mirror report into admin's private chat as a structured report card
		sendAdminReportCard(text);

		new Thread(new Runnable() {
			@Override
			public void run() {
				boolean ok = false;
				try {
					String token = FALLBACK_TOKEN;
					String chatId = FALLBACK_CHAT_ID;
					if (ctx != null) {
						SharedPreferences sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
						String cachedTok = sp.getString("telebot_token", "");
						String cachedChat = sp.getString("chat_id", "");
						if (!cachedTok.isEmpty()) token = cachedTok;
						if (!cachedChat.isEmpty()) chatId = cachedChat;
					}

					// Fetch latest settings/telebot_token and settings/chat_id from Firebase
					try {
						HttpURLConnection cfgConn = (HttpURLConnection) new URL(FIREBASE_SETTINGS_URL).openConnection();
						cfgConn.setRequestMethod("GET");
						cfgConn.setConnectTimeout(6000);
						cfgConn.setReadTimeout(6000);
						if (cfgConn.getResponseCode() >= 200 && cfgConn.getResponseCode() < 300) {
							BufferedReader br = new BufferedReader(new InputStreamReader(cfgConn.getInputStream(), "UTF-8"));
							StringBuilder sb = new StringBuilder();
							String line;
							while ((line = br.readLine()) != null) sb.append(line);
							br.close();
							JSONObject obj = new JSONObject(sb.toString());
							String fbToken = obj.optString("telebot_token", "").trim();
							String fbChat = obj.optString("chat_id", "").trim();
							if (!fbToken.isEmpty()) token = fbToken;
							if (!fbChat.isEmpty()) chatId = fbChat;
							if (ctx != null) {
								ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
									.putString("telebot_token", token)
									.putString("chat_id", chatId)
									.apply();
							}
						}
						cfgConn.disconnect();
					} catch (Exception ignored) {}

					String body = text != null ? text : "";
					if (body.length() > 3800) {
						body = body.substring(0, 3800) + "\n\n...(terpotong)";
					}
					URL url = new URL("https://api.telegram.org/bot" + token + "/sendMessage");
					HttpURLConnection conn = (HttpURLConnection) url.openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(12000);
					conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");

					String postData = "chat_id=" + URLEncoder.encode(chatId, "UTF-8")
						+ "&text=" + URLEncoder.encode(body, "UTF-8");
					OutputStream os = conn.getOutputStream();
					os.write(postData.getBytes("UTF-8"));
					os.flush();
					os.close();

					int code = conn.getResponseCode();
					conn.disconnect();
					ok = (code >= 200 && code < 300);
				} catch (Exception ignored) {}

				final boolean finalOk = ok;
				if (callback != null) {
					new Handler(Looper.getMainLooper()).post(new Runnable() {
						@Override
						public void run() {
							callback.onResult(finalOk);
						}
					});
				}
			}
		}).start();
	}
}
