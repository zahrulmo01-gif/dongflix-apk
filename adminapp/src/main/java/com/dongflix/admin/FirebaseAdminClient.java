package com.dongflix.admin;

import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public final class FirebaseAdminClient {

	public static final String DB_URL =
		"https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
	private static final Handler MAIN = new Handler(Looper.getMainLooper());

	public static class PendingDonation {
		public final String userKey;
		public final String orderId;
		public final String name;
		public final String email;
		public final long nominal;
		public final long timestamp;
		public final long prevDonaturNominal;

		PendingDonation(String userKey, String orderId, String name, String email, long nominal, long timestamp, long prevDonaturNominal) {
			this.userKey = userKey;
			this.orderId = orderId;
			this.name = name;
			this.email = email;
			this.nominal = nominal;
			this.timestamp = timestamp;
			this.prevDonaturNominal = prevDonaturNominal;
		}
	}

	public interface MatchCallback {
		void onResult(boolean approved, PendingDonation matched, String message);
	}

	public interface ListCallback {
		void onResult(List<PendingDonation> items, String error);
	}

	private FirebaseAdminClient() {}

	public static String formatRupiah(long amount) {
		return "Rp " + NumberFormat.getNumberInstance(new Locale("id", "ID")).format(Math.max(0L, amount));
	}

	public static void findAndApprovePendingDonation(final long nominal, final String sourceLabel, final MatchCallback cb) {
		EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String json = httpGet(DB_URL + "/users.json");
					if (json == null || json.equals("null")) {
						postMatch(cb, false, null, "Data users kosong di Firebase");
						return;
					}
					JSONObject users = new JSONObject(json);
					List<PendingDonation> candidates = new ArrayList<>();
					collectPending(users, candidates);

					PendingDonation matched = null;
					for (PendingDonation d : candidates) {
						if (d.nominal == nominal) {
							matched = d;
							break;
						}
					}

					if (matched == null) {
						postMatch(cb, false, null, "Tidak ada donasi menunggu dengan nominal " + formatRupiah(nominal));
						return;
					}

					long now = System.currentTimeMillis();
					JSONObject donPatch = new JSONObject();
					donPatch.put("status", "verified");
					donPatch.put("verifiedAt", now);
					donPatch.put("verifiedBy", "shopeepay_auto");
					donPatch.put("source", sourceLabel != null ? sourceLabel : "ShopeePay");

					String encUser = URLEncoder.encode(matched.userKey, "UTF-8").replace("%2C", ",");
					httpPatch(DB_URL + "/users/" + encUser + "/donations/" + matched.orderId + ".json", donPatch.toString());

					JSONObject userPatch = new JSONObject();
					userPatch.put("isDonatur", true);
					userPatch.put("donaturNominal", matched.prevDonaturNominal + matched.nominal);
					httpPatch(DB_URL + "/users/" + encUser + ".json", userPatch.toString());

					sendTelegramNotice(
						"✅ *Donasi Disetujui Otomatis (ShopeePay)*\n"
							+ "ID: `#" + matched.orderId + "`\n"
							+ "Nama: " + matched.name + "\n"
							+ "Email: " + matched.email + "\n"
							+ "Nominal: " + formatRupiah(matched.nominal)
					);

					postMatch(cb, true, matched, "Disetujui otomatis: " + matched.name + " (#" + matched.orderId + ")");
				} catch (Exception e) {
					postMatch(cb, false, null, "Error Firebase: " + e.getMessage());
				}
			}
		});
	}

	public static void fetchPendingDonations(final ListCallback cb) {
		EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String json = httpGet(DB_URL + "/users.json");
					final List<PendingDonation> out = new ArrayList<>();
					if (json != null && !json.equals("null")) {
						collectPending(new JSONObject(json), out);
					}
					MAIN.post(new Runnable() {
						@Override public void run() {
							if (cb != null) cb.onResult(out, null);
						}
					});
				} catch (final Exception e) {
					MAIN.post(new Runnable() {
						@Override public void run() {
							if (cb != null) cb.onResult(new ArrayList<PendingDonation>(), e.getMessage());
						}
					});
				}
			}
		});
	}

	private static void collectPending(JSONObject users, List<PendingDonation> out) {
		Iterator<String> uKeys = users.keys();
		while (uKeys.hasNext()) {
			String uKey = uKeys.next();
			JSONObject uObj = users.optJSONObject(uKey);
			if (uObj == null) continue;
			JSONObject dons = uObj.optJSONObject("donations");
			if (dons == null) continue;
			long prevNom = uObj.optLong("donaturNominal", 0L);
			Iterator<String> dKeys = dons.keys();
			while (dKeys.hasNext()) {
				String ordId = dKeys.next();
				JSONObject dObj = dons.optJSONObject(ordId);
				if (dObj == null) continue;
				String st = dObj.optString("status", "");
				if (!"pending".equalsIgnoreCase(st)) continue;
				long nom = dObj.optLong("nominal", 0L);
				long ts = dObj.optLong("timestamp", 0L);
				String name = dObj.optString("name", uKey.replace(",", "."));
				String email = dObj.optString("email", uKey.replace(",", "."));
				out.add(new PendingDonation(uKey, ordId, name, email, nom, ts, prevNom));
			}
		}
		Collections.sort(out, new Comparator<PendingDonation>() {
			@Override public int compare(PendingDonation a, PendingDonation b) {
				return Long.compare(a.timestamp, b.timestamp);
			}
		});
	}

	private static void postMatch(final MatchCallback cb, final boolean ok, final PendingDonation m, final String msg) {
		MAIN.post(new Runnable() {
			@Override public void run() {
				if (cb != null) cb.onResult(ok, m, msg);
			}
		});
	}

	private static String httpGet(String urlStr) throws Exception {
		HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
		c.setRequestMethod("GET");
		c.setConnectTimeout(10000);
		c.setReadTimeout(12000);
		int code = c.getResponseCode();
		if (code < 200 || code >= 300) throw new RuntimeException("HTTP " + code);
		BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
		StringBuilder sb = new StringBuilder();
		String line;
		while ((line = br.readLine()) != null) sb.append(line);
		br.close();
		c.disconnect();
		return sb.toString();
	}

	private static void httpPatch(String urlStr, String body) throws Exception {
		HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
		c.setRequestMethod("POST");
		c.setRequestProperty("X-HTTP-Method-Override", "PATCH");
		c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
		c.setDoOutput(true);
		c.setConnectTimeout(10000);
		c.setReadTimeout(10000);
		OutputStream os = c.getOutputStream();
		os.write(body.getBytes("UTF-8"));
		os.flush();
		os.close();
		int code = c.getResponseCode();
		c.disconnect();
		if (code < 200 || code >= 300) throw new RuntimeException("PATCH HTTP " + code);
	}

	private static void sendTelegramNotice(String text) {
		try {
			String sJson = httpGet(DB_URL + "/settings.json");
			if (sJson == null || sJson.equals("null")) return;
			JSONObject obj = new JSONObject(sJson);
			String token = obj.optString("telebot_token", "").trim();
			String chatId = obj.optString("chat_id", "").trim();
			if (token.isEmpty() || chatId.isEmpty()) return;
			String api = "https://api.telegram.org/bot" + token + "/sendMessage";
			String payload = "chat_id=" + URLEncoder.encode(chatId, "UTF-8")
				+ "&parse_mode=Markdown"
				+ "&text=" + URLEncoder.encode(text, "UTF-8");
			HttpURLConnection c = (HttpURLConnection) new URL(api).openConnection();
			c.setRequestMethod("POST");
			c.setDoOutput(true);
			c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
			OutputStream os = c.getOutputStream();
			os.write(payload.getBytes("UTF-8"));
			os.flush();
			os.close();
			c.getResponseCode();
			c.disconnect();
		} catch (Exception ignored) {}
	}
}
