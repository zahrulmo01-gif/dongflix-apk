package com.dongflix;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class FeedStorageConfig {

	// Isi kredensial Cloudflare R2 di sini agar upload foto & video story aktif
	public static final String R2_ACCOUNT_ID = "52c5c6f57b0c83009b943321eb407602";
	public static final String R2_BUCKET_NAME = "dongflix";
	public static final String R2_ACCESS_KEY_ID = "eb308f2c0c07a068b4749dfbc66e1842";
	public static final String R2_SECRET_ACCESS_KEY = "15dcc63f4edfb5eecf917b3cc83e77ee751c967efc1c88ef3ce51551f9d5882c";
	public static final String R2_PUBLIC_BASE_URL = "https://pub-a881e014314a40c29dbb62a2ea697977.r2.dev";

	// Isi kredensial Supabase di sini agar database story & feed tersimpan di Supabase
	public static final String SUPABASE_URL = "https://tqlytpbtpksnvygifwmp.supabase.co";
	public static final String SUPABASE_ANON_KEY = "sb_publishable_rtqa8wrf0jU4t_3iqghN0w_4Zz8YqcU";

	private static final ExecutorService IO_EXEC = Executors.newCachedThreadPool();
	private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

	private FeedStorageConfig() {}

	public static boolean isR2Configured() {
		return !R2_ACCOUNT_ID.isEmpty()
			&& !R2_BUCKET_NAME.isEmpty()
			&& !R2_ACCESS_KEY_ID.isEmpty()
			&& !R2_SECRET_ACCESS_KEY.isEmpty()
			&& !R2_PUBLIC_BASE_URL.isEmpty();
	}

	public static boolean isSupabaseConfigured() {
		return !SUPABASE_URL.isEmpty() && !SUPABASE_ANON_KEY.isEmpty();
	}

	public interface R2UploadCallback {
		void onSuccess(String publicUrl);
		void onError(String message);
	}

	public interface SupabaseListCallback {
		void onSuccess(ArrayList<HashMap<String, Object>> stories);
		void onError(String message);
	}

	public interface SupabasePostCallback {
		void onSuccess();
		void onError(String message);
	}

	public interface SupabaseCommentLikesCallback {
		void onSuccess(Map<String, Set<String>> likesByCommentId);
		void onError(String message);
	}

	public static void uploadMediaToR2(
		final Context context,
		final Uri fileUri,
		final String folder,
		final String mimeType,
		final String ext,
		final R2UploadCallback callback
	) {
		if (!isR2Configured()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Konfigurasi Cloudflare R2 belum diisi");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String cleanExt = (ext == null || ext.trim().isEmpty()) ? "bin" : ext.trim().toLowerCase(Locale.US);
					String contentType = (mimeType == null || mimeType.trim().isEmpty()) ? "application/octet-stream" : mimeType;
					byte[] bytes;
					if (contentType.startsWith("image/") && !contentType.contains("gif") && !contentType.contains("webp")) {
						bytes = compressImageBytes(context, fileUri);
						cleanExt = "webp";
						contentType = "image/webp";
					} else if (contentType.startsWith("video/")) {
						bytes = compressVideoBytes(context, fileUri);
						cleanExt = "mp4";
						contentType = "video/mp4";
					} else {
						bytes = readUriBytes(context, fileUri);
					}
					if (bytes == null || bytes.length == 0) {
						postErr("Gagal membaca file media");
						return;
					}
					String objectKey = folder + "/" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + cleanExt;
					String host = R2_ACCOUNT_ID + ".r2.cloudflarestorage.com";
					String endpoint = "https://" + host + "/" + R2_BUCKET_NAME + "/" + objectKey;

					SimpleDateFormat amzFmt = new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US);
					amzFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
					SimpleDateFormat dateFmt = new SimpleDateFormat("yyyyMMdd", Locale.US);
					dateFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
					Date now = new Date();
					String amzDate = amzFmt.format(now);
					String dateStamp = dateFmt.format(now);

					String payloadHash = sha256Hex(bytes);
					String canonicalUri = "/" + R2_BUCKET_NAME + "/" + objectKey;
					String canonicalHeaders = "host:" + host + "\n"
						+ "x-amz-content-sha256:" + payloadHash + "\n"
						+ "x-amz-date:" + amzDate + "\n";
					String signedHeaders = "host;x-amz-content-sha256;x-amz-date";
					String canonicalRequest = "PUT\n" + canonicalUri + "\n\n" + canonicalHeaders + "\n" + signedHeaders + "\n" + payloadHash;

					String credentialScope = dateStamp + "/auto/s3/aws4_request";
					String stringToSign = "AWS4-HMAC-SHA256\n" + amzDate + "\n" + credentialScope + "\n" + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
					byte[] signingKey = getSignatureKey(R2_SECRET_ACCESS_KEY, dateStamp, "auto", "s3");
					String signature = bytesToHex(hmacSha256(signingKey, stringToSign));
					String authHeader = "AWS4-HMAC-SHA256 Credential=" + R2_ACCESS_KEY_ID + "/" + credentialScope
						+ ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;

					HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
					conn.setRequestMethod("PUT");
					conn.setDoOutput(true);
					conn.setConnectTimeout(25000);
					conn.setReadTimeout(60000);
					conn.setRequestProperty("Host", host);
					conn.setRequestProperty("Content-Type", contentType);
					conn.setRequestProperty("x-amz-content-sha256", payloadHash);
					conn.setRequestProperty("x-amz-date", amzDate);
					conn.setRequestProperty("Authorization", authHeader);
					conn.setFixedLengthStreamingMode(bytes.length);

					OutputStream os = conn.getOutputStream();
					os.write(bytes);
					os.flush();
					os.close();

					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						String base = R2_PUBLIC_BASE_URL.endsWith("/") ? R2_PUBLIC_BASE_URL.substring(0, R2_PUBLIC_BASE_URL.length() - 1) : R2_PUBLIC_BASE_URL;
						final String publicUrl = base + "/" + objectKey;
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess(publicUrl);
							}
						});
					} else {
						postErr("Upload R2 gagal (HTTP " + code + ")");
					}
				} catch (Exception e) {
					postErr("Upload R2 error: " + e.getMessage());
				}
			}

			private void postErr(final String msg) {
				MAIN_HANDLER.post(new Runnable() {
					@Override public void run() {
						if (callback != null) callback.onError(msg);
					}
				});
			}
		});
	}

	public static void fetchStoriesFromSupabase(final SupabaseListCallback callback) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
					iso.setTimeZone(TimeZone.getTimeZone("UTC"));
					String nowIso = iso.format(new Date());

					// Auto-hapus story yang sudah lewat 24 jam dari Cloudflare R2 & Supabase
					cleanupExpiredStoriesSync(base, nowIso);

					String urlStr = base + "/rest/v1/stories?select=*&expires_at=gt." + nowIso + "&order=created_at.desc&limit=50";

					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);

					int code = conn.getResponseCode();
					InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
					String raw = readStream(is);
					conn.disconnect();

					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("id", o.optString("id", ""));
							m.put("author_email", o.optString("author_email", ""));
							m.put("author_name", o.optString("author_name", "Pengguna"));
							m.put("author_username", o.optString("author_username", ""));
							m.put("author_avatar", o.optString("author_avatar", ""));
							m.put("media_type", o.optString("media_type", "text"));
							m.put("media_url", o.optString("media_url", ""));
							m.put("caption", o.optString("caption", ""));
							m.put("bg_color", o.optString("bg_color", "#1E293B"));
							m.put("created_at", o.optString("created_at", ""));
							list.add(m);
						}
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess(list);
							}
						});
					} else {
						postErr("Supabase HTTP " + code);
					}
				} catch (Exception e) {
					postErr(e.getMessage());
				}
			}

			private void postErr(final String msg) {
				MAIN_HANDLER.post(new Runnable() {
					@Override public void run() {
						if (callback != null) callback.onError(msg != null ? msg : "Gagal memuat story");
					}
				});
			}
		});
	}

	public static void createStoryInSupabase(
		final String authorEmail,
		final String authorName,
		final String authorUsername,
		final String authorAvatar,
		final String mediaType,
		final String mediaUrl,
		final String caption,
		final String bgColor,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Konfigurasi Supabase belum diisi");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
					iso.setTimeZone(TimeZone.getTimeZone("UTC"));
					long nowMs = System.currentTimeMillis();
					String createdIso = iso.format(new Date(nowMs));
					String expiresIso = iso.format(new Date(nowMs + 24L * 60L * 60L * 1000L));

					JSONObject body = new JSONObject();
					body.put("author_email", authorEmail != null ? authorEmail : "");
					body.put("author_name", authorName != null ? authorName : "Pengguna");
					body.put("author_username", authorUsername != null ? authorUsername : "");
					body.put("author_avatar", authorAvatar != null ? authorAvatar : "");
					body.put("media_type", mediaType != null ? mediaType : "text");
					body.put("media_url", mediaUrl != null ? mediaUrl : "");
					body.put("caption", caption != null ? caption : "");
					body.put("bg_color", bgColor != null ? bgColor : "#1E293B");
					body.put("created_at", createdIso);
					body.put("expires_at", expiresIso);

					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/stories").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "return=minimal");

					byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
					OutputStream os = conn.getOutputStream();
					os.write(payload);
					os.flush();
					os.close();

					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess();
							}
						});
					} else {
						postErr("Supabase HTTP " + code);
					}
				} catch (Exception e) {
					postErr(e.getMessage());
				}
			}

			private void postErr(final String msg) {
				MAIN_HANDLER.post(new Runnable() {
					@Override public void run() {
						if (callback != null) callback.onError(msg != null ? msg : "Gagal menyimpan story");
					}
				});
			}
		});
	}

	private static void cleanupExpiredStoriesSync(String base, String nowIso) {
		try {
			String expUrl = base + "/rest/v1/stories?select=id,media_url&expires_at=lte." + nowIso + "&limit=30";
			HttpURLConnection conn = (HttpURLConnection) new URL(expUrl).openConnection();
			conn.setRequestMethod("GET");
			conn.setConnectTimeout(10000);
			conn.setReadTimeout(10000);
			conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
			conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
			int code = conn.getResponseCode();
			if (code >= 200 && code < 300) {
				String raw = readStream(conn.getInputStream());
				conn.disconnect();
				JSONArray arr = new JSONArray(raw);
				if (arr.length() > 0) {
					for (int i = 0; i < arr.length(); i++) {
						JSONObject o = arr.optJSONObject(i);
						if (o == null) continue;
						String mUrl = o.optString("media_url", "");
						if (!mUrl.isEmpty()) deleteMediaFromR2Sync(mUrl);
					}
					HttpURLConnection delConn = (HttpURLConnection) new URL(base + "/rest/v1/stories?expires_at=lte." + nowIso).openConnection();
					delConn.setRequestMethod("DELETE");
					delConn.setConnectTimeout(10000);
					delConn.setReadTimeout(10000);
					delConn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					delConn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					delConn.getResponseCode();
					delConn.disconnect();
				}
			} else {
				conn.disconnect();
			}
		} catch (Exception ignored) {}
	}

	private static void deleteMediaFromR2Sync(String publicUrl) {
		if (!isR2Configured() || publicUrl == null || publicUrl.trim().isEmpty()) return;
		try {
			String base = R2_PUBLIC_BASE_URL.endsWith("/") ? R2_PUBLIC_BASE_URL.substring(0, R2_PUBLIC_BASE_URL.length() - 1) : R2_PUBLIC_BASE_URL;
			String objectKey = publicUrl.startsWith(base + "/") ? publicUrl.substring((base + "/").length()) : "";
			if (objectKey.isEmpty()) return;

			String host = R2_ACCOUNT_ID + ".r2.cloudflarestorage.com";
			String endpoint = "https://" + host + "/" + R2_BUCKET_NAME + "/" + objectKey;
			SimpleDateFormat amzFmt = new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US);
			amzFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
			SimpleDateFormat dateFmt = new SimpleDateFormat("yyyyMMdd", Locale.US);
			dateFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
			Date now = new Date();
			String amzDate = amzFmt.format(now);
			String dateStamp = dateFmt.format(now);

			String payloadHash = sha256Hex(new byte[0]);
			String canonicalUri = "/" + R2_BUCKET_NAME + "/" + objectKey;
			String canonicalHeaders = "host:" + host + "\n"
				+ "x-amz-content-sha256:" + payloadHash + "\n"
				+ "x-amz-date:" + amzDate + "\n";
			String signedHeaders = "host;x-amz-content-sha256;x-amz-date";
			String canonicalRequest = "DELETE\n" + canonicalUri + "\n\n" + canonicalHeaders + "\n" + signedHeaders + "\n" + payloadHash;

			String credentialScope = dateStamp + "/auto/s3/aws4_request";
			String stringToSign = "AWS4-HMAC-SHA256\n" + amzDate + "\n" + credentialScope + "\n" + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
			byte[] signingKey = getSignatureKey(R2_SECRET_ACCESS_KEY, dateStamp, "auto", "s3");
			String signature = bytesToHex(hmacSha256(signingKey, stringToSign));
			String authHeader = "AWS4-HMAC-SHA256 Credential=" + R2_ACCESS_KEY_ID + "/" + credentialScope
				+ ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;

			HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
			conn.setRequestMethod("DELETE");
			conn.setConnectTimeout(15000);
			conn.setReadTimeout(15000);
			conn.setRequestProperty("Host", host);
			conn.setRequestProperty("x-amz-content-sha256", payloadHash);
			conn.setRequestProperty("x-amz-date", amzDate);
			conn.setRequestProperty("Authorization", authHeader);
			conn.getResponseCode();
			conn.disconnect();
		} catch (Exception ignored) {}
	}

	public static void deleteStoryFromSupabase(
		final String storyId,
		final String mediaUrl,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured() || storyId == null || storyId.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Story tidak ditemukan");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					if (mediaUrl != null && !mediaUrl.trim().isEmpty()) {
						String trimmed = mediaUrl.trim();
						if (trimmed.startsWith("[")) {
							try {
								JSONArray arr = new JSONArray(trimmed);
								for (int i = 0; i < arr.length(); i++) {
									String u = arr.optString(i, "");
									if (!u.isEmpty()) deleteMediaFromR2Sync(u);
								}
							} catch (Exception ignored) {}
						} else {
							deleteMediaFromR2Sync(trimmed);
						}
					}
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String urlStr = base + "/rest/v1/stories?id=eq." + URLEncoder.encode(storyId.trim(), "UTF-8");
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("DELETE");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Prefer", "return=minimal");

					int code = conn.getResponseCode();
					String errBody = (code >= 200 && code < 300) ? "" : readStream(conn.getErrorStream());
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess();
							}
						});
					} else {
						final String errMsg = "Gagal hapus (" + code + "): " + errBody;
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onError(errMsg);
							}
						});
					}
				} catch (Exception e) {
					final String msg = e.getMessage();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError(msg != null ? msg : "Gagal menghapus story");
						}
					});
				}
			}
		});
	}

	public static void fetchPostsFromSupabase(final SupabaseListCallback callback) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String urlStr = base + "/rest/v1/posts?select=*&order=created_at.desc&limit=50";
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
					String raw = readStream(is);
					conn.disconnect();
					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("id", o.optString("id", ""));
							m.put("author_email", o.optString("author_email", ""));
							m.put("author_name", o.optString("author_name", "Pengguna"));
							m.put("author_username", o.optString("author_username", ""));
							m.put("author_avatar", o.optString("author_avatar", ""));
							m.put("media_type", o.optString("media_type", "text"));
							m.put("media_url", o.optString("media_url", ""));
							m.put("caption", o.optString("caption", ""));
							m.put("likes_count", o.optInt("likes_count", 0));
							m.put("views_count", o.optInt("views_count", 0));
							m.put("comments_count", o.optInt("comments_count", 0));
							m.put("shares_count", o.optInt("shares_count", 0));
							m.put("created_at", o.optString("created_at", ""));
							list.add(m);
						}
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess(list);
							}
						});
					} else {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onError("Gagal memuat postingan");
							}
						});
					}
				} catch (Exception e) {
					final String msg = e.getMessage();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError(msg != null ? msg : "Gagal memuat postingan");
						}
					});
				}
			}
		});
	}

	public static void createPostInSupabase(
		final String authorEmail,
		final String authorName,
		final String authorUsername,
		final String authorAvatar,
		final String mediaType,
		final String mediaUrl,
		final String caption,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Konfigurasi Supabase belum diisi");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
					iso.setTimeZone(TimeZone.getTimeZone("UTC"));
					JSONObject body = new JSONObject();
					body.put("author_email", authorEmail != null ? authorEmail : "");
					body.put("author_name", authorName != null ? authorName : "Pengguna");
					body.put("author_username", authorUsername != null ? authorUsername : "");
					body.put("author_avatar", authorAvatar != null ? authorAvatar : "");
					body.put("media_type", mediaType != null ? mediaType : "text");
					body.put("media_url", mediaUrl != null ? mediaUrl : "");
					body.put("caption", caption != null ? caption : "");
					body.put("likes_count", 0);
					body.put("created_at", iso.format(new Date()));

					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/posts").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "return=minimal");
					byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
					OutputStream os = conn.getOutputStream();
					os.write(payload);
					os.flush();
					os.close();
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess();
							}
						});
					} else {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onError("Supabase HTTP " + code);
							}
						});
					}
				} catch (Exception e) {
					final String msg = e.getMessage();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError(msg != null ? msg : "Gagal membuat postingan");
						}
					});
				}
			}
		});
	}

	public static void deletePostFromSupabase(final String postId, final String mediaUrl, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || postId == null || postId.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Postingan tidak ditemukan");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					if (mediaUrl != null && !mediaUrl.trim().isEmpty()) {
						String trimmed = mediaUrl.trim();
						if (trimmed.startsWith("[")) {
							try {
								JSONArray arr = new JSONArray(trimmed);
								for (int i = 0; i < arr.length(); i++) {
									String u = arr.optString(i, "");
									if (!u.isEmpty()) deleteMediaFromR2Sync(u);
								}
							} catch (Exception ignored) {}
						} else {
							deleteMediaFromR2Sync(trimmed);
						}
					}
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/posts?id=eq." + postId.trim()).openConnection();
					conn.setRequestMethod("DELETE");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess();
							}
						});
					} else {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onError("Gagal menghapus postingan");
							}
						});
					}
				} catch (Exception e) {
					final String msg = e.getMessage();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError(msg != null ? msg : "Gagal menghapus postingan");
						}
					});
				}
			}
		});
	}

	public static void updatePostLikesInSupabase(final String postId, final int newLikesCount) {
		if (!isSupabaseConfigured() || postId == null || postId.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					JSONObject body = new JSONObject();
					body.put("likes_count", Math.max(0, newLikesCount));
					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/posts?id=eq." + postId.trim()).openConnection();
					conn.setRequestMethod("PATCH");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					conn.getResponseCode();
					conn.disconnect();
				} catch (Exception ignored) {}
			}
		});
	}

	public static void sendPrivateMessageToSupabase(
		final String senderEmail,
		final String receiverEmail,
		final String message,
		final String storyRef,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Konfigurasi Supabase belum diisi");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
					iso.setTimeZone(TimeZone.getTimeZone("UTC"));
					String nowIso = iso.format(new Date());

					JSONObject body = new JSONObject();
					body.put("sender_email", senderEmail != null ? senderEmail.trim().toLowerCase(Locale.US) : "");
					body.put("receiver_email", receiverEmail != null ? receiverEmail.trim().toLowerCase(Locale.US) : "");
					body.put("message", message != null ? message : "");
					body.put("story_ref", storyRef != null ? storyRef : "");
					body.put("created_at", nowIso);

					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/private_messages").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "return=minimal");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess();
							}
						});
					} else {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onError("Gagal mengirim pesan");
							}
						});
					}
				} catch (Exception e) {
					final String msg = e.getMessage();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError(msg != null ? msg : "Gagal mengirim pesan");
						}
					});
				}
			}
		});
	}

	public static void fetchPrivateMessagesForUser(final String myEmail, final SupabaseListCallback callback) {
		if (!isSupabaseConfigured() || myEmail == null || myEmail.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String em = URLEncoder.encode(myEmail.trim().toLowerCase(Locale.US), "UTF-8");
					String urlStr = base + "/rest/v1/private_messages?or=(sender_email.eq." + em + ",receiver_email.eq." + em + ")&order=created_at.desc&limit=100";
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("id", o.optString("id", ""));
							m.put("sender_email", o.optString("sender_email", ""));
							m.put("receiver_email", o.optString("receiver_email", ""));
							m.put("message", o.optString("message", ""));
							m.put("story_ref", o.optString("story_ref", ""));
							m.put("created_at", o.optString("created_at", ""));
							m.put("is_read", String.valueOf(o.optBoolean("is_read", false)));
							list.add(m);
						}
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess(list);
							}
						});
					} else {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onError("Gagal memuat pesan pribadi");
							}
						});
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError("Gagal memuat pesan pribadi");
						}
					});
				}
			}
		});
	}

	public static void createFeedNotificationInSupabase(
		final String recipientEmail,
		final String actorEmail,
		final String type,
		final String postId,
		final String message
	) {
		if (!isSupabaseConfigured()) return;
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				createFeedNotificationSync(recipientEmail, actorEmail, type, postId, message);
			}
		});
	}

	private static void createFeedNotificationSync(String recipientEmail, String actorEmail, String type, String postId, String message) {
		try {
			if (recipientEmail == null || recipientEmail.trim().isEmpty()) return;
			String r = recipientEmail.trim().toLowerCase(Locale.US);
			String a = actorEmail != null ? actorEmail.trim().toLowerCase(Locale.US) : "";
			if (r.equals(a)) return;
			String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
			SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
			iso.setTimeZone(TimeZone.getTimeZone("UTC"));
			JSONObject body = new JSONObject();
			body.put("recipient_email", r);
			body.put("actor_email", a);
			body.put("type", type != null ? type : "like");
			body.put("post_id", postId != null ? postId : "");
			body.put("message", message != null ? message : "");
			body.put("is_read", false);
			body.put("created_at", iso.format(new Date()));

			HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/feed_notifications").openConnection();
			conn.setRequestMethod("POST");
			conn.setDoOutput(true);
			conn.setConnectTimeout(10000);
			conn.setReadTimeout(10000);
			conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
			conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
			conn.setRequestProperty("Content-Type", "application/json");
			OutputStream os = conn.getOutputStream();
			os.write(body.toString().getBytes(StandardCharsets.UTF_8));
			os.flush();
			os.close();
			conn.getResponseCode();
			conn.disconnect();
		} catch (Exception ignored) {}
	}

	public static void fetchFeedNotificationsFromSupabase(final String myEmail, final SupabaseListCallback callback) {
		if (!isSupabaseConfigured() || myEmail == null || myEmail.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String em = URLEncoder.encode(myEmail.trim().toLowerCase(Locale.US), "UTF-8");
					String urlStr = base + "/rest/v1/feed_notifications?recipient_email=eq." + em + "&order=created_at.desc&limit=40";
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(12000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("id", o.optString("id", ""));
							m.put("actor_email", o.optString("actor_email", ""));
							m.put("type", o.optString("type", "like"));
							m.put("post_id", o.optString("post_id", ""));
							m.put("message", o.optString("message", ""));
							m.put("created_at", o.optString("created_at", ""));
							list.add(m);
						}
					}
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(list);
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
						}
					});
				}
			}
		});
	}

	public static void updatePostViewsInSupabase(final String postId, final int newViewsCount) {
		patchPostCountInSupabase(postId, "views_count", newViewsCount);
	}

	public static void updatePostCaptionInSupabase(final String postId, final String newCaption, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || postId == null || postId.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					JSONObject body = new JSONObject();
					body.put("caption", newCaption != null ? newCaption : "");
					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/posts?id=eq." + URLEncoder.encode(postId.trim(), "UTF-8")).openConnection();
					conn.setRequestMethod("PATCH");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					final int code = conn.getResponseCode();
					conn.disconnect();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) {
								if (code >= 200 && code < 300) callback.onSuccess();
								else callback.onError("Gagal memperbarui nama suara");
							}
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() { if (callback != null) callback.onError("Gagal memperbarui nama suara"); }
					});
				}
			}
		});
	}

	public static void editPrivateMessageInSupabase(final String msgId, final String newMessage, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || msgId == null || msgId.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					JSONObject body = new JSONObject();
					body.put("message", newMessage != null ? newMessage : "");
					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/private_messages?id=eq." + URLEncoder.encode(msgId.trim(), "UTF-8")).openConnection();
					conn.setRequestMethod("PATCH");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					final int code = conn.getResponseCode();
					conn.disconnect();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) {
								if (code >= 200 && code < 300) callback.onSuccess();
								else callback.onError("Gagal mengedit pesan");
							}
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() { if (callback != null) callback.onError("Gagal mengedit pesan"); }
					});
				}
			}
		});
	}

	public static void deletePrivateMessageInSupabase(final String msgId, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || msgId == null || msgId.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("ID pesan tidak valid");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/private_messages?id=eq." + URLEncoder.encode(msgId.trim(), "UTF-8")).openConnection();
					conn.setRequestMethod("DELETE");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Prefer", "return=representation");
					final int code = conn.getResponseCode();
					String resp = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final boolean deletedOk = (code >= 200 && code < 300) && !resp.trim().equals("[]");
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) {
								if (deletedOk) callback.onSuccess();
								else callback.onError("Gagal menghapus pesan (cek izin RLS Supabase)");
							}
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() { if (callback != null) callback.onError("Gagal menghapus pesan"); }
					});
				}
			}
		});
	}

	public static void deletePrivateConversationInSupabase(final String myEmail, final String peerEmail, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || myEmail == null || peerEmail == null || myEmail.trim().isEmpty() || peerEmail.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() { if (callback != null) callback.onError("Data obrolan tidak valid"); }
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String me = URLEncoder.encode(myEmail.trim().toLowerCase(Locale.US), "UTF-8");
					String pe = URLEncoder.encode(peerEmail.trim().toLowerCase(Locale.US), "UTF-8");
					String urlStr = base + "/rest/v1/private_messages?or=(and(sender_email.eq." + me + ",receiver_email.eq." + pe + "),and(sender_email.eq." + pe + ",receiver_email.eq." + me + "))";
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("DELETE");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Prefer", "return=representation");
					final int code = conn.getResponseCode();
					String resp = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final boolean deletedOk = (code >= 200 && code < 300) && !resp.trim().equals("[]");
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) {
								if (deletedOk) callback.onSuccess();
								else callback.onError("Gagal menghapus obrolan (cek izin RLS Supabase)");
							}
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() { if (callback != null) callback.onError("Gagal menghapus obrolan"); }
					});
				}
			}
		});
	}

	public static void markPrivateConversationReadInSupabase(final String myEmail, final String peerEmail) {
		if (!isSupabaseConfigured() || myEmail == null || peerEmail == null || myEmail.trim().isEmpty() || peerEmail.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String me = URLEncoder.encode(myEmail.trim().toLowerCase(Locale.US), "UTF-8");
					String pe = URLEncoder.encode(peerEmail.trim().toLowerCase(Locale.US), "UTF-8");
					String urlStr = base + "/rest/v1/private_messages?sender_email=eq." + pe + "&receiver_email=eq." + me + "&is_read=eq.false";
					JSONObject body = new JSONObject();
					body.put("is_read", true);
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("PATCH");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "return=minimal");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					conn.getResponseCode();
					conn.disconnect();
				} catch (Exception ignored) {}
			}
		});
	}

	public static void fetchPrivateChatSettings(final String myEmail, final SupabaseListCallback callback) {
		if (!isSupabaseConfigured() || myEmail == null || myEmail.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String em = URLEncoder.encode(myEmail.trim().toLowerCase(Locale.US), "UTF-8");
					String urlStr = base + "/rest/v1/private_chat_settings?user_email=eq." + em;
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("peer_email", o.optString("peer_email", ""));
							m.put("is_pinned", String.valueOf(o.optBoolean("is_pinned", false)));
							m.put("is_archived", String.valueOf(o.optBoolean("is_archived", false)));
							list.add(m);
						}
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() { if (callback != null) callback.onSuccess(list); }
						});
					} else {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() { if (callback != null) callback.onError("Gagal memuat pengaturan chat"); }
						});
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() { if (callback != null) callback.onError("Gagal memuat pengaturan chat"); }
					});
				}
			}
		});
	}

	public static void upsertPrivateChatSetting(
		final String myEmail,
		final String peerEmail,
		final boolean isPinned,
		final boolean isArchived,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured() || myEmail == null || peerEmail == null || myEmail.trim().isEmpty() || peerEmail.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					JSONObject body = new JSONObject();
					body.put("user_email", myEmail.trim().toLowerCase(Locale.US));
					body.put("peer_email", peerEmail.trim().toLowerCase(Locale.US));
					body.put("is_pinned", isPinned);
					body.put("is_archived", isArchived);
					String urlStr = base + "/rest/v1/private_chat_settings?on_conflict=user_email,peer_email";
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					final int code = conn.getResponseCode();
					conn.disconnect();
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) {
								if (code >= 200 && code < 300) callback.onSuccess();
								else callback.onError("Gagal menyimpan pengaturan chat");
							}
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() { if (callback != null) callback.onError("Gagal menyimpan pengaturan chat"); }
					});
				}
			}
		});
	}

	public static void deletePostCommentInSupabase(final String commentId, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || commentId == null || commentId.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/post_comments?id=eq." + URLEncoder.encode(commentId.trim(), "UTF-8")).openConnection();
					conn.setRequestMethod("DELETE");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Prefer", "return=representation");
					final int code = conn.getResponseCode();
					String resp = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final boolean deletedOk = (code >= 200 && code < 300) && !resp.trim().equals("[]");
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) {
								if (deletedOk) callback.onSuccess();
								else callback.onError("Gagal menghapus komentar");
							}
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() { if (callback != null) callback.onError("Gagal menghapus komentar"); }
					});
				}
			}
		});
	}

	public static void updatePostCommentsCountInSupabase(final String postId, final int newCommentsCount) {
		patchPostCountInSupabase(postId, "comments_count", newCommentsCount);
	}

	public static void updatePostSharesInSupabase(final String postId, final int newSharesCount) {
		patchPostCountInSupabase(postId, "shares_count", newSharesCount);
	}

	private static void patchPostCountInSupabase(final String postId, final String fieldName, final int newCount) {
		if (!isSupabaseConfigured() || postId == null || postId.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					JSONObject body = new JSONObject();
					body.put(fieldName, Math.max(0, newCount));
					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/posts?id=eq." + URLEncoder.encode(postId.trim(), "UTF-8")).openConnection();
					conn.setRequestMethod("PATCH");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					conn.getResponseCode();
					conn.disconnect();
				} catch (Exception ignored) {}
			}
		});
	}

	public static void recordStoryViewInSupabase(final String storyId, final String viewerEmail) {
		if (!isSupabaseConfigured() || storyId == null || storyId.trim().isEmpty() || viewerEmail == null || viewerEmail.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String em = viewerEmail.trim().toLowerCase(Locale.US);
					String checkUrl = base + "/rest/v1/story_views?select=id&story_id=eq." + URLEncoder.encode(storyId.trim(), "UTF-8")
						+ "&viewer_email=eq." + URLEncoder.encode(em, "UTF-8") + "&limit=1";
					HttpURLConnection cConn = (HttpURLConnection) new URL(checkUrl).openConnection();
					cConn.setRequestMethod("GET");
					cConn.setConnectTimeout(10000);
					cConn.setReadTimeout(10000);
					cConn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					cConn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int cCode = cConn.getResponseCode();
					String raw = (cCode >= 200 && cCode < 300) ? readStream(cConn.getInputStream()) : "[]";
					cConn.disconnect();
					if (new JSONArray(raw).length() > 0) return;

					SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
					iso.setTimeZone(TimeZone.getTimeZone("UTC"));
					JSONObject body = new JSONObject();
					body.put("story_id", storyId.trim());
					body.put("viewer_email", em);
					body.put("viewed_at", iso.format(new Date()));

					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/story_views").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					conn.getResponseCode();
					conn.disconnect();
				} catch (Exception ignored) {}
			}
		});
	}

	public static void fetchStoryViewersFromSupabase(final String storyId, final SupabaseListCallback callback) {
		if (!isSupabaseConfigured() || storyId == null || storyId.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String urlStr = base + "/rest/v1/story_views?story_id=eq." + URLEncoder.encode(storyId.trim(), "UTF-8") + "&order=viewed_at.desc&limit=100";
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(12000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "[]";
					conn.disconnect();
					final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("id", o.optString("id", ""));
							m.put("viewer_email", o.optString("viewer_email", ""));
							m.put("viewed_at", o.optString("viewed_at", ""));
							list.add(m);
						}
					}
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(list);
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
						}
					});
				}
			}
		});
	}

	public static void fetchPostCommentsFromSupabase(final String postId, final SupabaseListCallback callback) {
		if (!isSupabaseConfigured() || postId == null || postId.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String pid = URLEncoder.encode(postId.trim(), "UTF-8");
					String urlStr = base + "/rest/v1/post_comments?post_id=eq." + pid + "&order=created_at.asc&limit=100";
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(12000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("id", o.optString("id", ""));
							m.put("post_id", o.optString("post_id", ""));
							m.put("author_email", o.optString("author_email", ""));
							m.put("message", o.optString("message", ""));
							m.put("created_at", o.optString("created_at", ""));
							list.add(m);
						}
					}
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(list);
						}
					});
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>());
						}
					});
				}
			}
		});
	}

	public static void createPostCommentInSupabase(
		final String postId,
		final String authorEmail,
		final String message,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Konfigurasi Supabase belum diisi");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
					iso.setTimeZone(TimeZone.getTimeZone("UTC"));
					JSONObject body = new JSONObject();
					body.put("post_id", postId != null ? postId : "");
					body.put("author_email", authorEmail != null ? authorEmail.trim().toLowerCase(Locale.US) : "");
					body.put("message", message != null ? message : "");
					body.put("created_at", iso.format(new Date()));

					HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/post_comments").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(12000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "return=minimal");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess();
							}
						});
					} else {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onError("Gagal mengirim komentar");
							}
						});
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError("Gagal mengirim komentar");
						}
					});
				}
			}
		});
	}

	private static byte[] compressImageBytes(Context ctx, Uri uri) throws Exception {
		byte[] raw = readUriBytes(ctx, uri);
		if (raw == null || raw.length == 0) return raw;
		BitmapFactory.Options opts = new BitmapFactory.Options();
		opts.inJustDecodeBounds = true;
		BitmapFactory.decodeByteArray(raw, 0, raw.length, opts);
		int maxDim = 960;
		int sample = 1;
		while ((opts.outWidth / sample) > maxDim * 2 || (opts.outHeight / sample) > maxDim * 2) {
			sample *= 2;
		}
		BitmapFactory.Options decOpts = new BitmapFactory.Options();
		decOpts.inSampleSize = sample;
		Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length, decOpts);
		if (bmp == null) return raw;
		int w = bmp.getWidth();
		int h = bmp.getHeight();
		if (w > maxDim || h > maxDim) {
			float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
			Bitmap scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(w * ratio)), Math.max(1, Math.round(h * ratio)), true);
			if (scaled != bmp) bmp.recycle();
			bmp = scaled;
		}
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
			bmp.compress(Bitmap.CompressFormat.WEBP_LOSSY, 80, baos);
		} else {
			bmp.compress(Bitmap.CompressFormat.WEBP, 80, baos);
		}
		bmp.recycle();
		return baos.toByteArray();
	}

	private static byte[] compressVideoBytes(Context ctx, Uri uri) throws Exception {
		long durMs = VideoCompressor.getDurationMs(ctx, uri);
		if (durMs > 180_999L) {
			throw new IllegalStateException("Maksimal durasi video 3 menit");
		}
		long maxBytes = VideoCompressor.getMaxBytesForDuration(durMs);
		byte[] out = VideoCompressor.compressVideoToTarget(ctx, uri, maxBytes);
		if (out != null && out.length > 10L * 1024L * 1024L) {
			throw new IllegalStateException("Ukuran video melebihi batas maksimal 10 MB");
		}
		return out;
	}

	private static byte[] readUriBytes(Context ctx, Uri uri) throws Exception {
		InputStream is = ctx.getContentResolver().openInputStream(uri);
		if (is == null) return null;
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		int n;
		while ((n = is.read(buf)) != -1) {
			baos.write(buf, 0, n);
		}
		is.close();
		return baos.toByteArray();
	}

	private static String readStream(InputStream is) throws Exception {
		if (is == null) return "";
		BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
		StringBuilder sb = new StringBuilder();
		String line;
		while ((line = br.readLine()) != null) sb.append(line);
		br.close();
		return sb.toString();
	}

	private static String sha256Hex(byte[] data) throws Exception {
		MessageDigest md = MessageDigest.getInstance("SHA-256");
		return bytesToHex(md.digest(data));
	}

	private static byte[] hmacSha256(byte[] key, String data) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(key, "HmacSHA256"));
		return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
	}

	private static byte[] getSignatureKey(String key, String dateStamp, String region, String service) throws Exception {
		byte[] kDate = hmacSha256(("AWS4" + key).getBytes(StandardCharsets.UTF_8), dateStamp);
		byte[] kRegion = hmacSha256(kDate, region);
		byte[] kService = hmacSha256(kRegion, service);
		return hmacSha256(kService, "aws4_request");
	}

	private static String bytesToHex(byte[] bytes) {
		StringBuilder sb = new StringBuilder(bytes.length * 2);
		for (byte b : bytes) {
			sb.append(String.format(Locale.US, "%02x", b & 0xff));
		}
		return sb.toString();
	}

	public static void fetchCommentLikesFromSupabase(final String videoKey, final SupabaseCommentLikesCallback callback) {
		if (!isSupabaseConfigured() || videoKey == null || videoKey.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onSuccess(new HashMap<String, Set<String>>());
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String urlStr = base + "/rest/v1/comment_likes?select=comment_id,user_key&video_key=eq."
						+ URLEncoder.encode(videoKey.trim(), "UTF-8") + "&limit=1000";

					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(12000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);

					int code = conn.getResponseCode();
					InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
					String raw = readStream(is);
					conn.disconnect();

					if (code >= 200 && code < 300) {
						JSONArray arr = new JSONArray(raw);
						final Map<String, Set<String>> result = new HashMap<>();
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							String cid = o.optString("comment_id", "").trim();
							String ukey = o.optString("user_key", "").trim();
							if (cid.isEmpty() || ukey.isEmpty()) continue;
							Set<String> set = result.get(cid);
							if (set == null) {
								set = new HashSet<>();
								result.put(cid, set);
							}
							set.add(ukey);
						}
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess(result);
							}
						});
					} else {
						postErr("Supabase HTTP " + code);
					}
				} catch (Exception e) {
					postErr(e.getMessage());
				}
			}

			private void postErr(final String msg) {
				MAIN_HANDLER.post(new Runnable() {
					@Override public void run() {
						if (callback != null) callback.onError(msg != null ? msg : "Gagal memuat like komentar");
					}
				});
			}
		});
	}

	public static void setCommentLikeInSupabase(
		final String videoKey,
		final String commentId,
		final String userKey,
		final boolean liked,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured() || videoKey == null || videoKey.trim().isEmpty()
			|| commentId == null || commentId.trim().isEmpty()
			|| userKey == null || userKey.trim().isEmpty()) {
			MAIN_HANDLER.post(new Runnable() {
				@Override public void run() {
					if (callback != null) callback.onError("Parameter like komentar tidak lengkap");
				}
			});
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					HttpURLConnection conn;
					if (liked) {
						conn = (HttpURLConnection) new URL(base + "/rest/v1/comment_likes").openConnection();
						conn.setRequestMethod("POST");
						conn.setDoOutput(true);
						conn.setRequestProperty("Content-Type", "application/json");
						conn.setRequestProperty("Prefer", "resolution=ignore-duplicates,return=minimal");
					} else {
						String urlStr = base + "/rest/v1/comment_likes?video_key=eq." + URLEncoder.encode(videoKey.trim(), "UTF-8")
							+ "&comment_id=eq." + URLEncoder.encode(commentId.trim(), "UTF-8")
							+ "&user_key=eq." + URLEncoder.encode(userKey.trim(), "UTF-8");
						conn = (HttpURLConnection) new URL(urlStr).openConnection();
						conn.setRequestMethod("DELETE");
					}
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(12000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);

					if (liked) {
						JSONObject body = new JSONObject();
						body.put("video_key", videoKey.trim());
						body.put("comment_id", commentId.trim());
						body.put("user_key", userKey.trim());
						byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
						OutputStream os = conn.getOutputStream();
						os.write(payload);
						os.flush();
						os.close();
					}

					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() {
							@Override public void run() {
								if (callback != null) callback.onSuccess();
							}
						});
					} else {
						postErr("Supabase HTTP " + code);
					}
				} catch (Exception e) {
					postErr(e.getMessage());
				}
			}

			private void postErr(final String msg) {
				MAIN_HANDLER.post(new Runnable() {
					@Override public void run() {
						if (callback != null) callback.onError(msg != null ? msg : "Gagal menyimpan like komentar");
					}
				});
			}
		});
	}

	// =========================================================================
	// ANNOUNCEMENTS (pesan admin, view unik per akun, dan polling)
	// =========================================================================

	private static String supabaseBaseUrl() {
		return SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
	}

	public static void fetchAnnouncementsFromSupabase(final SupabaseListCallback callback) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>()); } });
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					HttpURLConnection conn = (HttpURLConnection) new URL(supabaseBaseUrl() + "/rest/v1/announcements?select=*&order=created_at.asc&limit=100").openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
					if (code >= 200 && code < 300 && !raw.isEmpty()) {
						JSONArray arr = new JSONArray(raw);
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("id", o.optString("id", ""));
							m.put("sender_email", o.optString("author_email", ""));
							m.put("author_email", o.optString("author_email", ""));
							m.put("message", o.optString("message", ""));
							m.put("story_ref", o.optString("sticker_url", ""));
							m.put("msg_type", o.optString("msg_type", "text"));
							m.put("poll_description", o.optString("poll_description", ""));
							m.put("poll_options", o.optString("poll_options", "[]"));
							m.put("created_at", o.optString("created_at", ""));
							list.add(m);
						}
					}
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(list); } });
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal memuat announcement"); } });
				}
			}
		});
	}

	public static void createAnnouncementInSupabase(
		final String authorEmail,
		final String message,
		final String stickerUrl,
		final String msgType,
		final String pollDescription,
		final String pollOptionsJson,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Konfigurasi Supabase belum diisi"); } });
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
					iso.setTimeZone(TimeZone.getTimeZone("UTC"));
					JSONObject body = new JSONObject();
					body.put("author_email", authorEmail != null ? authorEmail.trim().toLowerCase(Locale.US) : "");
					body.put("message", message != null ? message : "");
					body.put("sticker_url", stickerUrl != null ? stickerUrl : "");
					body.put("msg_type", msgType != null && !msgType.isEmpty() ? msgType : "text");
					body.put("poll_description", pollDescription != null ? pollDescription : "");
					body.put("poll_options", pollOptionsJson != null && !pollOptionsJson.isEmpty() ? pollOptionsJson : "[]");
					body.put("created_at", iso.format(new Date()));

					HttpURLConnection conn = (HttpURLConnection) new URL(supabaseBaseUrl() + "/rest/v1/announcements").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "return=minimal");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(); } });
					} else {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal mengirim announcement"); } });
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal mengirim announcement"); } });
				}
			}
		});
	}

	public static void editAnnouncementInSupabase(final String id, final String newMessage, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || id == null || id.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String urlStr = supabaseBaseUrl() + "/rest/v1/announcements?id=eq." + URLEncoder.encode(id.trim(), "UTF-8");
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("POST");
					conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "return=minimal");
					JSONObject body = new JSONObject();
					body.put("message", newMessage != null ? newMessage : "");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(); } });
					} else {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal mengubah announcement"); } });
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal mengubah announcement"); } });
				}
			}
		});
	}

	public static void deleteAnnouncementInSupabase(final String id, final SupabasePostCallback callback) {
		if (!isSupabaseConfigured() || id == null || id.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					String urlStr = supabaseBaseUrl() + "/rest/v1/announcements?id=eq." + URLEncoder.encode(id.trim(), "UTF-8");
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
					conn.setRequestMethod("DELETE");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(); } });
					} else {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal menghapus announcement"); } });
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal menghapus announcement"); } });
				}
			}
		});
	}

	public static void fetchAnnouncementViewsFromSupabase(final SupabaseListCallback callback) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>()); } });
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					HttpURLConnection conn = (HttpURLConnection) new URL(supabaseBaseUrl() + "/rest/v1/announcement_views?select=announcement_id,viewer_email").openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
					if (code >= 200 && code < 300 && !raw.isEmpty()) {
						JSONArray arr = new JSONArray(raw);
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("announcement_id", o.optString("announcement_id", ""));
							m.put("viewer_email", o.optString("viewer_email", ""));
							list.add(m);
						}
					}
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(list); } });
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>()); } });
				}
			}
		});
	}

	public static void recordAnnouncementViewInSupabase(final String announcementId, final String viewerEmail) {
		if (!isSupabaseConfigured() || announcementId == null || announcementId.trim().isEmpty()
			|| viewerEmail == null || viewerEmail.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					HttpURLConnection conn = (HttpURLConnection) new URL(supabaseBaseUrl() + "/rest/v1/announcement_views?on_conflict=announcement_id,viewer_email").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(8000);
					conn.setReadTimeout(8000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "resolution=ignore-duplicates,return=minimal");
					JSONObject body = new JSONObject();
					body.put("announcement_id", announcementId.trim());
					body.put("viewer_email", viewerEmail.trim().toLowerCase(Locale.US));
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					conn.getResponseCode();
					conn.disconnect();
				} catch (Exception ignored) {}
			}
		});
	}

	public static void fetchAnnouncementPollVotesFromSupabase(final SupabaseListCallback callback) {
		if (!isSupabaseConfigured()) {
			MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>()); } });
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					HttpURLConnection conn = (HttpURLConnection) new URL(supabaseBaseUrl() + "/rest/v1/announcement_poll_votes?select=announcement_id,voter_email,option_index").openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
					if (code >= 200 && code < 300 && !raw.isEmpty()) {
						JSONArray arr = new JSONArray(raw);
						for (int i = 0; i < arr.length(); i++) {
							JSONObject o = arr.optJSONObject(i);
							if (o == null) continue;
							HashMap<String, Object> m = new HashMap<>();
							m.put("announcement_id", o.optString("announcement_id", ""));
							m.put("voter_email", o.optString("voter_email", ""));
							m.put("option_index", String.valueOf(o.optInt("option_index", -1)));
							list.add(m);
						}
					}
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(list); } });
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(new ArrayList<HashMap<String, Object>>()); } });
				}
			}
		});
	}

	public static void upsertAnnouncementPollVoteInSupabase(
		final String announcementId,
		final String voterEmail,
		final int optionIndex,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured() || announcementId == null || announcementId.trim().isEmpty()
			|| voterEmail == null || voterEmail.trim().isEmpty()) return;
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					HttpURLConnection conn = (HttpURLConnection) new URL(supabaseBaseUrl() + "/rest/v1/announcement_poll_votes?on_conflict=announcement_id,voter_email").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal");
					JSONObject body = new JSONObject();
					body.put("announcement_id", announcementId.trim());
					body.put("voter_email", voterEmail.trim().toLowerCase(Locale.US));
					body.put("option_index", optionIndex);
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					int code = conn.getResponseCode();
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(); } });
					} else {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal menyimpan pilihan"); } });
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal menyimpan pilihan"); } });
				}
			}
		});
	}

	public interface EpisodeTimingCallback {
		void onLoaded(int introStartSec, int introEndSec, int outroStartSec, int outroEndSec);
	}

	public static void fetchEpisodeTimingFromSupabase(final String episodeKey, final EpisodeTimingCallback callback) {
		if (!isSupabaseConfigured() || episodeKey == null || episodeKey.trim().isEmpty()) {
			if (callback != null) MAIN_HANDLER.post(new Runnable() { @Override public void run() { callback.onLoaded(-1, -1, -1, -1); } });
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				int is = -1, ie = -1, os = -1, oe = -1;
				try {
					String url = supabaseBaseUrl() + "/rest/v1/episode_timings?episode_key=eq."
						+ URLEncoder.encode(episodeKey.trim(), "UTF-8")
						+ "&select=intro_start,intro_end,outro_start,outro_end&limit=1";
					HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(6000);
					conn.setReadTimeout(6000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					int code = conn.getResponseCode();
					String raw = (code >= 200 && code < 300) ? readStream(conn.getInputStream()) : "";
					conn.disconnect();
					if (code >= 200 && code < 300 && !raw.isEmpty()) {
						JSONArray arr = new JSONArray(raw);
						if (arr.length() > 0) {
							JSONObject o = arr.optJSONObject(0);
							if (o != null) {
								if (!o.isNull("intro_start")) is = o.optInt("intro_start", -1);
								if (!o.isNull("intro_end")) ie = o.optInt("intro_end", -1);
								if (!o.isNull("outro_start")) os = o.optInt("outro_start", -1);
								if (!o.isNull("outro_end")) oe = o.optInt("outro_end", -1);
							}
						}
					}
				} catch (Exception ignored) {}
				final int fis = is, fie = ie, fos = os, foe = oe;
				MAIN_HANDLER.post(new Runnable() {
					@Override public void run() {
						if (callback != null) callback.onLoaded(fis, fie, fos, foe);
					}
				});
			}
		});
	}

	public static void upsertEpisodeTimingInSupabase(
		final String episodeKey,
		final String slug,
		final String episodeLabel,
		final int introStartSec,
		final int introEndSec,
		final int outroStartSec,
		final int outroEndSec,
		final String note,
		final String submittedBy,
		final SupabasePostCallback callback
	) {
		if (!isSupabaseConfigured() || episodeKey == null || episodeKey.trim().isEmpty()) {
			if (callback != null) MAIN_HANDLER.post(new Runnable() { @Override public void run() { callback.onError("Konfigurasi Supabase belum siap"); } });
			return;
		}
		IO_EXEC.execute(new Runnable() {
			@Override public void run() {
				try {
					HttpURLConnection conn = (HttpURLConnection) new URL(supabaseBaseUrl() + "/rest/v1/episode_timings?on_conflict=episode_key").openConnection();
					conn.setRequestMethod("POST");
					conn.setDoOutput(true);
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					conn.setRequestProperty("apikey", SUPABASE_ANON_KEY);
					conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_ANON_KEY);
					conn.setRequestProperty("Content-Type", "application/json");
					conn.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal");
					JSONObject body = new JSONObject();
					body.put("episode_key", episodeKey.trim());
					body.put("slug", slug != null ? slug.trim() : "");
					body.put("episode_label", episodeLabel != null ? episodeLabel.trim() : "");
					body.put("intro_start", introStartSec >= 0 ? introStartSec : JSONObject.NULL);
					body.put("intro_end", introEndSec >= 0 ? introEndSec : JSONObject.NULL);
					body.put("outro_start", outroStartSec >= 0 ? outroStartSec : JSONObject.NULL);
					body.put("outro_end", outroEndSec >= 0 ? outroEndSec : JSONObject.NULL);
					body.put("note", note != null ? note.trim() : "");
					body.put("submitted_by", submittedBy != null ? submittedBy.trim().toLowerCase(Locale.US) : "");
					OutputStream os = conn.getOutputStream();
					os.write(body.toString().getBytes(StandardCharsets.UTF_8));
					os.flush();
					os.close();
					int code = conn.getResponseCode();
					String errBody = (code >= 200 && code < 300) ? "" : readStream(conn.getErrorStream());
					conn.disconnect();
					if (code >= 200 && code < 300) {
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onSuccess(); } });
					} else {
						final String errMsg = !errBody.isEmpty() ? ("Gagal menyimpan (" + code + ")") : ("HTTP " + code);
						MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError(errMsg); } });
					}
				} catch (Exception e) {
					MAIN_HANDLER.post(new Runnable() { @Override public void run() { if (callback != null) callback.onError("Gagal menyimpan timing"); } });
				}
			}
		});
	}
}
