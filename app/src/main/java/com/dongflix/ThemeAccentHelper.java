package com.dongflix;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/**
 * Resolves user-selected primary accent color and chat banner preference.
 */
public final class ThemeAccentHelper {

    public static final String PREFS_NAME = "dongflix_prefs";
    public static final String KEY_THEME = "app_theme";
    public static final String KEY_DEFAULT_QUALITY = "default_quality";
    public static final String KEY_HIDE_CHAT_BANNER = "hide_chat_banner";
    public static final String KEY_LITE_MODE = "lite_mode";

    private ThemeAccentHelper() {
    }

    public static String getThemeName(Context ctx) {
        if (ctx == null) return "Biru";
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String val = sp.getString(KEY_THEME, "Biru");
        if (val == null || val.trim().isEmpty() || "Gelap".equalsIgnoreCase(val.trim())) {
            return "Biru";
        }
        return val.trim();
    }

    public static int getPrimaryColor(Context ctx) {
        String name = getThemeName(ctx);
        if ("Ungu".equalsIgnoreCase(name)) return Color.parseColor("#8B5CF6");
        if ("Hijau".equalsIgnoreCase(name)) return Color.parseColor("#10B981");
        if ("Merah".equalsIgnoreCase(name)) return Color.parseColor("#EF4444");
        if ("Emas".equalsIgnoreCase(name)) return Color.parseColor("#F59E0B");
        if ("Pink".equalsIgnoreCase(name)) return Color.parseColor("#EC4899");
        return Color.parseColor("#3B82F6");
    }

    public static int getPrimaryColorAlpha(Context ctx, int alpha) {
        int base = getPrimaryColor(ctx);
        return Color.argb(
            Math.max(0, Math.min(255, alpha)),
            Color.red(base),
            Color.green(base),
            Color.blue(base)
        );
    }

    public static boolean isHideChatBannerEnabled(Context ctx) {
        if (ctx == null) return false;
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HIDE_CHAT_BANNER, false);
    }

    public static boolean isLiteModeEnabled(Context ctx) {
        if (ctx == null) return false;
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LITE_MODE, false);
    }
}
