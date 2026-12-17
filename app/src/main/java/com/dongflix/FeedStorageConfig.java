package com.dongflix;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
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
					byte[] bytes = readUriBytes(context, fileUri);
					if (bytes == null || bytes.length == 0) {
						postErr("Gagal membaca file media");
						return;
					}
					String cleanExt = (ext == null || ext.trim().isEmpty()) ? "bin" : ext.trim().toLowerCase(Locale.US);
					String objectKey = folder + "/" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + cleanExt;
					String host = R2_ACCOUNT_ID + ".r2.cloudflarestorage.com";
					String endpoint = "https://" + host + "/" + R2_BUCKET_NAME + "/" + objectKey;
					String contentType = (mimeType == null || mimeType.trim().isEmpty()) ? "application/octet-stream" : mimeType;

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
						deleteMediaFromR2Sync(mediaUrl.trim());
					}
					String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL.substring(0, SUPABASE_URL.length() - 1) : SUPABASE_URL;
					String urlStr = base + "/rest/v1/stories?id=eq." + storyId.trim();
					HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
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
								if (callback != null) callback.onError("Gagal menghapus story (HTTP " + code + ")");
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
						deleteMediaFromR2Sync(mediaUrl.trim());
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
}
