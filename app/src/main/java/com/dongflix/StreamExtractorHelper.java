package com.dongflix;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

public class StreamExtractorHelper {

	public interface ExtractionCallback {
		void onSuccess(ArrayList<String> qualityLabels, ArrayList<String> streamUrls, String referer, String dmCookie);
		void onNeedSniffer(String snifferUrl, String referer);
	}

	private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";
	private static final Pattern IPFS_HASH = Pattern.compile("(Qm[a-zA-Z0-9]{44}|bafy[a-z0-9]{50,})");

	// =====================================================================
	// RESOLUSI
	// =====================================================================

	public static String normalizeResolutionToP(String raw) {
		if (raw == null) return "720p";
		String s = raw.trim().toLowerCase(Locale.US);
		if (s.isEmpty()) return "720p";

		// nama kualitas bawaan OK.ru & server lain
		if (s.equals("mobile")) return "144p";
		if (s.equals("lowest")) return "240p";
		if (s.equals("low")) return "360p";
		if (s.equals("medium") || s.equals("sd") || s.equals("standard")) return "480p";
		if (s.equals("high") || s.equals("hd")) return "720p";
		if (s.equals("full") || s.equals("fullhd") || s.equals("full hd") || s.equals("fhd")) return "1080p";
		if (s.equals("2k") || s.equals("qhd") || s.equals("quad")) return "1440p";
		if (s.equals("4k") || s.equals("uhd") || s.equals("ultra")) return "2160p";

		// "720p", "1080p60", dst. (angka 3-4 digit diikuti p)
		Matcher mp = Pattern.compile("(?<![0-9])(\\d{3,4})p").matcher(s);
		if (mp.find()) {
			try {
				int v = Integer.parseInt(mp.group(1));
				if (v == 380) v = 360;
				if (v >= 144 && v <= 4320) return v + "p";
			} catch (Exception ignored) {}
		}

		// angka resolusi berdiri sendiri (bukan bagian dari angka panjang di URL)
		Matcher m = Pattern.compile("(?<![0-9])(2160|1440|1080|720|540|480|380|360|240|144)(?![0-9])").matcher(s);
		if (m.find()) {
			String num = m.group(1);
			if ("380".equals(num)) num = "360";
			return num + "p";
		}

		// hanya untuk string pendek (bukan URL), supaya angka random tidak salah dibaca
		if (s.length() <= 8) {
			String digitsOnly = s.replaceAll("[^0-9]", "");
			if (!digitsOnly.isEmpty() && digitsOnly.length() <= 4) {
				try {
					int val = Integer.parseInt(digitsOnly);
					if (val >= 144 && val <= 4320) return val + "p";
				} catch (Exception ignored) {}
			}
		}
		return "720p";
	}

	// =====================================================================
	// ENTRY POINT
	// =====================================================================

	public static void extract(final String server, final String targetUrl, final ExtractionCallback rawCallback) {
		if (targetUrl == null || targetUrl.trim().isEmpty() || rawCallback == null) return;

		String cleanUrl = targetUrl.trim();
		if (cleanUrl.startsWith("//")) {
			cleanUrl = "https:" + cleanUrl;
		} else if (!cleanUrl.startsWith("http")) {
			cleanUrl = "https://" + cleanUrl;
		}

		final String finalTargetUrl = cleanUrl;
		final String serverKey = (server != null) ? server.trim().toLowerCase(Locale.US) : "";
		final String lowerUrl = finalTargetUrl.toLowerCase(Locale.US);
		final Handler mainHandler = new Handler(Looper.getMainLooper());
		final ExtractionCallback callback = onceOnly(rawCallback);
		final String type = detectServer(serverKey, lowerUrl);

		new Thread(new Runnable() {
			@Override
			public void run() {
				for (int attempt = 0; attempt < 2; attempt++) {
					try {
						dispatch(type, finalTargetUrl, lowerUrl, mainHandler, callback);
						return;
					} catch (Throwable e) {
						try { Thread.sleep(500); } catch (InterruptedException ie) { break; }
					}
				}
				// semua gagal -> serahkan ke sniffer (WebView), bukan sukses kosong
				String ref = "ok".equals(type) ? "https://ok.ru/" : finalTargetUrl;
				postSniffer(mainHandler, callback, finalTargetUrl, ref);
			}
		}).start();
	}

	private static void dispatch(String type, String url, String lowerUrl, Handler h, ExtractionCallback cb) throws Exception {
		if ("ok".equals(type)) {
			extractOkRu(url, h, cb);
		} else if ("okdirect".equals(type)) {
			ArrayList<String> names = new ArrayList<>();
			ArrayList<String> urls = new ArrayList<>();
			addUniqueQuality(names, urls, "720p", url);
			postSuccess(h, cb, names, urls, "https://ok.ru/", "");
		} else if ("daily".equals(type)) {
			extractDailymotion(url, h, cb);
		} else if ("dtube".equals(type)) {
			extractDtube(url, h, cb);
		} else if ("rumble".equals(type)) {
			extractRumble(url, h, cb);
		} else if ("odysee".equals(type)) {
			extractOdysee(url, h, cb);
		} else {
			extractGeneric(url, lowerUrl, h, cb);
		}
	}

	private static String detectServer(String serverKey, String lowerUrl) {
		String host = "";
		try {
			String hh = Uri.parse(lowerUrl).getHost();
			if (hh != null) host = hh;
		} catch (Exception ignored) {}

		if (host.contains("okcdn") || host.contains("mycdn.me")) return "okdirect";
		if (host.equals("ok.ru") || host.endsWith(".ok.ru") || host.contains("odnoklassniki")) return "ok";
		if (host.contains("dailymotion") || host.equals("dai.ly") || lowerUrl.contains("dongflix-dailymotion")) return "daily";
		if (host.equals("d.tube") || host.endsWith(".d.tube")) return "dtube";
		if (host.equals("rumble.com") || host.endsWith(".rumble.com")) return "rumble";
		if (host.endsWith("odysee.com") || host.endsWith("odycdn.com") || host.contains("lbryplayer")) return "odysee";

		if (serverKey.matches("^ok($|[^a-z].*|ru.*)") || serverKey.contains("odnoklassniki")) return "ok";
		if (serverKey.contains("daily")) return "daily";
		if (serverKey.contains("d-tube") || serverKey.contains("dtube")) return "dtube";
		if (serverKey.contains("rumble")) return "rumble";
		if (serverKey.contains("odysee")) return "odysee";
		return "generic";
	}

