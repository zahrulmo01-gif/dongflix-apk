package com.dongflix;

import android.content.Context;
import android.graphics.Typeface;
import androidx.core.content.res.ResourcesCompat;

/**
 * Cached loader for Plus Jakarta Sans font weights from res/font/.
 */
public final class FontHelper {

	private static Typeface regular;
	private static Typeface medium;
	private static Typeface semibold;
	private static Typeface bold;
	private static Typeface extrabold;

	private FontHelper() {
	}

	public static Typeface getRegular(Context ctx) {
		if (regular == null && ctx != null) {
			try { regular = ResourcesCompat.getFont(ctx, R.font.plus_jakarta_sans_regular); } catch (Exception ignored) {}
		}
		return regular != null ? regular : Typeface.DEFAULT;
	}

	public static Typeface getMedium(Context ctx) {
		if (medium == null && ctx != null) {
			try { medium = ResourcesCompat.getFont(ctx, R.font.plus_jakarta_sans_medium); } catch (Exception ignored) {}
		}
		return medium != null ? medium : getRegular(ctx);
	}

	public static Typeface getSemiBold(Context ctx) {
		if (semibold == null && ctx != null) {
			try { semibold = ResourcesCompat.getFont(ctx, R.font.plus_jakarta_sans_semibold); } catch (Exception ignored) {}
		}
		return semibold != null ? semibold : getRegular(ctx);
	}

	public static Typeface getBold(Context ctx) {
		if (bold == null && ctx != null) {
			try { bold = ResourcesCompat.getFont(ctx, R.font.plus_jakarta_sans_bold); } catch (Exception ignored) {}
		}
		return bold != null ? bold : Typeface.DEFAULT_BOLD;
	}

	public static Typeface getExtraBold(Context ctx) {
		if (extrabold == null && ctx != null) {
			try { extrabold = ResourcesCompat.getFont(ctx, R.font.plus_jakarta_sans_extrabold); } catch (Exception ignored) {}
		}
		return extrabold != null ? extrabold : getBold(ctx);
	}

	public static final String[] NAME_FONT_KEYS = new String[]{
		"",
		"jersey_15",
		"metal_mania",
		"pacifico",
		"playwrite_fr_trad_guides",
		"righteous"
	};

	public static final String[] NAME_FONT_LABELS = new String[]{
		"Default (Plus Jakarta Sans)",
		"Jersey 15",
		"Metal Mania",
		"Pacifico",
		"Playwrite FR Trad Guides",
		"Righteous"
	};

	private static final java.util.HashMap<String, Typeface> nameFontCache = new java.util.HashMap<>();

	public static Typeface getNameFont(Context ctx, String key) {
		if (ctx == null || key == null) return null;
		String clean = key.trim().toLowerCase(java.util.Locale.US);
		if (clean.isEmpty()) return null;
		if (nameFontCache.containsKey(clean)) return nameFontCache.get(clean);
		int resId = 0;
		switch (clean) {
			case "jersey_15": resId = R.font.jersey_15; break;
			case "metal_mania": resId = R.font.metal_mania; break;
			case "pacifico": resId = R.font.pacifico; break;
			case "playwrite_fr_trad_guides": resId = R.font.playwrite_fr_trad_guides; break;
			case "righteous": resId = R.font.righteous; break;
			default: return null;
		}
		try {
			Typeface tf = ResourcesCompat.getFont(ctx, resId);
			if (tf != null) nameFontCache.put(clean, tf);
			return tf;
		} catch (Exception ignored) {
			return null;
		}
	}

	public static String getNameFontLabel(String key) {
		String clean = key != null ? key.trim().toLowerCase(java.util.Locale.US) : "";
		for (int i = 0; i < NAME_FONT_KEYS.length; i++) {
			if (NAME_FONT_KEYS[i].equals(clean)) return NAME_FONT_LABELS[i];
		}
		return NAME_FONT_LABELS[0];
	}
}
