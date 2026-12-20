package com.dongflix.admin;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ShopeePayParser {

	private static final Pattern RP_PATTERN = Pattern.compile(
		"(?i)rp\\.?\\s*([0-9][0-9.,]*)",
		Pattern.CASE_INSENSITIVE
	);

	private ShopeePayParser() {}

	public static boolean isShopeePayNotification(String pkg, String title, String text) {
		String p = pkg != null ? pkg.toLowerCase(Locale.US) : "";
		String t = title != null ? title.toLowerCase(Locale.US) : "";
		String b = text != null ? text.toLowerCase(Locale.US) : "";
		String all = t + " " + b;

		boolean isShopeePkg = p.contains("shopee") || p.contains("shopeepay");
		boolean isShopeeText = all.contains("shopeepay") || all.contains("shopee pay");
		boolean looksIncoming = all.contains("diterima")
			|| all.contains("menerima")
			|| all.contains("masuk")
			|| all.contains("pembayaran")
			|| all.contains("transfer")
			|| all.contains("qris")
			|| all.contains("berhasil");

		return (isShopeePkg || isShopeeText) && (looksIncoming || all.contains("rp"));
	}

	public static long extractNominal(String title, String text) {
		String combined = (title != null ? title : "") + " " + (text != null ? text : "");
		Matcher m = RP_PATTERN.matcher(combined);
		if (!m.find()) return 0L;
		String raw = m.group(1);
		if (raw == null) return 0L;
		raw = raw.trim();
		// Hilangkan desimal ",00" atau ".00" di akhir
		if (raw.matches(".*,[0-9]{2}$")) {
			raw = raw.substring(0, raw.length() - 3);
		} else if (raw.matches(".*\\.[0-9]{2}$") && raw.indexOf('.') == raw.lastIndexOf('.') && raw.length() > 4) {
			raw = raw.substring(0, raw.length() - 3);
		}
		String digits = raw.replaceAll("[^0-9]", "");
		if (digits.isEmpty()) return 0L;
		try {
			return Long.parseLong(digits);
		} catch (Exception e) {
			return 0L;
		}
	}
}
