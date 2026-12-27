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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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
	private static final long CACHE_TTL_MS = 20L * 60L * 1000L;
	private static final String DETAIL_API_PREFIX = "https://dongflix-api1.zahrulmo01.workers.dev/?slug=";
	private static final ConcurrentHashMap<String, CachedExtraction> EXTRACTION_CACHE = new ConcurrentHashMap<>();
	private static final ConcurrentHashMap<String, String> DETAIL_JSON_CACHE = new ConcurrentHashMap<>();
	private static final ConcurrentHashMap<String, Boolean> IN_FLIGHT_PREEXTRACT = new ConcurrentHashMap<>();
	private static final ConcurrentHashMap<String, ArrayList<ExtractionCallback>> IN_FLIGHT_CALLBACKS = new ConcurrentHashMap<>();
	private static final java.util.concurrent.ExecutorService EXTRACT_EXECUTOR = java.util.concurrent.Executors.newCachedThreadPool();

	public static void runBackground(Runnable task) {
		if (task != null) EXTRACT_EXECUTOR.execute(task);
	}

	private static final class CachedExtraction {
		final ArrayList<String> names;
		final ArrayList<String> urls;
		final String referer;
		final String cookie;
		final long timestampMs;

		CachedExtraction(ArrayList<String> names, ArrayList<String> urls, String referer, String cookie) {
			this.names = new ArrayList<>(names);
			this.urls = new ArrayList<>(urls);
			this.referer = referer;
			this.cookie = cookie;
			this.timestampMs = System.currentTimeMillis();
		}

		boolean isExpired() {
			return (System.currentTimeMillis() - timestampMs) > CACHE_TTL_MS;
		}
	}

	private static volatile java.io.File appCacheDir;

	public static void init(android.content.Context context) {
		if (context != null) {
			appCacheDir = context.getApplicationContext().getCacheDir();
		}
	}

	private static boolean looksLikeBareDailymotionId(String raw) {
		if (raw == null) return false;
		String s = raw.trim();
		return !s.isEmpty()
			&& !s.contains("://")
			&& !s.contains("/")
			&& !s.contains(".")
			&& !s.contains("?")
			&& s.matches("^[a-zA-Z0-9_-]{5,32}$");
	}

	public static String extractDailymotionId(String raw) {
		if (raw == null) return "";
		String s = raw.trim();
		if (s.isEmpty()) return "";
		if (looksLikeBareDailymotionId(s)) return s;
		try {
			String parseable = s.startsWith("//") ? ("https:" + s) : (s.startsWith("http") ? s : ("https://" + s));
			Uri u = Uri.parse(parseable);
			String qId = u.getQueryParameter("id");
			if (qId != null && !qId.trim().isEmpty()) return qId.trim().split("[?&#_/]")[0];
			String qVid = u.getQueryParameter("video");
			if (qVid != null && !qVid.trim().isEmpty()) return qVid.trim().split("[?&#_/]")[0];
		} catch (Exception ignored) {}
		Matcher m = Pattern.compile("(?i)(?:dailymotion\\.com/(?:embed/)?video/|dai\\.ly/)([a-zA-Z0-9_-]+)").matcher(s);
		if (m.find()) return m.group(1).split("_")[0];
		m = Pattern.compile("[?&](?:id|video)=([a-zA-Z0-9_-]+)").matcher(s);
		if (m.find()) return m.group(1).split("_")[0];
		return "";
	}

	private static String normalizeTargetUrl(String server, String targetUrl) {
		if (targetUrl == null) return "";
		String clean = targetUrl.trim();
		if (clean.isEmpty()) return "";
		String srvLow = server != null ? server.trim().toLowerCase(Locale.US) : "";
		if (looksLikeBareDailymotionId(clean)) {
			if (srvLow.contains("daily") || clean.startsWith("k") || clean.startsWith("x")) {
				return "https://www.dailymotion.com/video/" + clean;
			}
		}
		if (clean.startsWith("//")) return "https:" + clean;
		if (!clean.startsWith("http")) return "https://" + clean;
		return clean;
	}

	public static boolean isDailymotionTarget(String server, String targetUrl) {
		if (targetUrl == null || targetUrl.trim().isEmpty()) return false;
		String srvKey = server != null ? server.trim().toLowerCase(Locale.US) : "";
		String norm = normalizeTargetUrl(server, targetUrl).toLowerCase(Locale.US);
		return "daily".equals(detectServer(srvKey, norm));
	}

	public static boolean isExtractableServer(String server, String targetUrl) {
		if (targetUrl == null || targetUrl.trim().isEmpty()) return false;
		String srvKey = server != null ? server.trim().toLowerCase(Locale.US) : "";
		String norm = normalizeTargetUrl(server, targetUrl).toLowerCase(Locale.US);
		String type = detectServer(srvKey, norm);
		return "ok".equals(type) || "okdirect".equals(type) || "daily".equals(type);
	}

	public static void invalidateCache(final String targetUrl) {
		if (targetUrl == null || targetUrl.trim().isEmpty()) return;
		String clean = normalizeTargetUrl("", targetUrl);
		EXTRACTION_CACHE.remove(clean);
		String dmId = extractDailymotionId(targetUrl);
		if (!dmId.isEmpty()) {
			EXTRACTION_CACHE.remove("https://www.dailymotion.com/video/" + dmId);
		}
	}

	public interface DetailJsonCallback {
		void onResult(String json);
	}

	private static final ConcurrentHashMap<String, ArrayList<DetailJsonCallback>> IN_FLIGHT_DETAIL_CALLBACKS = new ConcurrentHashMap<>();

	public static String getCachedDetailJson(final String slug) {
		if (slug == null || slug.trim().isEmpty()) return "";
		String val = DETAIL_JSON_CACHE.get(slug.trim());
		return val != null ? val : "";
	}

	public static void prefetchForSlug(final String rawSlug) {
		fetchDetailJson(rawSlug, null);
	}

	public static void fetchDetailJson(final String rawSlug, final DetailJsonCallback callback) {
		if (rawSlug == null || rawSlug.trim().isEmpty()) {
			if (callback != null) new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() { callback.onResult(""); } });
			return;
		}
		final String slug = rawSlug.trim();
		final Handler mainHandler = new Handler(Looper.getMainLooper());
		String cached = DETAIL_JSON_CACHE.get(slug);
		if (cached != null && !cached.isEmpty()) {
			final String hit = cached;
			if (callback != null) {
				mainHandler.post(new Runnable() { @Override public void run() { callback.onResult(hit); } });
			}
			EXTRACT_EXECUTOR.execute(new Runnable() { @Override public void run() { preExtractDefaultFromDetailJson(hit); } });
			return;
		}

		synchronized (IN_FLIGHT_DETAIL_CALLBACKS) {
			ArrayList<DetailJsonCallback> existing = IN_FLIGHT_DETAIL_CALLBACKS.get(slug);
			if (existing != null) {
				if (callback != null) existing.add(callback);
				return;
			}
			ArrayList<DetailJsonCallback> waiters = new ArrayList<>();
			if (callback != null) waiters.add(callback);
			IN_FLIGHT_DETAIL_CALLBACKS.put(slug, waiters);
		}

		EXTRACT_EXECUTOR.execute(new Runnable() {
			@Override
			public void run() {
				HttpURLConnection conn = null;
				String json = "";
				try {
					URL url = new URL(DETAIL_API_PREFIX + Uri.encode(slug));
					conn = (HttpURLConnection) url.openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(4500);
					conn.setReadTimeout(4500);
					conn.setRequestProperty("User-Agent", UA);
					if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
						json = readAll(conn.getInputStream());
						if (!json.isEmpty()) {
							DETAIL_JSON_CACHE.put(slug, json);
						}
					}
				} catch (Throwable ignored) {
				} finally {
					if (conn != null) conn.disconnect();
				}

				final String finalJson = json != null ? json : "";
				// Start OK.ru extraction immediately in parallel before UI even parses episodes
				if (!finalJson.isEmpty()) {
					preExtractDefaultFromDetailJson(finalJson);
				}

				ArrayList<DetailJsonCallback> list;
				synchronized (IN_FLIGHT_DETAIL_CALLBACKS) {
					list = IN_FLIGHT_DETAIL_CALLBACKS.remove(slug);
				}
				if (list != null && !list.isEmpty()) {
					final ArrayList<DetailJsonCallback> toNotify = list;
					mainHandler.post(new Runnable() {
						@Override
						public void run() {
							for (DetailJsonCallback cb : toNotify) {
								if (cb != null) cb.onResult(finalJson);
							}
						}
					});
				}
			}
		});
	}

	private static void preExtractDefaultFromDetailJson(String json) {
		if (json == null || json.isEmpty()) return;
		try {
			JSONObject root = new JSONObject(json);
			JSONObject data = root.has("data") ? root.optJSONObject("data") : root;
			if (data == null) data = root;
			JSONArray episodes = data.optJSONArray("episodes");
			if (episodes == null) episodes = root.optJSONArray("episodes");
			if (episodes == null || episodes.length() == 0) return;

			// WatchActivity reverses the episodes array, so the last element is the newest default episode
			JSONObject firstEp = episodes.optJSONObject(episodes.length() - 1);
			if (firstEp == null) return;
			JSONArray servers = firstEp.optJSONArray("servers");
			if (servers == null || servers.length() == 0) return;

			String chosenName = "";
			String chosenLink = "";
			for (int i = 0; i < servers.length(); i++) {
				JSONObject srv = servers.optJSONObject(i);
				if (srv == null) continue;
				String sName = srv.optString("name", "");
				String sLink = srv.optString("link", "");
				if (sLink.isEmpty()) sLink = srv.optString("id", "");
				if (sLink.isEmpty()) sLink = srv.optString("url", "");
				if (sLink.isEmpty()) continue;
				if (chosenLink.isEmpty()) {
					chosenName = sName;
					chosenLink = sLink;
				}
				String low = sName.toLowerCase(Locale.US);
				if (low.contains("ok") || low.contains("odnoklassniki") || low.contains("df server") || sLink.toLowerCase(Locale.US).contains("ok.ru")) {
					chosenName = sName;
					chosenLink = sLink;
					break;
				}
			}
			if (!chosenLink.isEmpty()) {
				preExtract(chosenName, chosenLink);
			}
		} catch (Throwable ignored) {}
	}

	public static void preExtract(final String server, final String targetUrl) {
		if (targetUrl == null || targetUrl.trim().isEmpty()) return;
		String clean = normalizeTargetUrl(server, targetUrl);
		CachedExtraction cached = EXTRACTION_CACHE.get(clean);
		if (cached != null && !cached.isExpired()) return;
		if (IN_FLIGHT_PREEXTRACT.putIfAbsent(clean, Boolean.TRUE) != null) return;
		final String key = clean;
		extract(server, clean, new ExtractionCallback() {
			@Override public void onSuccess(ArrayList<String> q, ArrayList<String> u, String r, String c) {
				IN_FLIGHT_PREEXTRACT.remove(key);
			}
			@Override public void onNeedSniffer(String s, String r) {
				IN_FLIGHT_PREEXTRACT.remove(key);
			}
		});
	}

	public static String normalizeResolutionToP(String raw) {
		if (raw == null) return "720p";
		String s = raw.trim().toLowerCase(Locale.US);
		if (s.isEmpty()) return "720p";
		if (s.equals("auto") || s.equals("hls") || s.equals("master")) return "Auto";

		if (s.equals("mobile") || s.equals("ultra_low")) return "144p";
		if (s.equals("lowest") || s.equals("very_low")) return "240p";
		if (s.equals("low")) return "360p";
		if (s.equals("medium") || s.equals("sd") || s.equals("standard")) return "480p";
		if (s.equals("high") || s.equals("hd")) return "720p";
		if (s.equals("full") || s.equals("fullhd") || s.equals("full hd") || s.equals("fhd")) return "1080p";
		if (s.equals("2k") || s.equals("qhd") || s.equals("quad")) return "1440p";
		if (s.equals("4k") || s.equals("uhd") || s.equals("ultra")) return "2160p";

		Matcher mp = Pattern.compile("(?<![0-9])(\\d{3,4})p").matcher(s);
		if (mp.find()) {
			try {
				int v = Integer.parseInt(mp.group(1));
				if (v == 380) v = 360;
				if (v >= 144 && v <= 4320) return v + "p";
			} catch (Exception ignored) {}
		}

		Matcher m = Pattern.compile("(?<![0-9])(2160|1440|1080|720|540|480|380|360|240|144)(?![0-9])").matcher(s);
		if (m.find()) {
			String num = m.group(1);
			if ("380".equals(num)) num = "360";
			return num + "p";
		}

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

	public static void extract(final String server, final String targetUrl, final ExtractionCallback rawCallback) {
		if (targetUrl == null || targetUrl.trim().isEmpty() || rawCallback == null) return;

		final String finalTargetUrl = normalizeTargetUrl(server, targetUrl);
		final String serverKey = (server != null) ? server.trim().toLowerCase(Locale.US) : "";
		final String lowerUrl = finalTargetUrl.toLowerCase(Locale.US);
		final Handler mainHandler = new Handler(Looper.getMainLooper());
		final ExtractionCallback callback = wrapWithCache(finalTargetUrl, onceOnly(rawCallback));
		final String type = detectServer(serverKey, lowerUrl);

		CachedExtraction cached = EXTRACTION_CACHE.get(finalTargetUrl);
		if (cached != null && !cached.isExpired() && !cached.urls.isEmpty()) {
			boolean filesOk = true;
			for (String u : cached.urls) {
				if (u != null && u.startsWith("file://")) {
					if (!new java.io.File(u.substring(7)).exists()) {
						filesOk = false;
						break;
					}
				}
			}
			if (filesOk) {
				mainHandler.post(new Runnable() {
					@Override
					public void run() {
						callback.onSuccess(new ArrayList<>(cached.names), new ArrayList<>(cached.urls), cached.referer, cached.cookie);
					}
				});
				return;
			}
			EXTRACTION_CACHE.remove(finalTargetUrl);
		}

		// Selain OK.ru dan Dailymotion: langsung buka pakai iframe sendiri (tanpa ekstraksi)
		if (!"ok".equals(type) && !"okdirect".equals(type) && !"daily".equals(type)) {
			String embedUrl = buildEmbedUrlForNonOk(type, finalTargetUrl);
			String ref = getRefererForType(type, finalTargetUrl);
			postSniffer(mainHandler, callback, embedUrl, ref);
			return;
		}

		// Coalesce duplicate in-flight requests (e.g., preExtract already running when user taps Play)
		final ArrayList<ExtractionCallback> waiters;
		synchronized (IN_FLIGHT_CALLBACKS) {
			ArrayList<ExtractionCallback> existing = IN_FLIGHT_CALLBACKS.get(finalTargetUrl);
			if (existing != null) {
				existing.add(callback);
				return;
			}
			waiters = new ArrayList<>();
			waiters.add(callback);
			IN_FLIGHT_CALLBACKS.put(finalTargetUrl, waiters);
		}
		final ExtractionCallback fanoutCallback = new ExtractionCallback() {
			@Override
			public void onSuccess(ArrayList<String> qualityLabels, ArrayList<String> streamUrls, String referer, String dmCookie) {
				ArrayList<ExtractionCallback> list;
				synchronized (IN_FLIGHT_CALLBACKS) {
					list = IN_FLIGHT_CALLBACKS.remove(finalTargetUrl);
				}
				if (list != null) {
					for (ExtractionCallback cb : list) {
						cb.onSuccess(new ArrayList<>(qualityLabels), new ArrayList<>(streamUrls), referer, dmCookie);
					}
				}
			}
			@Override
			public void onNeedSniffer(String snifferUrl, String referer) {
				ArrayList<ExtractionCallback> list;
				synchronized (IN_FLIGHT_CALLBACKS) {
					list = IN_FLIGHT_CALLBACKS.remove(finalTargetUrl);
				}
				if (list != null) {
					for (ExtractionCallback cb : list) {
						cb.onNeedSniffer(snifferUrl, referer);
					}
				}
			}
		};

		EXTRACT_EXECUTOR.execute(new Runnable() {
			@Override
			public void run() {
				try {
					if ("okdirect".equals(type)) {
						ArrayList<String> names = new ArrayList<>();
						ArrayList<String> urls = new ArrayList<>();
						addUniqueQuality(names, urls, "720p", finalTargetUrl);
						postSuccess(mainHandler, fanoutCallback, names, urls, "https://ok.ru/", "");
					} else if ("daily".equals(type)) {
						extractDailymotion(finalTargetUrl, mainHandler, fanoutCallback);
					} else {
						extractOkRu(finalTargetUrl, mainHandler, fanoutCallback);
					}
				} catch (Throwable e) {
					String fbUrl = "daily".equals(type) ? buildEmbedUrlForNonOk("daily", finalTargetUrl) : finalTargetUrl;
					String fbRef = "daily".equals(type) ? "https://geo.dailymotion.com/" : "https://ok.ru/";
					postSniffer(mainHandler, fanoutCallback, fbUrl, fbRef);
				}
			}
		});
	}

	private static String buildEmbedUrlForNonOk(String type, String url) {
		if ("daily".equals(type)) {
			String dailyId = extractDailymotionId(url);
			if (!dailyId.isEmpty()) {
				return "https://geo.dailymotion.com/player/xid0t.html?video=" + Uri.encode(dailyId);
			}
		}
		// D-Tube, Rumble, Odysee, dan server lain pakai URL asli langsung agar tidak error domain
		return url;
	}

	// =====================================================================
	// DAILYMOTION (METADATA JSON + SESSION COOKIES + SPLIT AUDIO/VIDEO HLS)
	// =====================================================================

	private static volatile okhttp3.OkHttpClient dmOkHttpClient;

	private static okhttp3.OkHttpClient getDmOkHttpClient() {
		if (dmOkHttpClient == null) {
			dmOkHttpClient = new okhttp3.OkHttpClient.Builder()
				.connectTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
				.readTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
				.followRedirects(true)
				.followSslRedirects(true)
				.build();
		}
		return dmOkHttpClient;
	}

	private static String fetchDmOkHttp(String urlStr, String referer, Map<String, String> cookieJar) {
		okhttp3.Response resp = null;
		try {
			okhttp3.Request.Builder rb = new okhttp3.Request.Builder()
				.url(urlStr)
				.header("User-Agent", UA)
				.header("Accept", "*/*")
				.header("Accept-Language", "en-US,en;q=0.9")
				.header("Priority", "u=1, i")
				.header("Sec-Fetch-Dest", "empty")
				.header("Sec-Fetch-Mode", "cors")
				.header("Sec-Fetch-Site", "same-site");
			if (referer != null && !referer.isEmpty()) {
				rb.header("Referer", referer);
				URL r = new URL(referer);
				rb.header("Origin", r.getProtocol() + "://" + r.getHost());
			}
			if (cookieJar != null && !cookieJar.isEmpty()) {
				rb.header("Cookie", joinCookies(cookieJar));
			}
			resp = getDmOkHttpClient().newCall(rb.build()).execute();
			if (cookieJar != null) {
				for (String sc : resp.headers("Set-Cookie")) {
					String main = sc.split(";")[0];
					int eq = main.indexOf('=');
					if (eq > 0) cookieJar.put(main.substring(0, eq).trim(), main.substring(eq + 1).trim());
				}
			}
			if (!resp.isSuccessful() || resp.body() == null) return "";
			return resp.body().string();
		} catch (Throwable ignored) {
			return "";
		} finally {
			if (resp != null) {
				try { resp.close(); } catch (Throwable ignored) {}
			}
		}
	}

	public static boolean buildDailymotionStreamsFromMaster(
		String vidId,
		String cacheTargetUrl,
		String masterUrl,
		String m3u8Content,
		String cookieHeader,
		ArrayList<String> outNames,
		ArrayList<String> outUrls
	) {
		if (vidId == null || vidId.trim().isEmpty() || m3u8Content == null || !m3u8Content.contains("#EXTM3U")) {
			return false;
		}
		outNames.clear();
		outUrls.clear();
		parseDailymotionMasterHls(vidId.trim(), masterUrl != null ? masterUrl : "", m3u8Content, outNames, outUrls);
		sortQualities(outNames, outUrls);
		if (outUrls.isEmpty()) return false;
		String cookie = cookieHeader != null ? cookieHeader : "";
		CachedExtraction entry = new CachedExtraction(outNames, outUrls, "https://geo.dailymotion.com/", cookie);
		if (cacheTargetUrl != null && !cacheTargetUrl.trim().isEmpty()) {
			EXTRACTION_CACHE.put(normalizeTargetUrl("daily", cacheTargetUrl), entry);
		}
		EXTRACTION_CACHE.put("https://www.dailymotion.com/video/" + vidId.trim(), entry);
		return true;
	}

	private static void extractDailymotion(String finalTargetUrl, final Handler mainHandler, final ExtractionCallback callback) {
		final String vidId = extractDailymotionId(finalTargetUrl);
		final String fallbackEmbed = buildEmbedUrlForNonOk("daily", finalTargetUrl);
		if (vidId.isEmpty()) {
			postSniffer(mainHandler, callback, fallbackEmbed, "https://geo.dailymotion.com/");
			return;
		}

		Map<String, String> cookieJar = new LinkedHashMap<>();
		String metaUrl = "https://www.dailymotion.com/player/metadata/video/" + Uri.encode(vidId)
			+ "?embedder=https%3A%2F%2Fgeo.dailymotion.com%2F&app=com.dailymotion.neon&client_type=website";
		String metaBody = fetchDmOkHttp(metaUrl, "https://geo.dailymotion.com/", cookieJar);

		if (metaBody.isEmpty() || !metaBody.contains("qualities")) {
			String plainMetaUrl = "https://www.dailymotion.com/player/metadata/video/" + Uri.encode(vidId);
			String plainBody = fetchDmOkHttp(plainMetaUrl, "https://geo.dailymotion.com/", cookieJar);
			if (!plainBody.isEmpty()) metaBody = plainBody;
		}

		if (metaBody.isEmpty()) {
			postSniffer(mainHandler, callback, fallbackEmbed, "https://geo.dailymotion.com/");
			return;
		}

		String masterHlsUrl = "";
		ArrayList<String> names = new ArrayList<>();
		ArrayList<String> urls = new ArrayList<>();

		JSONObject qualitiesObj = null;
		try {
			JSONObject meta = new JSONObject(metaBody);
			qualitiesObj = meta.optJSONObject("qualities");
			if (qualitiesObj != null) {
				JSONArray autoArr = qualitiesObj.optJSONArray("auto");
				if (autoArr != null) {
					for (int i = 0; i < autoArr.length(); i++) {
						JSONObject entry = autoArr.optJSONObject(i);
						if (entry == null) continue;
						String u = cleanUrl(entry.optString("url", ""));
						if (!u.isEmpty() && (u.contains(".m3u8") || entry.optString("type", "").toLowerCase(Locale.US).contains("mpegurl"))) {
							masterHlsUrl = u;
							break;
						}
					}
				}
			}
		} catch (Exception ignored) {}

		String cookieHeader = joinCookies(cookieJar);

		// Fetch master HLS playlist with session cookies (required by cdndirector.dailymotion.com)
		if (!masterHlsUrl.isEmpty()) {
			String masterM3u8 = fetchDmOkHttp(masterHlsUrl, "https://geo.dailymotion.com/", cookieJar);
			cookieHeader = joinCookies(cookieJar);
			if (masterM3u8 != null && masterM3u8.contains("#EXTM3U")) {
				parseDailymotionMasterHls(vidId, masterHlsUrl, masterM3u8, names, urls);
			}
		}

		// Fill any missing direct qualities from metadata JSON as fallback
		if (qualitiesObj != null) {
			try {
				java.util.Iterator<String> keys = qualitiesObj.keys();
				while (keys.hasNext()) {
					String qKey = keys.next();
					if (qKey == null || "auto".equalsIgnoreCase(qKey)) continue;
					JSONArray arr = qualitiesObj.optJSONArray(qKey);
					if (arr == null) continue;
					for (int i = 0; i < arr.length(); i++) {
						JSONObject entry = arr.optJSONObject(i);
						if (entry == null) continue;
						String u = stripFragment(cleanUrl(entry.optString("url", "")));
						if (!u.isEmpty()) {
							addUniqueQuality(names, urls, normalizeResolutionToP(qKey), u);
							break;
						}
					}
				}
			} catch (Exception ignored) {}
		}

		// Cloudflare degrades non-browser TLS clients to 403 or single 380p stream:
		// escalate to WatchActivity's real Chrome WebView extractor whenever < 2 qualities were obtained.
		if (urls.size() >= 2) {
			postSuccess(mainHandler, callback, names, urls, "https://geo.dailymotion.com/", cookieHeader);
		} else {
			postSniffer(mainHandler, callback, fallbackEmbed, "https://geo.dailymotion.com/");
		}
	}

	private static String stripFragment(String url) {
		if (url == null) return "";
		int hash = url.indexOf('#');
		return hash >= 0 ? url.substring(0, hash) : url;
	}

	private static String resolveRelativeUrl(String baseUrl, String target) {
		if (target == null || target.trim().isEmpty()) return "";
		String clean = stripFragment(target.trim());
		if (clean.startsWith("http://") || clean.startsWith("https://")) return clean;
		try {
			return stripFragment(new URL(new URL(baseUrl), clean).toString());
		} catch (Exception e) {
			return clean;
		}
	}

	private static void parseDailymotionMasterHls(
		String vidId,
		String masterUrl,
		String m3u8Content,
		ArrayList<String> names,
		ArrayList<String> urls
	) {
		Map<String, String> audioGroupLines = new LinkedHashMap<>();
		String[] rawLines = m3u8Content.split("\\r?\\n");

		// 1. Collect separate audio group declarations (#EXT-X-MEDIA:TYPE=AUDIO)
		for (String rawLine : rawLines) {
			String line = rawLine.trim();
			if (line.startsWith("#EXT-X-MEDIA:") && line.contains("TYPE=AUDIO")) {
				Matcher gMatch = Pattern.compile("GROUP-ID=\"([^\"]+)\"").matcher(line);
				Matcher uMatch = Pattern.compile("URI=\"([^\"]+)\"").matcher(line);
				if (gMatch.find() && uMatch.find()) {
					String groupId = gMatch.group(1);
					String absAudioUri = resolveRelativeUrl(masterUrl, uMatch.group(1));
					String fixedLine = line.replace("URI=\"" + uMatch.group(1) + "\"", "URI=\"" + absAudioUri + "\"");
					if (!audioGroupLines.containsKey(groupId)) {
						audioGroupLines.put(groupId, fixedLine);
					}
				}
			}
		}

		// 2. Parse video variants, preferring H.264 (avc1) over AV1 (av01) for hardware decoder compatibility
		Map<String, String[]> chosenByRes = new LinkedHashMap<>(); // resLabel -> [streamInfLine, absVarUrl, audioGroup, isAvc1]
		for (int i = 0; i < rawLines.length; i++) {
			String line = rawLines[i].trim();
			if (!line.startsWith("#EXT-X-STREAM-INF:")) continue;
			String nextUrl = "";
			for (int j = i + 1; j < rawLines.length; j++) {
				String cand = rawLines[j].trim();
				if (cand.isEmpty()) continue;
				if (cand.startsWith("#")) break;
				nextUrl = cand;
				i = j;
				break;
			}
			if (nextUrl.isEmpty()) continue;

			String absVarUrl = resolveRelativeUrl(masterUrl, nextUrl);
			String resLabel = "";
			Matcher nameM = Pattern.compile("NAME=\"([^\"]+)\"").matcher(line);
			if (nameM.find()) {
				resLabel = normalizeResolutionToP(nameM.group(1));
			} else {
				Matcher resM = Pattern.compile("RESOLUTION=\\d+x(\\d+)").matcher(line);
				if (resM.find()) resLabel = normalizeResolutionToP(resM.group(1) + "p");
				else resLabel = guessLabel(absVarUrl, chosenByRes.size());
			}

			String codecs = "";
			Matcher codM = Pattern.compile("CODECS=\"([^\"]+)\"").matcher(line);
			if (codM.find()) codecs = codM.group(1).toLowerCase(Locale.US);
			boolean isAvc1 = codecs.contains("avc1") || (!codecs.contains("av01") && !codecs.contains("hev1") && !codecs.contains("hvc1"));

			String audioGroup = "";
			Matcher audM = Pattern.compile("AUDIO=\"([^\"]+)\"").matcher(line);
			if (audM.find()) audioGroup = audM.group(1);

			String[] existing = chosenByRes.get(resLabel);
			if (existing == null || (!"1".equals(existing[3]) && isAvc1)) {
				chosenByRes.put(resLabel, new String[]{line, absVarUrl, audioGroup, isAvc1 ? "1" : "0"});
			}
		}

		// 3. Emit playable URL per resolution (local mini-master preserving split AUDIO+VIDEO, or direct muxed URL)
		for (Map.Entry<String, String[]> en : chosenByRes.entrySet()) {
			String resLabel = en.getKey();
			String[] info = en.getValue();
			String streamInf = info[0];
			String varUrl = info[1];
			String audioGroup = info[2];
			String audioLine = (!audioGroup.isEmpty()) ? audioGroupLines.get(audioGroup) : null;

			if (audioLine != null && !audioLine.isEmpty()) {
				String localManifest = writeLocalDmManifest(vidId, resLabel, audioLine, streamInf, varUrl);
				if (!localManifest.isEmpty()) {
					addUniqueQuality(names, urls, resLabel, localManifest);
				}
			} else {
				addUniqueQuality(names, urls, resLabel, varUrl);
			}
		}
	}

	private static String writeLocalDmManifest(
		String vidId,
		String resLabel,
		String audioMediaLine,
		String streamInfLine,
		String variantUrl
	) {
		java.io.File baseDir = appCacheDir;
		if (baseDir == null) return "";
		try {
			java.io.File dir = new java.io.File(baseDir, "dm_hls");
			if (!dir.exists()) dir.mkdirs();
			String safeId = vidId.replaceAll("[^a-zA-Z0-9_-]", "");
			String safeRes = resLabel.replaceAll("[^a-zA-Z0-9]", "");
			String activePrefix = "dm_" + safeId + "_";
			java.io.File[] existing = dir.listFiles();
			if (existing != null && existing.length > 40) {
				long cutoff = System.currentTimeMillis() - (10L * 60L * 1000L);
				for (java.io.File f : existing) {
					if (!f.getName().startsWith(activePrefix) && f.lastModified() < cutoff) {
						try { f.delete(); } catch (Exception ignored) {}
					}
				}
			}
			java.io.File outFile = new java.io.File(dir, activePrefix + safeRes + ".m3u8");
			StringBuilder sb = new StringBuilder();
			sb.append("#EXTM3U\n");
			sb.append("#EXT-X-VERSION:6\n");
			sb.append(audioMediaLine).append("\n");
			sb.append(streamInfLine).append("\n");
			sb.append(variantUrl).append("\n");
			java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile);
			try {
				fos.write(sb.toString().getBytes("UTF-8"));
				fos.flush();
			} finally {
				fos.close();
			}
			return "file://" + outFile.getAbsolutePath();
		} catch (Exception e) {
			return "";
		}
	}

	private static String getRefererForType(String type, String url) {
		if ("daily".equals(type)) return "https://geo.dailymotion.com/";
		if ("dtube".equals(type)) return "https://d.tube/";
		if ("rumble".equals(type)) return "https://rumble.com/";
		if ("odysee".equals(type)) return "https://odysee.com/";
		return url;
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

		if (serverKey.matches("^ok($|[^a-z].*|ru.*)") || serverKey.contains("odnoklassniki") || serverKey.contains("df server")) return "ok";
		if (serverKey.contains("daily")) return "daily";
		if (serverKey.contains("d-tube") || serverKey.contains("dtube")) return "dtube";
		if (serverKey.contains("rumble")) return "rumble";
		if (serverKey.contains("odysee")) return "odysee";
		return "generic";
	}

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
	// OK.RU (DF SERVER)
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

	private static void extractOkRu(String finalTargetUrl, final Handler mainHandler, final ExtractionCallback callback) {
		final String vidId = extractOkId(finalTargetUrl);
		final String embedUrl = !vidId.isEmpty() ? "https://ok.ru/videoembed/" + vidId : finalTargetUrl;

		if (vidId.isEmpty()) {
			ArrayList<String> names = new ArrayList<>();
			ArrayList<String> urls = new ArrayList<>();
			String cookie = "";
			String hls = "";
			try {
				HttpFetchResult r = fetchHttp(embedUrl, "https://ok.ru/", true);
				cookie = r.cookie;
				hls = parseOkHtml(r.body, names, urls);
			} catch (Exception ignored) {}
			if (urls.isEmpty() && !hls.isEmpty()) addUniqueQuality(names, urls, "Auto", hls);
			if (!urls.isEmpty()) postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", cookie);
			else postSniffer(mainHandler, callback, embedUrl, "https://ok.ru/");
			return;
		}

		// Race metadata JSON API + embed HTML + lightweight mobile page; first valid result wins immediately.
		final AtomicBoolean won = new AtomicBoolean(false);
		final java.util.concurrent.CountDownLatch raceLatch = new java.util.concurrent.CountDownLatch(3);

		EXTRACT_EXECUTOR.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String api = postHttp("https://ok.ru/dk?cmd=videoPlayerMetadata",
						"cmd=videoPlayerMetadata&mid=" + vidId,
						"application/x-www-form-urlencoded", "https://ok.ru/");
					if (api != null && !api.trim().isEmpty()) {
						ArrayList<String> names = new ArrayList<>();
						ArrayList<String> urls = new ArrayList<>();
						String hls = parseOkMetadata(new JSONObject(api), names, urls);
						if (urls.isEmpty() && !hls.isEmpty()) addUniqueQuality(names, urls, "Auto", hls);
						if (!urls.isEmpty() && won.compareAndSet(false, true)) {
							postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", "");
						}
					}
				} catch (Exception ignored) {
				} finally {
					raceLatch.countDown();
				}
			}
		});

		EXTRACT_EXECUTOR.execute(new Runnable() {
			@Override
			public void run() {
				try {
					HttpFetchResult r = fetchHttp("https://m.ok.ru/video/" + vidId, "https://m.ok.ru/", true);
					ArrayList<String> names = new ArrayList<>();
					ArrayList<String> urls = new ArrayList<>();
					String hls = parseOkHtml(r.body, names, urls);
					if (urls.isEmpty() && !hls.isEmpty()) addUniqueQuality(names, urls, "Auto", hls);
					if (!urls.isEmpty() && won.compareAndSet(false, true)) {
						postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", r.cookie);
					}
				} catch (Exception ignored) {
				} finally {
					raceLatch.countDown();
				}
			}
		});

		try {
			HttpFetchResult r = fetchHttp(embedUrl, "https://ok.ru/", true);
			ArrayList<String> names = new ArrayList<>();
			ArrayList<String> urls = new ArrayList<>();
			String hls = parseOkHtml(r.body, names, urls);
			if (urls.isEmpty() && !hls.isEmpty()) addUniqueQuality(names, urls, "Auto", hls);
			if (!urls.isEmpty() && won.compareAndSet(false, true)) {
				postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", r.cookie);
			}
		} catch (Exception ignored) {
		} finally {
			raceLatch.countDown();
		}

		if (won.get()) return;
		try {
			raceLatch.await(4500, java.util.concurrent.TimeUnit.MILLISECONDS);
		} catch (InterruptedException ignored) {}
		if (won.get()) return;

		// Final fallback: full video page
		ArrayList<String> names = new ArrayList<>();
		ArrayList<String> urls = new ArrayList<>();
		String cookie = "";
		String hls = "";
		try {
			HttpFetchResult r = fetchHttp("https://ok.ru/video/" + vidId, "https://ok.ru/", true);
			cookie = r.cookie;
			hls = parseOkHtml(r.body, names, urls);
		} catch (Exception ignored) {}
		if (urls.isEmpty() && !hls.isEmpty()) addUniqueQuality(names, urls, "Auto", hls);
		if (!urls.isEmpty()) {
			postSuccess(mainHandler, callback, names, urls, "https://ok.ru/", cookie);
		} else {
			postSniffer(mainHandler, callback, embedUrl, "https://ok.ru/");
		}
	}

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
				if (urls.size() >= 6) break;
			}
		}

		if (urls.isEmpty()) {
			Matcher mOk = Pattern.compile("(https?://[^\"'\\s<>\\\\]*(?:okcdn\\.ru|mycdn\\.me)[^\"'\\s<>\\\\]*)").matcher(unescaped);
			while (mOk.find()) {
				String u = cleanUrl(mOk.group(1));
				if (!urls.contains(u)) addUniqueQuality(names, urls, guessLabel(u, names.size()), u);
				if (urls.size() >= 6) break;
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

	private static void addUniqueQuality(ArrayList<String> names, ArrayList<String> urls, String label, String url) {
		if (url == null || url.trim().isEmpty()) return;
		String cleanLabel = "Auto".equalsIgnoreCase(label.trim()) ? "Auto" : normalizeResolutionToP(label);
		int existingIdx = names.indexOf(cleanLabel);
		if (existingIdx >= 0) {
			urls.set(existingIdx, url);
		} else {
			names.add(cleanLabel);
			urls.add(url);
		}
	}

	private static int qualityValue(String label) {
		if (label == null || "Auto".equalsIgnoreCase(label.trim())) return 999999;
		try { return Integer.parseInt(label.replace("p", "").replaceAll("[^0-9]", "")); } catch (Exception e) { return 0; }
	}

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

	private static ExtractionCallback wrapWithCache(final String cacheKey, final ExtractionCallback delegate) {
		return new ExtractionCallback() {
			@Override
			public void onSuccess(ArrayList<String> qualityLabels, ArrayList<String> streamUrls, String referer, String dmCookie) {
				if (streamUrls != null && !streamUrls.isEmpty() && qualityLabels != null) {
					EXTRACTION_CACHE.put(cacheKey, new CachedExtraction(qualityLabels, streamUrls, referer != null ? referer : "", dmCookie != null ? dmCookie : ""));
				}
				delegate.onSuccess(qualityLabels, streamUrls, referer, dmCookie);
			}

			@Override
			public void onNeedSniffer(String snifferUrl, String referer) {
				delegate.onNeedSniffer(snifferUrl, referer);
			}
		};
	}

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

	private static class HttpFetchResult {
		final String body;
		final String cookie;
		HttpFetchResult(String body, String cookie) {
			this.body = (body != null) ? body : "";
			this.cookie = (cookie != null) ? cookie : "";
		}
	}

	private static HttpFetchResult fetchHttp(String targetUrl, String referer, boolean saveCookies) throws Exception {
		Map<String, String> jar = new LinkedHashMap<>();
		HttpFetchResult res = fetchHttpWithJar(targetUrl, referer, jar);
		return new HttpFetchResult(res.body, saveCookies ? res.cookie : "");
	}

	private static HttpFetchResult fetchHttpWithJar(String targetUrl, String referer, Map<String, String> jar) throws Exception {
		String currentUrl = targetUrl;
		if (jar == null) jar = new LinkedHashMap<>();

		for (int redirectCount = 0; redirectCount < 6; redirectCount++) {
			URL url = new URL(currentUrl);
			HttpURLConnection conn = (HttpURLConnection) url.openConnection();
			try {
				conn.setRequestMethod("GET");
				conn.setConnectTimeout(4500);
				conn.setReadTimeout(4500);
				conn.setInstanceFollowRedirects(false);
				conn.setRequestProperty("User-Agent", UA);
				conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8");
				if (referer != null && !referer.isEmpty()) {
					conn.setRequestProperty("Referer", referer);
					try {
						URL r = new URL(referer);
						conn.setRequestProperty("Origin", r.getProtocol() + "://" + r.getHost());
					} catch (Exception ignored) {}
				}
				if (!jar.isEmpty()) conn.setRequestProperty("Cookie", joinCookies(jar));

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
				return new HttpFetchResult(body, joinCookies(jar));
			} finally {
				conn.disconnect();
			}
		}
		return new HttpFetchResult("", joinCookies(jar));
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
				if (sb.length() > 2500000) break;
			}
			return sb.toString();
		} finally {
			reader.close();
		}
	}

	private static String postHttp(String apiUrl, String payload, String contentType, String referer) throws Exception {
		URL url = new URL(apiUrl);
		HttpURLConnection conn = (HttpURLConnection) url.openConnection();
		try {
			conn.setRequestMethod("POST");
			conn.setConnectTimeout(4500);
			conn.setReadTimeout(4500);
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
}