	/** Pastikan callback hanya terpanggil SEKALI (cegah sukses + sniffer dobel). */
	private static ExtractionCallback onceOnly(final ExtractionCallback cb) {
		final AtomicBoolean done = new AtomicBoolean(false);
		return new ExtractionCallback() {
			@Override
			public void onSuccess(ArrayList<String> qualityLabels, ArrayList<String> streamUrls, String referer, String dmCookie) {
				if (done.compareAndSet(false, true)) cb.onSuccess(qualityLabels, streamUrls, referer, dmCookie);
			}
			@Override
			public void onNeedSniffer(String snifferUrl, String referer) {
				if (done.compareAndSet(false, true)) cb.onNeedSniffer(snifferUrl, referer);
			}
		};
	}

	// =====================================================================
	// OK.RU
	// =====================================================================

	private static String extractOkId(String url) {
		Matcher m = Pattern.compile("(?:videoembed|video|live)/(\\d+)").matcher(url);
		if (m.find()) return m.group(1);
		m = Pattern.compile("[?&](?:mid|id|video)=(\\d+)").matcher(url);
		if (m.find()) return m.group(1);
		m = Pattern.compile("(\\d{6,})").matcher(url);
		if (m.find()) return m.group(1);
		return "";
	}

	private static void extractOkRu(String finalTargetUrl, Handler mainHandler, ExtractionCallback callback) {
		String vidId = extractOkId(finalTargetUrl);
		String embedUrl = !vidId.isEmpty() ? "https://ok.ru/videoembed/" + vidId : finalTargetUrl;

		ArrayList<String> names = new ArrayList<>();
		ArrayList<String> urls = new ArrayList<>();
		String cookie = "";
		String hls = "";

		// 1) coba beberapa halaman berurutan sampai ketemu stream
		List<String> pages = new ArrayList<>();
		pages.add(embedUrl);
		if (!vidId.isEmpty()) {
			pages.add("https://ok.ru/video/" + vidId);
			pages.add("https://m.ok.ru/video/" + vidId);
		}
		for (String page : pages) {
			if (!urls.isEmpty()) break;
			try {
				HttpFetchResult r = fetchHttp(page, "https://ok.ru/", true);
				if (cookie.isEmpty() && !r.cookie.isEmpty()) cookie = r.cookie;
				String foundHls = parseOkHtml(r.body, names, urls);
				if (hls.isEmpty()) hls = foundHls;
			} catch (Exception ignored) {}
		}

		// 2) API metadata resmi OK.ru
		if (urls.isEmpty() && !vidId.isEmpty()) {
			try {
				String api = postHttp("https://ok.ru/dk?cmd=videoPlayerMetadata",
					"cmd=videoPlayerMetadata&mid=" + vidId,
					"application/x-www-form-urlencoded", "https://ok.ru/");
				if (api != null && !api.trim().isEmpty()) {
					String foundHls = parseOkMetadata(new JSONObject(api), names, urls);
					if (hls.isEmpty()) hls = foundHls;
				}
			} catch (Exception ignored) {}
		}

		// 3) fallback HLS master
		if (urls.isEmpty() && !hls.isEmpty()) {
			addUniqueQuality(names, urls, "720p", hls);
		}

		if (!urls.isEmpty()) {
			postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", cookie);
		} else {
			// tidak pernah sukses kosong: biarkan sniffer WebView menangkap request stream
			postSniffer(mainHandler, callback, embedUrl, "https://ok.ru/");
		}
	}

	/** Parse HTML OK.ru. Mengisi names/urls, mengembalikan URL HLS (jika ada). */
	private static String parseOkHtml(String html, ArrayList<String> names, ArrayList<String> urls) {
		String hls = "";
		if (html == null || html.isEmpty()) return hls;

		Matcher m = Pattern.compile("data-options=([\"'])(.*?)\\1", Pattern.DOTALL).matcher(html);
		while (m.find()) {
			String raw = m.group(2);
			if (!raw.contains("flashvars") && !raw.contains("metadata")) continue;
			try {
				JSONObject opt = new JSONObject(htmlUnescape(raw));
				String foundHls = parseOkOptions(opt, names, urls);
				if (hls.isEmpty()) hls = foundHls;
				if (!urls.isEmpty()) break;
			} catch (Exception ignored) {}
		}

		String unescaped = htmlUnescape(html.replace("\\/", "/").replace("\\u0026", "&"));

		if (hls.isEmpty()) {
			Matcher mh = Pattern.compile("\"(?:hlsMasterPlaylistUrl|hlsManifestUrl|ondemandHls)\"\\s*:\\s*\"(https?://[^\"]+)\"").matcher(unescaped);
			if (mh.find()) hls = cleanUrl(mh.group(1));
		}

		if (urls.isEmpty()) {
			Matcher mJson = Pattern.compile("\"url\"\\s*:\\s*\"(https?://[^\"]*(?:okcdn\\.ru|mycdn\\.me)[^\"]*)\"").matcher(unescaped);
			while (mJson.find()) {
				String u = cleanUrl(mJson.group(1));
				if (!urls.contains(u)) addUniqueQuality(names, urls, guessLabel(u, names.size()), u);
				if (urls.size() >= 5) break;
			}
		}

		if (urls.isEmpty()) {
			Matcher mOk = Pattern.compile("(https?://[^\"'\\s<>\\\\]*(?:okcdn\\.ru|mycdn\\.me)[^\"'\\s<>\\\\]*)").matcher(unescaped);
			while (mOk.find()) {
				String u = cleanUrl(mOk.group(1));
				if (!urls.contains(u)) addUniqueQuality(names, urls, guessLabel(u, names.size()), u);
				if (urls.size() >= 4) break;
			}
		}
		return hls;
	}

