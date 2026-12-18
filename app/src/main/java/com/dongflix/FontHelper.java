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
}
