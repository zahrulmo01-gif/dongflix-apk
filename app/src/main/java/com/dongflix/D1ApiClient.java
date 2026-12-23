package com.dongflix;

import android.os.Handler;
import android.os.Looper;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Client ringan untuk Cloudflare D1 Worker API (comments, stickers, stats, views_daily). */
public final class D1ApiClient {
	public static final String BASE_URL = "https://dongflix-db.zahrulmo01.workers.dev";
	private static final ExecutorService EXEC = Executors.newCachedThreadPool();
	private static final Handler MAIN = new Handler(Looper.getMainLooper());

	private D1ApiClient() {}

	public interface JsonCallback {
		void onSuccess(JSONObject json);
		void onError(String message);
	}

	public static String encode(String s) {
		try {
			return URLEncoder.encode(s != null ? s : "", "UTF-8").replace("+", "%20");
		} catch (Exception e) {
			return s != null ? s : "";
		}
	}

	public static void get(final String pathAndQuery, boolean withAuth, final JsonCallback cb) {
		request("GET", pathAndQuery, null, withAuth, cb);
	}

	public static void post(final String pathAndQuery, final JSONObject body, boolean withAuth, final JsonCallback cb) {
		request("POST", pathAndQuery, body != null ? body : new JSONObject(), withAuth, cb);
	}

	public static void put(final String pathAndQuery, final JSONObject body, boolean withAuth, final JsonCallback cb) {
		request("PUT", pathAndQuery, body != null ? body : new JSONObject(), withAuth, cb);
	}

	public static void delete(final String pathAndQuery, boolean withAuth, final JsonCallback cb) {
		request("DELETE", pathAndQuery, null, withAuth, cb);
	}

	private static void request(
		final String method,
		final String pathAndQuery,
		final JSONObject body,
		final boolean withAuth,
		final JsonCallback cb
	) {
		FirebaseUser user = withAuth ? FirebaseAuth.getInstance().getCurrentUser() : null;
		if (user != null) {
			user.getIdToken(false).addOnCompleteListener(new OnCompleteListener<GetTokenResult>() {
				@Override
				public void onComplete(Task<GetTokenResult> task) {
					String token = (task.isSuccessful() && task.getResult() != null)
						? task.getResult().getToken()
						: null;
					execHttp(method, pathAndQuery, body, token, cb);
				}
			});
		} else {
			execHttp(method, pathAndQuery, body, null, cb);
		}
	}

	private static void execHttp(
		final String method,
		final String pathAndQuery,
		final JSONObject body,
		final String bearerToken,
		final JsonCallback cb
	) {
		EXEC.execute(new Runnable() {
			@Override
			public void run() {
				HttpURLConnection conn = null;
				try {
					URL url = new URL(BASE_URL + pathAndQuery);
					conn = (HttpURLConnection) url.openConnection();
					conn.setRequestMethod(method);
					conn.setConnectTimeout(12000);
					conn.setReadTimeout(15000);
					conn.setRequestProperty("Accept", "application/json");
					if (bearerToken != null && !bearerToken.isEmpty()) {
						conn.setRequestProperty("Authorization", "Bearer " + bearerToken);
					}
					if (body != null) {
						conn.setDoOutput(true);
						conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
						byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
						try (OutputStream os = conn.getOutputStream()) {
							os.write(bytes);
						}
					}
					int code = conn.getResponseCode();
					InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
					StringBuilder sb = new StringBuilder();
					if (is != null) {
						try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
							String line;
							while ((line = br.readLine()) != null) sb.append(line);
						}
					}
					String raw = sb.toString();
					if (code >= 200 && code < 300) {
						final JSONObject parsed = raw.isEmpty() ? new JSONObject() : new JSONObject(raw);
						if (cb != null) {
							MAIN.post(new Runnable() {
								@Override public void run() { cb.onSuccess(parsed); }
							});
						}
					} else {
						final String errMsg = "HTTP " + code + (raw.isEmpty() ? "" : ": " + raw);
						if (cb != null) {
							MAIN.post(new Runnable() {
								@Override public void run() { cb.onError(errMsg); }
							});
						}
					}
				} catch (final Throwable t) {
					if (cb != null) {
						MAIN.post(new Runnable() {
							@Override public void run() {
								cb.onError(t.getMessage() != null ? t.getMessage() : "Network error");
							}
						});
					}
				} finally {
					if (conn != null) conn.disconnect();
				}
			}
		});
	}
}