	private static String parseOkOptions(JSONObject opt, ArrayList<String> names, ArrayList<String> urls) {
		JSONObject fv = opt.optJSONObject("flashvars");
		Object mObj = null;
		if (fv != null && fv.has("metadata")) {
			mObj = fv.opt("metadata");
		} else if (opt.has("metadata")) {
			mObj = opt.opt("metadata");
		}

		String hls = "";
		if (mObj != null) {
			JSONObject md = toJsonObject(mObj);
			if (md != null) hls = parseOkMetadata(md, names, urls);
		}
		if (hls.isEmpty() && fv != null) {
			hls = cleanUrl(firstNonEmpty(
				fv.optString("hlsMasterPlaylistUrl", ""),
				fv.optString("hlsManifestUrl", ""),
				fv.optString("ondemandHls", "")));
		}
		return hls;
	}

	private static String parseOkMetadata(JSONObject md, ArrayList<String> names, ArrayList<String> urls) {
		JSONArray videos = md.optJSONArray("videos");
		if (videos != null) {
			for (int k = 0; k < videos.length(); k++) {
				JSONObject v = videos.optJSONObject(k);
				if (v == null) continue;
				String u = cleanUrl(v.optString("url", ""));
				if (u.isEmpty()) continue;
				addUniqueQuality(names, urls, normalizeResolutionToP(v.optString("name", "")), u);
			}
		}
		return cleanUrl(firstNonEmpty(
			md.optString("hlsMasterPlaylistUrl", ""),
			md.optString("hlsManifestUrl", ""),
			md.optString("ondemandHls", "")));
	}

	private static JSONObject toJsonObject(Object o) {
		if (o instanceof JSONObject) return (JSONObject) o;
		try { return new JSONObject(String.valueOf(o)); } catch (Exception e) { return null; }
	}

	private static String guessLabel(String u, int index) {
		Matcher m = Pattern.compile("(?<![0-9])(\\d{3,4})p(?![a-z0-9])").matcher(u);
		if (m.find()) return normalizeResolutionToP(m.group(1) + "p");
		String[] resOrder = {"1080p", "720p", "480p", "360p", "240p", "144p"};
		return resOrder[Math.min(index, resOrder.length - 1)];
	}

	// =====================================================================
	// DAILYMOTION
	// =====================================================================

	private static void extractDailymotion(String finalTargetUrl, Handler mainHandler, ExtractionCallback callback) {
		try {
			String dailyId = "";
			String playerId = "xid0t";
			Uri parsedUri = Uri.parse(finalTargetUrl);

			String qId = parsedUri.getQueryParameter("id");
			String qVideo = parsedUri.getQueryParameter("video");
			if (qId != null && !qId.trim().isEmpty()) {
				dailyId = qId.trim();
			} else if (qVideo != null && !qVideo.trim().isEmpty()) {
				dailyId = qVideo.trim();
			} else if (finalTargetUrl.contains("/video/")) {
				String[] parts = finalTargetUrl.split("/video/");
				if (parts.length > 1) dailyId = parts[1].split("[?&#_/]")[0].trim();
			} else if (finalTargetUrl.contains("dai.ly/")) {
				String[] parts = finalTargetUrl.split("dai.ly/");
				if (parts.length > 1) dailyId = parts[1].split("[?&#]")[0].trim();
			} else {
				String cleanPath = (parsedUri.getPath() != null) ? parsedUri.getPath() : "";
				if (!cleanPath.isEmpty() && !cleanPath.equals("/")) {
					String lastSeg = cleanPath.substring(cleanPath.lastIndexOf('/') + 1).trim();
					if (!lastSeg.equals("worker.js") && !lastSeg.equals("workers.js")) dailyId = lastSeg;
				}
			}

			String path = parsedUri.getPath();
			if (path != null && path.contains("/player/")) {
				String afterPlayer = path.substring(path.indexOf("/player/") + 8);
				if (afterPlayer.endsWith(".html")) afterPlayer = afterPlayer.substring(0, afterPlayer.length() - 5);
				if (!afterPlayer.trim().isEmpty() && !afterPlayer.contains("/")) playerId = afterPlayer.trim();
			}

			String geoUrl = !dailyId.isEmpty()
				? "https://geo.dailymotion.com/player/" + playerId + ".html?video=" + Uri.encode(dailyId)
				: finalTargetUrl;

			if (!dailyId.isEmpty()) {
				String enc = Uri.encode(dailyId);
				String[] metaCandidates = {
					"https://www.dailymotion.com/player/metadata/video/" + enc,
					"https://www.dailymotion.com/player/metadata/video/" + enc + "?embedder=https%3A%2F%2Fgeo.dailymotion.com%2F"
				};
				Map<String, String> extra = new LinkedHashMap<>();
				extra.put("Origin", "https://geo.dailymotion.com");

				for (String metaUrl : metaCandidates) {
					try {
						HttpFetchResult metaRes = fetchHttp(metaUrl, "https://geo.dailymotion.com/", true, extra);
						if (metaRes.body == null || metaRes.body.trim().isEmpty()) continue;

						ArrayList<String> names = new ArrayList<>();
						ArrayList<String> urls = new ArrayList<>();
						if (parseDailymotion(metaRes.body, names, urls)) {
							postSuccess(mainHandler, callback, names, urls, "https://geo.dailymotion.com/", metaRes.cookie);
							return;
						}
					} catch (Exception ignored) {}
				}
			}

			postSniffer(mainHandler, callback, geoUrl, "https://geo.dailymotion.com/");
		} catch (Exception e) {
			postSniffer(mainHandler, callback, finalTargetUrl, "https://geo.dailymotion.com/");
		}
	}

