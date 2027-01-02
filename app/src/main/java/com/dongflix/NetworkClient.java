package com.dongflix;

import android.content.Context;
import android.content.SharedPreferences;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.Dns;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

public class NetworkClient {
    public static final String PREFS_NAME = "dongflix_prefs";
    public static final String KEY_PROXY_MODE = "proxy_mode";
    public static final String KEY_PROXY_TYPE = "proxy_custom_type";
    public static final String KEY_PROXY_HOST = "proxy_custom_host";
    public static final String KEY_PROXY_PORT = "proxy_custom_port";

    public static final String MODE_DIRECT = "direct";
    public static final String MODE_CLOUDFLARE = "dns_cloudflare";
    public static final String MODE_GOOGLE = "dns_google";
    public static final String MODE_QUAD9 = "dns_quad9";
    public static final String MODE_CUSTOM = "custom";

    private static volatile OkHttpClient client;
    private static volatile OkHttpClient dohClient;
    private static volatile String activeMode = MODE_DIRECT;
    private static volatile String activeCustomType = "HTTP";
    private static volatile String activeCustomHost = "";
    private static volatile int activeCustomPort = 8080;

    private static volatile boolean initialized = false;

    public static synchronized void init(Context ctx) {
        if (ctx == null) return;
        SharedPreferences p = ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        activeMode = p.getString(KEY_PROXY_MODE, MODE_DIRECT);
        activeCustomType = p.getString(KEY_PROXY_TYPE, "HTTP");
        activeCustomHost = p.getString(KEY_PROXY_HOST, "").trim();
        activeCustomPort = p.getInt(KEY_PROXY_PORT, 8080);
        initialized = true;
        client = null;
    }

    public static void ensureInit(Context ctx) {
        if (!initialized && ctx != null) {
            init(ctx);
        }
    }

    public static synchronized void applySettings(Context ctx, String mode, String customType, String customHost, int customPort) {
        activeMode = mode != null ? mode : MODE_DIRECT;
        activeCustomType = (customType != null && customType.equalsIgnoreCase("SOCKS")) ? "SOCKS" : "HTTP";
        activeCustomHost = customHost != null ? customHost.trim() : "";
        activeCustomPort = customPort > 0 && customPort <= 65535 ? customPort : 8080;
        if (ctx != null) {
            ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PROXY_MODE, activeMode)
                .putString(KEY_PROXY_TYPE, activeCustomType)
                .putString(KEY_PROXY_HOST, activeCustomHost)
                .putInt(KEY_PROXY_PORT, activeCustomPort)
                .apply();
        }
        client = null;
    }

    public static String getMode(Context ctx) {
        if (ctx != null) {
            return ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PROXY_MODE, MODE_DIRECT);
        }
        return activeMode;
    }

    public static String getModeLabel(Context ctx) {
        String mode = getMode(ctx);
        if (MODE_CLOUDFLARE.equals(mode)) return "Cloudflare 1.1.1.1";
        if (MODE_GOOGLE.equals(mode)) return "Google 8.8.8.8";
        if (MODE_QUAD9.equals(mode)) return "Quad9 9.9.9.9";
        if (MODE_CUSTOM.equals(mode)) {
            String host = ctx != null
                ? ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_PROXY_HOST, "")
                : activeCustomHost;
            return (host != null && !host.trim().isEmpty()) ? ("Kustom (" + host.trim() + ")") : "Proxy Kustom";
        }
        return "Nonaktif";
    }

    public static OkHttpClient getInstance() {
        OkHttpClient local = client;
        if (local == null) {
            synchronized (NetworkClient.class) {
                local = client;
                if (local == null) {
                    local = buildClient();
                    client = local;
                }
            }
        }
        return local;
    }

    private static OkHttpClient getDohClient() {
        if (dohClient == null) {
            dohClient = new OkHttpClient.Builder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .build();
        }
        return dohClient;
    }

    private static OkHttpClient buildClient() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS);

        if (MODE_CUSTOM.equals(activeMode) && !activeCustomHost.isEmpty() && activeCustomPort > 0) {
            Proxy.Type type = "SOCKS".equalsIgnoreCase(activeCustomType) ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
            builder.proxy(new Proxy(type, new InetSocketAddress(activeCustomHost, activeCustomPort)));
        } else if (MODE_CLOUDFLARE.equals(activeMode)) {
            builder.dns(createDohDns("https://1.1.1.1/dns-query?name="));
        } else if (MODE_GOOGLE.equals(activeMode)) {
            builder.dns(createDohDns("https://8.8.8.8/resolve?name="));
        } else if (MODE_QUAD9.equals(activeMode)) {
            builder.dns(createDohDns("https://9.9.9.9:5053/dns-query?name="));
        }
        return builder.build();
    }

    private static Dns createDohDns(final String baseUrl) {
        return new Dns() {
            @Override
            public List<InetAddress> lookup(String hostname) throws UnknownHostException {
                try {
                    String url = baseUrl + java.net.URLEncoder.encode(hostname, "UTF-8") + "&type=A";
                    Request req = new Request.Builder()
                        .url(url)
                        .header("Accept", "application/dns-json")
                        .build();
                    Response resp = getDohClient().newCall(req).execute();
                    if (resp != null && resp.isSuccessful() && resp.body() != null) {
                        String body = resp.body().string();
                        resp.close();
                        JSONObject json = new JSONObject(body);
                        JSONArray answers = json.optJSONArray("Answer");
                        if (answers != null && answers.length() > 0) {
                            List<InetAddress> result = new ArrayList<>();
                            for (int i = 0; i < answers.length(); i++) {
                                JSONObject a = answers.optJSONObject(i);
                                if (a != null && a.optInt("type", 0) == 1) {
                                    String ip = a.optString("data", "").trim();
                                    if (!ip.isEmpty()) result.add(InetAddress.getByName(ip));
                                }
                            }
                            if (!result.isEmpty()) return result;
                        }
                    } else if (resp != null) {
                        resp.close();
                    }
                } catch (Throwable ignored) {}
                return Dns.SYSTEM.lookup(hostname);
            }
        };
    }
}
