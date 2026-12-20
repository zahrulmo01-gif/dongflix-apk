package com.dongflix.admin;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public final class AdminLogStore {

	public static final String ACTION_LOG_UPDATED = "com.dongflix.admin.LOG_UPDATED";
	private static final String PREFS = "dongflix_admin_logs";
	private static final String KEY_ITEMS = "log_items";
	private static final int MAX_ITEMS = 50;

	public static class LogEntry {
		public final long ts;
		public final String title;
		public final String detail;
		public final String status; // "approved" | "nomatch" | "error" | "info"

		public LogEntry(long ts, String title, String detail, String status) {
			this.ts = ts;
			this.title = title;
			this.detail = detail;
			this.status = status;
		}

		public String formatTime() {
			return new SimpleDateFormat("dd MMM HH:mm:ss", new Locale("id", "ID")).format(new Date(ts));
		}
	}

	private AdminLogStore() {}

	public static synchronized void add(Context ctx, String title, String detail, String status) {
		if (ctx == null) return;
		List<LogEntry> cur = getAll(ctx);
		cur.add(0, new LogEntry(System.currentTimeMillis(), title, detail, status));
		if (cur.size() > MAX_ITEMS) cur = cur.subList(0, MAX_ITEMS);
		JSONArray arr = new JSONArray();
		for (LogEntry e : cur) {
			try {
				JSONObject o = new JSONObject();
				o.put("ts", e.ts);
				o.put("title", e.title);
				o.put("detail", e.detail);
				o.put("status", e.status);
				arr.put(o);
			} catch (Exception ignored) {}
		}
		ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ITEMS, arr.toString()).apply();
		Intent b = new Intent(ACTION_LOG_UPDATED);
		b.setPackage(ctx.getPackageName());
		ctx.sendBroadcast(b);
	}

	public static synchronized List<LogEntry> getAll(Context ctx) {
		List<LogEntry> out = new ArrayList<>();
		if (ctx == null) return out;
		SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
		String raw = sp.getString(KEY_ITEMS, "");
		if (raw == null || raw.isEmpty()) return out;
		try {
			JSONArray arr = new JSONArray(raw);
			for (int i = 0; i < arr.length(); i++) {
				JSONObject o = arr.optJSONObject(i);
				if (o == null) continue;
				out.add(new LogEntry(
					o.optLong("ts", 0L),
					o.optString("title", ""),
					o.optString("detail", ""),
					o.optString("status", "info")
				));
			}
		} catch (Exception ignored) {}
		return out;
	}

	public static synchronized void clear(Context ctx) {
		if (ctx == null) return;
		ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_ITEMS).apply();
		Intent b = new Intent(ACTION_LOG_UPDATED);
		b.setPackage(ctx.getPackageName());
		ctx.sendBroadcast(b);
	}
}