	private static boolean parseDailymotion(String body, ArrayList<String> names, ArrayList<String> urls) throws Exception {
		JSONObject root = new JSONObject(body);
		JSONObject q = root.optJSONObject("qualities");
		String autoUrl = "";
		if (q != null) {
			Iterator<String> keys = q.keys();
			while (keys.hasNext()) {
				String qKey = keys.next();
				JSONArray arr = q.optJSONArray(qKey);
				if (arr == null) continue;
				String mp4 = "";
				String m3u8 = "";
				for (int i = 0; i < arr.length(); i++) {
					JSONObject item = arr.optJSONObject(i);
					if (item == null) continue;
					String type = item.optString("type", "").toLowerCase(Locale.US);
					String u = cleanUrl(item.optString("url", ""));
					if (u.isEmpty()) continue;
					if (type.contains("mpegurl") || u.contains(".m3u8")) {
						if (m3u8.isEmpty()) m3u8 = u;
					} else if (mp4.isEmpty()) {
						mp4 = u;
					}
				}
				if ("auto".equalsIgnoreCase(qKey)) {
					autoUrl = !m3u8.isEmpty() ? m3u8 : mp4;
					continue;
				}
				String pick = !mp4.isEmpty() ? mp4 : m3u8;
				if (!pick.isEmpty()) addUniqueQuality(names, urls, normalizeResolutionToP(qKey), pick);
			}
		}
		if (urls.isEmpty() && !autoUrl.isEmpty()) {
			addUniqueQuality(names, urls, "720p", autoUrl);
		}
		return !urls.isEmpty();
	}

	// =====================================================================
	// D.TUBE
	// =====================================================================

	private static void extractDtube(String finalTargetUrl, Handler mainHandler, ExtractionCallback callback) {
		try {
			ArrayList<String> names = new ArrayList<>();
			ArrayList<String> urls = new ArrayList<>();

			Uri uri = Uri.parse(finalTargetUrl);
			String vParam = uri.getQueryParameter("v");
			String videoId = (vParam != null && !vParam.trim().isEmpty()) ? vParam.trim() : "";

			Matcher mDirect = IPFS_HASH.matcher(finalTargetUrl);
			if (mDirect.find()) {
				addUniqueQuality(names, urls, "720p", "https://dweb.link/ipfs/" + mDirect.group(1));
			}

			// Hive (D.Tube modern): /v/author/permlink
			if (urls.isEmpty() && finalTargetUrl.contains("/v/")) {
				try {
					String afterV = finalTargetUrl.substring(finalTargetUrl.indexOf("/v/") + 3).split("[?#]")[0];
					String[] parts = afterV.split("/");
					if (parts.length >= 2) {
						String author = parts[0].trim().replace("@", "");
						String permlink = parts[1].trim();
						String rpcBody = "{\"jsonrpc\":\"2.0\",\"method\":\"condenser_api.get_content\",\"params\":[\"" + author + "\",\"" + permlink + "\"],\"id\":1}";
						String rpcRes = postJsonHttp("https://api.hive.blog", rpcBody);
						if (rpcRes != null && !rpcRes.isEmpty()) {
							JSONObject resObj = new JSONObject(rpcRes).optJSONObject("result");
							if (resObj != null) {
								String metaStr = resObj.optString("json_metadata", "");
								if (!metaStr.isEmpty()) parseDtubeHive(new JSONObject(metaStr), names, urls);
							}
						}
					}
				} catch (Exception ignored) {}
			}

			// API lama
			if (urls.isEmpty() && !videoId.isEmpty()) {
				String[] apiCandidates = {
					"https://api.d.tube/v/" + videoId,
					"https://d.tube/api/v/" + videoId
				};
				for (String apiUrl : apiCandidates) {
					try {
						String body = fetchHttp(apiUrl, "https://d.tube/", false).body;
						if (body == null || body.trim().isEmpty()) continue;
						collectMediaOrIpfs(body, names, urls);
						if (!urls.isEmpty()) break;
					} catch (Exception ignored) {}
				}
			}

			// scrape halaman
			if (urls.isEmpty()) {
				try {
					String html = fetchHttp(finalTargetUrl, "https://emb.d.tube/", false).body;
					if (html != null && !html.isEmpty()) collectMediaOrIpfs(html, names, urls);
				} catch (Exception ignored) {}
			}

			if (!urls.isEmpty()) {
				postSuccess(mainHandler, callback, names, urls, "https://emb.d.tube/", "");
			} else {
				String snifferUrl = !videoId.isEmpty() ? "https://emb.d.tube/#!/" + videoId : finalTargetUrl;
				postSniffer(mainHandler, callback, snifferUrl, "https://emb.d.tube/");
			}
		} catch (Exception e) {
			postSniffer(mainHandler, callback, finalTargetUrl, "https://emb.d.tube/");
		}
	}

	private static void parseDtubeHive(JSONObject metaJson, ArrayList<String> names, ArrayList<String> urls) {
		JSONObject video = metaJson.optJSONObject("video");
		if (video == null) return;

		JSONObject files = video.optJSONObject("files");
		JSONObject ipfs = (files != null) ? files.optJSONObject("ipfs") : null;
		JSONObject vid = (ipfs != null) ? ipfs.optJSONObject("vid") : null;
		if (vid != null) {
			String[] keys = {"1080", "720", "480", "360", "240", "src"};
			for (String k : keys) {
				String hash = vid.optString(k, "");
				if (!hash.isEmpty()) addUniqueQuality(names, urls, normalizeResolutionToP(k), "https://dweb.link/ipfs/" + hash);
			}
		}

		if (urls.isEmpty()) {
			JSONObject content = video.optJSONObject("content");
			if (content != null) {
				String[][] map = {{"video1080hash", "1080"}, {"video720hash", "720"}, {"video480hash", "480"}, {"video240hash", "240"}, {"videohash", "720"}};
				for (String[] kv : map) {
					String hash = content.optString(kv[0], "");
					if (!hash.isEmpty()) addUniqueQuality(names, urls, normalizeResolutionToP(kv[1]), "https://dweb.link/ipfs/" + hash);
				}
			}
		}
	}

	private static void collectMediaOrIpfs(String text, ArrayList<String> names, ArrayList<String> urls) {
		String unescaped = text.replace("\\/", "/").replace("\\u0026", "&");
		Matcher mMedia = Pattern.compile("(https?://[^\"'\\s<>]+\\.(?:mp4|m3u8)[^\"'\\s<>]*)").matcher(unescaped);
		while (mMedia.find()) {
			String mediaUrl = mMedia.group(1);
			addQualityIfAbsent(names, urls, normalizeResolutionToP(mediaUrl), mediaUrl);
			if (urls.size() >= 3) break;
		}
		if (urls.isEmpty()) {
			Matcher mQm = IPFS_HASH.matcher(unescaped);
			if (mQm.find()) addUniqueQuality(names, urls, "720p", "https://dweb.link/ipfs/" + mQm.group(1));
		}
	}

	// =====================================================================
	// RUMBLE
	// =====================================================================

	private static void extractRumble(String finalTargetUrl, Handler mainHandler, ExtractionCallback callback) throws Exception {
		String embedId = "";
		Matcher mId = Pattern.compile("/embed/([a-zA-Z0-9]+)").matcher(finalTargetUrl);
		if (mId.find()) embedId = mId.group(1);

		String pageHtml = "";
		if (embedId.isEmpty()) {
			pageHtml = fetchHttp(finalTargetUrl, "https://rumble.com/", false).body.replace("\\/", "/");
			Matcher mEmbed = Pattern.compile("rumble\\.com/embed/([a-zA-Z0-9]+)").matcher(pageHtml);
			if (mEmbed.find()) embedId = mEmbed.group(1);
		}

		ArrayList<String> rNames = new ArrayList<>();
		ArrayList<String> rUrls = new ArrayList<>();

		if (!embedId.isEmpty()) {
			try {
				String apiUrl = "https://rumble.com/embedJS/u3/?request=video&ver=2&v=" + embedId;
				String jsonStr = fetchHttp(apiUrl, "https://rumble.com/", false).body;
				if (jsonStr != null && !jsonStr.trim().isEmpty()) {
					parseRumbleJson(new JSONObject(jsonStr), rNames, rUrls);
				}
			} catch (Exception ignored) {}
		}

		if (rUrls.isEmpty()) {
			if (pageHtml.isEmpty()) {
				pageHtml = fetchHttp(finalTargetUrl, "https://rumble.com/", false).body.replace("\\/", "/");
			}
			Matcher mMp4 = Pattern.compile("(https?://[a-zA-Z0-9.-]+\\.rumble\\.com/[^\"'\\s]+\\.(?:mp4|m3u8)[^\"'\\s]*)").matcher(pageHtml);
			if (mMp4.find()) {
				String u = mMp4.group(1);
				addUniqueQuality(rNames, rUrls, normalizeResolutionToP(u), u);
			}
		}

		if (!rUrls.isEmpty()) {
			postSuccess(mainHandler, callback, rNames, rUrls, "https://rumble.com/", "");
		} else {
			postSniffer(mainHandler, callback, finalTargetUrl, "https://rumble.com/");
		}
	}

	private static void parseRumbleJson(JSONObject root, ArrayList<String> names, ArrayList<String> urls) {
		JSONObject ua = root.optJSONObject("ua");
		if (ua == null) ua = root.optJSONObject("u");
		if (ua == null) return;

		String[] fmts = {"mp4", "webm"};
		for (String fmt : fmts) {
			JSONObject f = ua.optJSONObject(fmt);
			if (f == null) continue;

			String direct = cleanUrl(f.optString("url", ""));
			if (!direct.isEmpty()) addQualityIfAbsent(names, urls, "720p", direct);

			Iterator<String> it = f.keys();
			while (it.hasNext()) {
				String rk = it.next();
				JSONObject o = f.optJSONObject(rk);
				if (o == null) continue;
				String u = cleanUrl(o.optString("url", ""));
				if (u.isEmpty()) continue;
				int hh = 0;
				JSONObject meta = o.optJSONObject("meta");
				if (meta != null) hh = meta.optInt("h", 0);
				String label = hh > 0 ? hh + "p" : normalizeResolutionToP(rk);
				addQualityIfAbsent(names, urls, label, u);
			}
		}

		if (urls.isEmpty()) {
			JSONObject hls = ua.optJSONObject("hls");
			if (hls != null) {
				JSONObject auto = hls.optJSONObject("auto");
				String u = (auto != null) ? cleanUrl(auto.optString("url", "")) : "";
				if (u.isEmpty()) {
					Iterator<String> it = hls.keys();
					while (it.hasNext() && u.isEmpty()) {
						JSONObject o = hls.optJSONObject(it.next());
						if (o != null) u = cleanUrl(o.optString("url", ""));
					}
				}
				if (!u.isEmpty()) addUniqueQuality(names, urls, "720p", u);
			}
		}
	}

	// =====================================================================
	// ODYSEE
	// =====================================================================

	private static void extractOdysee(String finalTargetUrl, Handler mainHandler, ExtractionCallback callback) throws Exception {
		String stream = "";

		// 1) sudah berupa URL media langsung
		if (finalTargetUrl.contains("odycdn.com") && (finalTargetUrl.contains(".mp4") || finalTargetUrl.contains(".m3u8") || finalTargetUrl.contains("/streams/"))) {
			stream = finalTargetUrl;
		}

		// 2) embed bertanda tangan
		if (stream.isEmpty() && finalTargetUrl.contains("signature=")) {
			Uri uri = Uri.parse(finalTargetUrl);
			String sig = uri.getQueryParameter("signature");
			String sigTs = uri.getQueryParameter("signature_ts");
			String p = uri.getPath();
			if (p != null && p.contains("/embed/") && sig != null && sigTs != null) {
				String cleanClaim = p.replace("/$/embed/", "").replace("/embed/", "");
				stream = "https://player.odycdn.com/api/v4/streams/free/" + cleanClaim + "/" + sig + "/" + sigTs;
			}
		}

		// 3) resolve / get lewat API (cara paling andal)
		if (stream.isEmpty()) {
			String lbryUri = buildLbryUri(finalTargetUrl);
			if (!lbryUri.isEmpty()) {
				stream = odyseeResolve(lbryUri);
				if (stream.isEmpty()) stream = odyseeGet(lbryUri);
			}
		}

		// 4) scrape halaman
		if (stream.isEmpty()) {
			try {
				String html = fetchHttp(finalTargetUrl, "https://odysee.com/", false).body.replace("\\/", "/");
				Matcher mOdy = Pattern.compile("(https?://player\\.odycdn\\.com/api/v\\d+/streams/[^\"'\\s<>]+)").matcher(html);
				if (mOdy.find()) {
					stream = mOdy.group(1);
				} else {
					Matcher mContent = Pattern.compile("\"contentUrl\"\\s*:\\s*\"(https?://[^\"]+)\"").matcher(html);
					if (mContent.find()) {
						stream = cleanUrl(mContent.group(1));
					} else {
						Matcher mMedia = Pattern.compile("(https?://[^\"'\\s<>]+\\.(?:mp4|m3u8)[^\"'\\s<>]*)").matcher(html);
						if (mMedia.find()) stream = mMedia.group(1);
					}
				}
			} catch (Exception ignored) {}
		}

		if (!stream.isEmpty()) {
			ArrayList<String> names = new ArrayList<>();
			ArrayList<String> urls = new ArrayList<>();
			addUniqueQuality(names, urls, normalizeResolutionToP(stream), stream);
			postSuccess(mainHandler, callback, names, urls, "https://odysee.com/", "");
		} else {
			postSniffer(mainHandler, callback, finalTargetUrl, "https://odysee.com/");
		}
	}

	/** https://odysee.com/$/embed/@chan:3/video:a  ->  lbry://@chan#3/video#a */
	private static String buildLbryUri(String url) {
		try {
			String p = Uri.decode(Uri.parse(url).getPath());
			if (p == null) return "";
			int ei = p.indexOf("/embed/");
			String rest = (ei >= 0) ? p.substring(ei + 7) : p;
			rest = rest.replaceFirst("^/+", "").replace("$/", "");
			if (rest.isEmpty()) return "";
			return "lbry://" + rest.replace(":", "#");
		} catch (Exception e) {
			return "";
		}
	}

	private static String odyseeResolve(String lbryUri) {
		try {
			String req = "{\"jsonrpc\":\"2.0\",\"method\":\"resolve\",\"params\":{\"urls\":[\"" + lbryUri + "\"]},\"id\":1}";
			String res = postJsonHttp("https://api.na-backend.odysee.com/api/v1/proxy?m=resolve", req);
			if (res == null || res.isEmpty()) return "";
			JSONObject result = new JSONObject(res).optJSONObject("result");
			if (result == null) return "";
			Iterator<String> it = result.keys();
			if (!it.hasNext()) return "";
			JSONObject claim = result.optJSONObject(it.next());
			if (claim == null) return "";
			String name = claim.optString("name", "");
			String claimId = claim.optString("claim_id", "");
			JSONObject value = claim.optJSONObject("value");
			JSONObject source = (value != null) ? value.optJSONObject("source") : null;
			String sd = (source != null) ? source.optString("sd_hash", "") : "";
			if (!name.isEmpty() && !claimId.isEmpty() && sd.length() >= 6) {
				return "https://player.odycdn.com/api/v3/streams/free/" + name + "/" + claimId + "/" + sd.substring(0, 6) + ".mp4";
			}
		} catch (Exception ignored) {}
		return "";
	}

	private static String odyseeGet(String lbryUri) {
		try {
			String req = "{\"jsonrpc\":\"2.0\",\"method\":\"get\",\"params\":{\"uri\":\"" + lbryUri + "\"},\"id\":1}";
			String res = postJsonHttp("https://api.na-backend.odysee.com/api/v1/proxy?m=get", req);
			if (res == null || res.isEmpty()) return "";
			JSONObject result = new JSONObject(res).optJSONObject("result");
			if (result != null) return cleanUrl(result.optString("streaming_url", ""));
		} catch (Exception ignored) {}
		return "";
	}

	// =====================================================================
	// GENERIC
	// =====================================================================

	private static void extractGeneric(String finalTargetUrl, String lowerUrl, Handler mainHandler, ExtractionCallback callback) throws Exception {
		if (lowerUrl.contains(".mp4") || lowerUrl.contains(".m3u8")) {
			ArrayList<String> names = new ArrayList<>();
			ArrayList<String> urls = new ArrayList<>();
			addUniqueQuality(names, urls, normalizeResolutionToP(finalTargetUrl), finalTargetUrl);
			postSuccess(mainHandler, callback, names, urls, finalTargetUrl, "");
			return;
		}

		ArrayList<String> names = new ArrayList<>();
		ArrayList<String> urls = new ArrayList<>();
		String[] refOut = new String[]{finalTargetUrl};

		if (scanForMedia(finalTargetUrl, finalTargetUrl, 0, names, urls, refOut)) {
			postSuccess(mainHandler, callback, names, urls, refOut[0], "");
		} else {
			postSniffer(mainHandler, callback, finalTargetUrl, finalTargetUrl);
		}
	}

	/** Cari media di halaman; kalau tidak ada, telusuri iframe (maks 2 tingkat). */
	private static boolean scanForMedia(String pageUrl, String referer, int depth,
		ArrayList<String> names, ArrayList<String> urls, String[] refOut) {
		try {
			String html = fetchHttp(pageUrl, referer, false).body;
			if (html == null || html.isEmpty()) return false;

			String combined = html + "\n" + unpackDeanEdwards(html);
			String text = combined.replace("\\/", "/").replace("\\u0026", "&").replace("&amp;", "&");
			URL base = new URL(pageUrl);

			LinkedHashSet<String> found = new LinkedHashSet<>();

			Matcher m1 = Pattern.compile("<(?:source|video)[^>]+src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE).matcher(text);
			while (m1.find()) {
				String u = m1.group(1);
				if (u.contains(".m3u8") || u.contains(".mp4")) found.add(u);
			}

			Matcher m2 = Pattern.compile("(https?://[^\"'\\s<>\\\\]+?\\.(?:m3u8|mp4)(?:\\?[^\"'\\s<>\\\\]*)?)", Pattern.CASE_INSENSITIVE).matcher(text);
			while (m2.find()) found.add(m2.group(1));

			Matcher m3 = Pattern.compile("(?:file|src|source|url)\\s*[:=]\\s*[\"']((?:https?:)?//[^\"']+?\\.(?:m3u8|mp4)[^\"']*|/[^\"']+?\\.(?:m3u8|mp4)[^\"']*)[\"']", Pattern.CASE_INSENSITIVE).matcher(text);
			while (m3.find()) found.add(m3.group(1));

			int count = 0;
			for (String raw : found) {
				try {
					String abs = new URL(base, raw.trim()).toString();
					addQualityIfAbsent(names, urls, normalizeResolutionToP(abs), abs);
					if (++count >= 6) break;
				} catch (Exception ignored) {}
			}

			if (!urls.isEmpty()) {
				refOut[0] = pageUrl;
				return true;
			}

			if (depth < 2) {
				Matcher mIframe = Pattern.compile("<iframe[^>]+src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE).matcher(text);
				int tried = 0;
				while (mIframe.find() && tried < 5) {
					String src = mIframe.group(1).trim();
					if (src.startsWith("about:") || src.startsWith("javascript:") || src.isEmpty()) continue;
					String inner;
					try { inner = new URL(base, src).toString(); } catch (Exception e) { continue; }
					tried++;
					if (scanForMedia(inner, pageUrl, depth + 1, names, urls, refOut)) return true;
				}
			}
		} catch (Exception ignored) {}
		return false;
	}

	// =====================================================================
	// UTIL KUALITAS
	// =====================================================================

	private static void addUniqueQuality(ArrayList<String> names, ArrayList<String> urls, String label, String url) {
		if (url == null || url.trim().isEmpty()) return;
		String cleanLabel = normalizeResolutionToP(label);
		int existingIdx = names.indexOf(cleanLabel);
		if (existingIdx >= 0) {
			urls.set(existingIdx, url);
		} else {
			names.add(cleanLabel);
			urls.add(url);
		}
	}

	private static void addQualityIfAbsent(ArrayList<String> names, ArrayList<String> urls, String label, String url) {
		if (url == null || url.trim().isEmpty()) return;
		String cleanLabel = normalizeResolutionToP(label);
		if (names.indexOf(cleanLabel) >= 0) return;
		names.add(cleanLabel);
		urls.add(url);
	}

	private static int qualityValue(String label) {
		try { return Integer.parseInt(label.replace("p", "")); } catch (Exception e) { return 0; }
	}

	/** Urutkan dari kualitas terendah ke tertinggi (konsisten, tidak acak). */
	private static void sortQualities(ArrayList<String> names, ArrayList<String> urls) {
		if (names.size() != urls.size()) return;
		for (int i = 1; i < names.size(); i++) {
			String n = names.get(i);
			String u = urls.get(i);
			int val = qualityValue(n);
			int j = i - 1;
			while (j >= 0 && qualityValue(names.get(j)) > val) {
				names.set(j + 1, names.get(j));
				urls.set(j + 1, urls.get(j));
				j--;
			}
			names.set(j + 1, n);
			urls.set(j + 1, u);
		}
	}

	private static String cleanUrl(String u) {
		if (u == null) return "";
		String r = u.trim().replace("\\/", "/").replace("\\u0026", "&").replace("&amp;", "&");
		if (r.startsWith("//")) r = "https:" + r;
		return r;
	}

	private static String htmlUnescape(String s) {
		return s.replace("&quot;", "\"").replace("&#34;", "\"")
			.replace("&#39;", "'").replace("&#x27;", "'")
			.replace("&lt;", "<").replace("&gt;", ">")
			.replace("&amp;", "&");
	}

	private static String firstNonEmpty(String... values) {
		for (String v : values) {
			if (v != null && !v.trim().isEmpty() && !"null".equals(v)) return v;
		}
		return "";
	}

	// =====================================================================
	// CALLBACK POSTING
	// =====================================================================

	private static void postSuccess(
		Handler handler,
		final ExtractionCallback callback,
		final ArrayList<String> names,
		final ArrayList<String> urls,
		final String referer,
		final String cookie
	) {
		sortQualities(names, urls);
		handler.post(new Runnable() {
			@Override
			public void run() {
				callback.onSuccess(names, urls, referer, cookie);
			}
		});
	}

	private static void postSniffer(
		Handler handler,
		final ExtractionCallback callback,
		final String snifferUrl,
		final String referer
	) {
		handler.post(new Runnable() {
			@Override
			public void run() {
				callback.onNeedSniffer(snifferUrl, referer);
			}
		});
	}

	// =====================================================================
	// HTTP
	// =====================================================================

	private static class HttpFetchResult {
		final String body;
		final String cookie;
		HttpFetchResult(String body, String cookie) {
			this.body = (body != null) ? body : "";
			this.cookie = (cookie != null) ? cookie : "";
		}
	}

	private static HttpFetchResult fetchHttp(String targetUrl, String referer, boolean saveCookies) throws Exception {
		return fetchHttp(targetUrl, referer, saveCookies, null);
	}

	private static HttpFetchResult fetchHttp(String targetUrl, String referer, boolean saveCookies, Map<String, String> extraHeaders) throws Exception {
		String currentUrl = targetUrl;
		Map<String, String> jar = new LinkedHashMap<>();

		for (int redirectCount = 0; redirectCount < 8; redirectCount++) {
			URL url = new URL(currentUrl);
			HttpURLConnection conn = (HttpURLConnection) url.openConnection();
			try {
				conn.setRequestMethod("GET");
				conn.setConnectTimeout(15000);
				conn.setReadTimeout(15000);
				conn.setInstanceFollowRedirects(false);
				conn.setRequestProperty("User-Agent", UA);
				conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8");
				conn.setRequestProperty("Accept-Language", "en-US,en;q=0.9,id;q=0.8");
				conn.setRequestProperty("Sec-Fetch-Dest", "iframe");
				conn.setRequestProperty("Sec-Fetch-Mode", "navigate");
				if (referer != null && !referer.isEmpty()) conn.setRequestProperty("Referer", referer);
				if (!jar.isEmpty()) conn.setRequestProperty("Cookie", joinCookies(jar));
				if (extraHeaders != null) {
					for (Map.Entry<String, String> e : extraHeaders.entrySet()) {
						conn.setRequestProperty(e.getKey(), e.getValue());
					}
				}

				int code = conn.getResponseCode();
				collectCookies(conn, jar);

				if (code == HttpURLConnection.HTTP_MOVED_TEMP || code == HttpURLConnection.HTTP_MOVED_PERM
					|| code == HttpURLConnection.HTTP_SEE_OTHER || code == 307 || code == 308) {
					String loc = conn.getHeaderField("Location");
					if (loc == null || loc.isEmpty()) break;
					currentUrl = new URL(url, loc).toString();
					continue;
				}

				String body = "";
				if (code >= 200 && code < 300) body = readAll(conn.getInputStream());
				return new HttpFetchResult(body, saveCookies ? joinCookies(jar) : "");
			} finally {
				conn.disconnect();
			}
		}
		return new HttpFetchResult("", saveCookies ? joinCookies(jar) : "");
	}

	private static void collectCookies(HttpURLConnection conn, Map<String, String> jar) {
		Map<String, List<String>> hf = conn.getHeaderFields();
		if (hf == null) return;
		for (Map.Entry<String, List<String>> en : hf.entrySet()) {
			if (en.getKey() == null || !en.getKey().equalsIgnoreCase("Set-Cookie") || en.getValue() == null) continue;
			for (String c : en.getValue()) {
				String main = c.split(";")[0];
				int eq = main.indexOf('=');
				if (eq > 0) jar.put(main.substring(0, eq).trim(), main.substring(eq + 1).trim());
			}
		}
	}

	private static String joinCookies(Map<String, String> jar) {
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, String> e : jar.entrySet()) {
			if (sb.length() > 0) sb.append("; ");
			sb.append(e.getKey()).append("=").append(e.getValue());
		}
		return sb.toString();
	}

	private static String readAll(InputStream in) throws Exception {
		BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
		try {
			StringBuilder sb = new StringBuilder();
			char[] buf = new char[8192];
			int n;
			while ((n = reader.read(buf)) != -1) {
				sb.append(buf, 0, n);
				if (sb.length() > 4000000) break;
			}
			return sb.toString();
		} finally {
			reader.close();
		}
	}

	private static String postJsonHttp(String apiUrl, String jsonPayload) throws Exception {
		return postHttp(apiUrl, jsonPayload, "application/json", "");
	}

	private static String postHttp(String apiUrl, String payload, String contentType, String referer) throws Exception {
		URL url = new URL(apiUrl);
		HttpURLConnection conn = (HttpURLConnection) url.openConnection();
		try {
			conn.setRequestMethod("POST");
			conn.setConnectTimeout(15000);
			conn.setReadTimeout(15000);
			conn.setDoOutput(true);
			conn.setRequestProperty("Content-Type", contentType);
			conn.setRequestProperty("Accept", "application/json,*/*;q=0.8");
			conn.setRequestProperty("User-Agent", UA);
			if (referer != null && !referer.isEmpty()) {
				conn.setRequestProperty("Referer", referer);
				URL r = new URL(referer);
				conn.setRequestProperty("Origin", r.getProtocol() + "://" + r.getHost());
			}

			OutputStream os = conn.getOutputStream();
			os.write(payload.getBytes("UTF-8"));
			os.flush();
			os.close();

			int respCode = conn.getResponseCode();
			if (respCode < 200 || respCode >= 300) return "";
			return readAll(conn.getInputStream());
		} finally {
			conn.disconnect();
		}
	}

	// =====================================================================
	// PACKER (Dean Edwards) - mendukung basis 2..62
	// =====================================================================

	private static int decodeBase(String word, int radix) {
		if (word.isEmpty() || word.length() > 6) return -1;
		int result = 0;
		for (int i = 0; i < word.length(); i++) {
			char c = word.charAt(i);
			int d;
			if (c >= '0' && c <= '9') d = c - '0';
			else if (c >= 'a' && c <= 'z') d = c - 'a' + 10;
			else if (c >= 'A' && c <= 'Z') d = c - 'A' + 36;
			else return -1;
			if (d >= radix) return -1;
			result = result * radix + d;
		}
		return result;
	}

	private static String unpackDeanEdwards(String html) {
		StringBuilder out = new StringBuilder();
		try {
			Pattern p = Pattern.compile("eval\\(function\\(p,a,c,k,e,[dr]\\)\\{.*?\\}\\('((?:[^'\\\\]|\\\\.)*)',(\\d+),(\\d+),'((?:[^'\\\\]|\\\\.)*)'\\.split\\('\\|'\\)", Pattern.DOTALL);
			Matcher m = p.matcher(html);
			while (m.find()) {
				try {
					String payload = m.group(1).replace("\\'", "'");
					int radix = Integer.parseInt(m.group(2));
					String[] symtab = m.group(4).split("\\|", -1);

					Matcher wm = Pattern.compile("\\b\\w+\\b").matcher(payload);
					StringBuffer sb = new StringBuffer();
					while (wm.find()) {
						String word = wm.group();
						int idx = decodeBase(word, radix);
						String rep = (idx >= 0 && idx < symtab.length && !symtab[idx].isEmpty()) ? symtab[idx] : word;
						wm.appendReplacement(sb, Matcher.quoteReplacement(rep));
					}
					wm.appendTail(sb);
					out.append(sb).append("\n");
				} catch (Exception ignored) {}
			}
		} catch (Exception ignored) {}
		return out.toString();
	}
}
