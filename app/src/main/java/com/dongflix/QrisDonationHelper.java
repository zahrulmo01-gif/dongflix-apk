package com.dongflix;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import androidx.annotation.NonNull;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONObject;

public class QrisDonationHelper {

	public static final int REQ_PICK_DONATION_PROOF = 790;
	public static final String MERCHANT_DISPLAY_NAME = "RZ CELL - TELECOMMUNICATION";
	public static final String MERCHANT_NMID = "ID1026659735785";

	// QRIS payload asli dari gambar QRIS RZ CELL
	public static final String DEFAULT_QRIS_PAYLOAD =
		"00020101021126610016ID.CO.SHOPEE.WWW01189360091800244103550208244103550303UMI"
			+ "51440014ID.CO.QRIS.WWW0215ID10266597357850303UMI5204481453033605802ID"
			+ "5907RZ CELL6010ACEH UTARA61052438162070703A0163042E3B";

	public interface VerificationCallback {
		void onResult(boolean autoVerified, long nominal, String status, String reason);
	}

	public static class ReceiptCheckResult {
		public boolean merchantMatched;
		public boolean nominalMatched;
		public boolean dateMatched;
		public boolean hasFailureKeyword;
		public boolean autoVerified;
		public String summaryReason;
		public String ocrSnippet;
	}

	public static String formatRupiah(long amount) {
		NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
		return "Rp " + nf.format(Math.max(0L, amount));
	}

	/**
	 * Mengubah QRIS statis menjadi QRIS dinamis dengan nominal pada EMVCo Tag 54 + CRC16-CCITT Tag 63.
	 */
	public static String buildDynamicQris(String basePayload, long amount) {
		if (basePayload == null || basePayload.trim().isEmpty()) {
			basePayload = DEFAULT_QRIS_PAYLOAD;
		}
		String clean = basePayload.trim();
		// Hapus Tag 63 (CRC) di akhir jika ada
		int crcIdx = clean.lastIndexOf("6304");
		if (crcIdx > 0 && crcIdx == clean.length() - 8) {
			clean = clean.substring(0, crcIdx);
		}
		// Ubah Point of Initiation Method 010211 (statis) -> 010212 (dinamis)
		if (clean.startsWith("000201010211")) {
			clean = "000201010212" + clean.substring(12);
		}
		// Parse TLV root tags agar Tag 54 masuk bersih sebelum Tag 58
		StringBuilder rebuilt = new StringBuilder();
		int idx = 0;
		boolean inserted54 = false;
		String amountStr = String.valueOf(Math.max(1000L, amount));
		String tag54 = "54" + String.format(Locale.US, "%02d", amountStr.length()) + amountStr;

		while (idx + 4 <= clean.length()) {
			String tag = clean.substring(idx, idx + 2);
			int len;
			try {
				len = Integer.parseInt(clean.substring(idx + 2, idx + 4));
			} catch (Exception e) {
				break;
			}
			int valStart = idx + 4;
			int valEnd = valStart + len;
			if (valEnd > clean.length()) break;
			String val = clean.substring(valStart, valEnd);
			if ("54".equals(tag)) {
				rebuilt.append(tag54);
				inserted54 = true;
			} else if ("58".equals(tag) && !inserted54) {
				rebuilt.append(tag54);
				inserted54 = true;
				rebuilt.append(tag).append(String.format(Locale.US, "%02d", len)).append(val);
			} else if (!"63".equals(tag)) {
				rebuilt.append(tag).append(String.format(Locale.US, "%02d", len)).append(val);
			}
			idx = valEnd;
		}
		if (!inserted54) {
			rebuilt.append(tag54);
		}
		String withoutCrc = rebuilt.toString() + "6304";
		return withoutCrc + computeCrc16Ccitt(withoutCrc);
	}

	private static String computeCrc16Ccitt(String input) {
		int crc = 0xFFFF;
		for (int i = 0; i < input.length(); i++) {
			crc ^= (input.charAt(i) & 0xFF) << 8;
			for (int j = 0; j < 8; j++) {
				if ((crc & 0x8000) != 0) {
					crc = ((crc << 1) ^ 0x1021) & 0xFFFF;
				} else {
					crc = (crc << 1) & 0xFFFF;
				}
			}
		}
		return String.format(Locale.US, "%04X", crc & 0xFFFF);
	}

	public static Bitmap generateQrBitmap(String payload, int sizePx) {
		try {
			Hashtable<EncodeHintType, Object> hints = new Hashtable<>();
			hints.put(EncodeHintType.MARGIN, 1);
			BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
			int w = matrix.getWidth();
			int h = matrix.getHeight();
			Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
			for (int x = 0; x < w; x++) {
				for (int y = 0; y < h; y++) {
					bmp.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
				}
			}
			return bmp;
		} catch (Exception e) {
			return null;
		}
	}

	public static boolean saveQrisCardToGallery(Context ctx, Bitmap qrBmp, long nominal) {
		if (ctx == null || qrBmp == null) return false;
		try {
			int w = 800;
			int h = 1020;
			Bitmap card = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
			Canvas c = new Canvas(card);
			c.drawColor(Color.WHITE);

			Paint pTitle = new Paint(Paint.ANTI_ALIAS_FLAG);
			pTitle.setColor(Color.parseColor("#0F172A"));
			pTitle.setTextAlign(Paint.Align.CENTER);
			pTitle.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
			pTitle.setTextSize(36f);
			c.drawText("QRIS DONASI DONGFLIX", w / 2f, 80f, pTitle);

			pTitle.setTextSize(28f);
			c.drawText(MERCHANT_DISPLAY_NAME, w / 2f, 130f, pTitle);

			Paint pSub = new Paint(Paint.ANTI_ALIAS_FLAG);
			pSub.setColor(Color.parseColor("#475569"));
			pSub.setTextAlign(Paint.Align.CENTER);
			pSub.setTextSize(22f);
			c.drawText("NMID : " + MERCHANT_NMID, w / 2f, 170f, pSub);

			int qrSize = 620;
			int left = (w - qrSize) / 2;
			int top = 210;
			c.drawBitmap(Bitmap.createScaledBitmap(qrBmp, qrSize, qrSize, false), left, top, null);

			Paint pNom = new Paint(Paint.ANTI_ALIAS_FLAG);
			pNom.setColor(Color.parseColor("#0095F6"));
			pNom.setTextAlign(Paint.Align.CENTER);
			pNom.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
			pNom.setTextSize(34f);
			c.drawText("Nominal: " + formatRupiah(nominal), w / 2f, 900f, pNom);

			pSub.setTextSize(20f);
			c.drawText("Scan dengan e-wallet atau m-banking berlogo QRIS", w / 2f, 955f, pSub);

			String fileName = "QRIS_Dongflix_" + nominal + "_" + System.currentTimeMillis() + ".png";
			ContentValues values = new ContentValues();
			values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
			values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Dongflix");
			}
			Uri uri = ctx.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
			if (uri == null) return false;
			OutputStream os = ctx.getContentResolver().openOutputStream(uri);
			if (os == null) return false;
			card.compress(Bitmap.CompressFormat.PNG, 100, os);
			os.flush();
			os.close();
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	/**
	 * Verifikasi cerdas bukti transfer untuk berbagai aplikasi (DANA, OVO, GoPay, ShopeePay, BCA, BRI, Mandiri, BNI, Seabank, Jago, dll).
	 */
	public static ReceiptCheckResult analyzeReceiptText(String rawText, long expectedNominal) {
		ReceiptCheckResult res = new ReceiptCheckResult();
		String text = rawText != null ? rawText : "";
		String upper = text.toUpperCase(Locale.US);
		String compactAlphaNum = upper.replaceAll("[^A-Z0-9]", "");
		res.ocrSnippet = text.replaceAll("\\s+", " ").trim();
		if (res.ocrSnippet.length() > 300) {
			res.ocrSnippet = res.ocrSnippet.substring(0, 300) + "...";
		}

		// 1. Cek kata gagal
		res.hasFailureKeyword = upper.contains("TRANSAKSI GAGAL")
			|| upper.contains("PEMBAYARAN GAGAL")
			|| upper.contains("DIBATALKAN")
			|| upper.contains("KADALUARSA")
			|| upper.contains("EXPIRED")
			|| upper.contains("FAILED");

		// 2. Cek Merchant RZ CELL (toleran terhadap OCR variasi spasi/karakter)
		res.merchantMatched = upper.contains("RZ CELL")
			|| compactAlphaNum.contains("RZCELL")
			|| compactAlphaNum.contains("R2CELL")
			|| compactAlphaNum.contains("RZCEIL")
			|| compactAlphaNum.contains("RZCEL")
			|| compactAlphaNum.contains("TELECOMMUNICATION")
			|| compactAlphaNum.contains("1026659735785");

		// 3. Cek Nominal (mendukung 25.000, 25,000, 25000, Rp25.000, 25.000,00, dll)
		String rawDigits = String.valueOf(expectedNominal);
		String dotFmt = NumberFormat.getInstance(new Locale("id", "ID")).format(expectedNominal);
		String commaFmt = NumberFormat.getInstance(Locale.US).format(expectedNominal);
		String spaceFmt = dotFmt.replace(".", " ");

		String[] candidates = new String[]{dotFmt, commaFmt, spaceFmt, rawDigits};
		boolean nomFound = false;
		for (String cand : candidates) {
			if (cand == null || cand.isEmpty()) continue;
			String regex = "(?<![0-9])" + Pattern.quote(cand) + "(?:[.,]00)?(?![0-9])";
			Matcher m = Pattern.compile(regex).matcher(upper);
			if (m.find()) {
				nomFound = true;
				break;
			}
		}
		res.nominalMatched = nomFound;

		// 4. Cek Tanggal hari ini (multi-format aplikasi Indonesia & Inggris)
		Calendar cal = Calendar.getInstance();
		int day = cal.get(Calendar.DAY_OF_MONTH);
		int month = cal.get(Calendar.MONTH) + 1;
		int year = cal.get(Calendar.YEAR);
		int year2 = year % 100;

		String dd = String.format(Locale.US, "%02d", day);
		String dStr = String.valueOf(day);
		String mm = String.format(Locale.US, "%02d", month);
		String mStr = String.valueOf(month);
		String yyyy = String.valueOf(year);
		String yy = String.format(Locale.US, "%02d", year2);

		String[][] monthNames = new String[][]{
			{"JAN", "JANUARI", "JANUARY"},
			{"FEB", "FEBRUARI", "FEBRUARY"},
			{"MAR", "MARET", "MARCH"},
			{"APR", "APRIL"},
			{"MEI", "MAY"},
			{"JUN", "JUNI", "JUNE"},
			{"JUL", "JULI", "JULY"},
			{"AGT", "AGU", "AUG", "AGUSTUS", "AUGUST"},
			{"SEP", "SEPT", "SEPTEMBER"},
			{"OKT", "OCT", "OKTOBER", "OCTOBER"},
			{"NOV", "NOP", "NOVEMBER"},
			{"DES", "DEC", "DESEMBER", "DECEMBER"}
		};
		String[] curMonthVariants = monthNames[Math.max(0, Math.min(11, month - 1))];

		List<String> datePatterns = new ArrayList<>();
		// Numeric formats
		datePatterns.add(dd + "/" + mm + "/" + yyyy);
		datePatterns.add(dStr + "/" + mStr + "/" + yyyy);
		datePatterns.add(dd + "-" + mm + "-" + yyyy);
		datePatterns.add(dStr + "-" + mStr + "-" + yyyy);
		datePatterns.add(dd + "." + mm + "." + yyyy);
		datePatterns.add(yyyy + "-" + mm + "-" + dd);
		datePatterns.add(yyyy + "/" + mm + "/" + dd);
		datePatterns.add(dd + "/" + mm + "/" + yy);
		datePatterns.add(dd + "-" + mm + "-" + yy);
		datePatterns.add(dd + "." + mm + "." + yy);

		for (String mn : curMonthVariants) {
			datePatterns.add(dd + " " + mn + " " + yyyy);
			datePatterns.add(dStr + " " + mn + " " + yyyy);
			datePatterns.add(dd + "-" + mn + "-" + yyyy);
			datePatterns.add(dStr + "-" + mn + "-" + yyyy);
			datePatterns.add(dd + " " + mn + " " + yy);
			datePatterns.add(dStr + " " + mn + " " + yy);
			datePatterns.add(mn + " " + dd + ", " + yyyy);
			datePatterns.add(mn + " " + dStr + ", " + yyyy);
			datePatterns.add(mn + " " + dd + " " + yyyy);
			datePatterns.add(mn + " " + dStr + " " + yyyy);
		}

		boolean dateFound = false;
		String normalizedUpper = upper.replaceAll("\\s+", " ");
		for (String dp : datePatterns) {
			if (normalizedUpper.contains(dp)) {
				dateFound = true;
				break;
			}
		}
		// Jika tanggal hari ini tidak ditemukan, cek apakah ada tanggal lain pada struk
		// (hanya tanggal, jam diabaikan). Jika tidak ada tanggal sama sekali -> tetap verifikasi.
		boolean otherDateDetected = false;
		if (!dateFound) {
			String numericDateRegex = "(?<![0-9])(?:[0-3]?[0-9][./-][01]?[0-9][./-](?:20)?[0-9]{2}|20[0-9]{2}[/-][01]?[0-9][/-][0-3]?[0-9])(?![0-9])";
			String monthDateRegex = "(?<![A-Z0-9])(?:[0-3]?[0-9]\\s+(?:JAN(?:UARI|UARY)?|FEB(?:RUARI|RUARY)?|MAR(?:ET|CH)?|APR(?:IL)?|MEI|MAY|JUN(?:I|E)?|JUL(?:I|Y)?|AG(?:T|U|USTUS)|AUG(?:UST)?|SEP(?:T|TEMBER)?|OKT(?:OBER)?|OCT(?:OBER)?|NOP|NOV(?:EMBER)?|DES(?:EMBER)?|DEC(?:EMBER)?)(?:\\s+20[0-9]{2})?|(?:JAN(?:UARI|UARY)?|FEB(?:RUARI|RUARY)?|MAR(?:ET|CH)?|APR(?:IL)?|MEI|MAY|JUN(?:I|E)?|JUL(?:I|Y)?|AG(?:T|U|USTUS)|AUG(?:UST)?|SEP(?:T|TEMBER)?|OKT(?:OBER)?|OCT(?:OBER)?|NOP|NOV(?:EMBER)?|DES(?:EMBER)?|DEC(?:EMBER)?)\\s+[0-3]?[0-9],?\\s+20[0-9]{2})(?![A-Z0-9])";
			if (Pattern.compile(numericDateRegex).matcher(normalizedUpper).find()
				|| Pattern.compile(monthDateRegex).matcher(normalizedUpper).find()) {
				otherDateDetected = true;
			}
		}
		res.dateMatched = dateFound || !otherDateDetected;

		res.autoVerified = !res.hasFailureKeyword
			&& res.merchantMatched
			&& res.nominalMatched
			&& res.dateMatched;

		if (res.autoVerified) {
			res.summaryReason = dateFound
				? "Terverifikasi otomatis (RZ CELL, nominal & tanggal cocok)"
				: "Terverifikasi otomatis (RZ CELL & nominal cocok, tanpa tanggal)";
		} else {
			List<String> missing = new ArrayList<>();
			if (res.hasFailureKeyword) missing.add("status transaksi gagal");
			if (!res.merchantMatched) missing.add("merchant RZ CELL tidak terbaca");
			if (!res.nominalMatched) missing.add("nominal " + formatRupiah(expectedNominal) + " tidak cocok");
			if (!res.dateMatched) missing.add("tanggal pada bukti tidak sesuai hari ini");
			res.summaryReason = "Menunggu cek manual (" + android.text.TextUtils.join(", ", missing) + ")";
		}
		return res;
	}

	public static void processDonationReceipt(
		@NonNull final Activity activity,
		@NonNull final Uri imageUri,
		@NonNull final String userKey,
		@NonNull final String displayName,
		@NonNull final String email,
		final long nominal,
		@NonNull final VerificationCallback callback
	) {
		final String rawFileName = extractDisplayFileName(activity, imageUri);
		final String safeFileKey = sanitizeFirebaseKey(rawFileName);
		final byte[] imgBytes = readUriBytes(activity, imageUri);
		final String fileHash = computeSha256(imgBytes);

		FirebaseDatabase.getInstance().getReference("donation_proofs")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snapshot) {
					boolean dupName = !safeFileKey.isEmpty() && snapshot.child("user_files").child(userKey).child(safeFileKey).exists();
					boolean dupHash = !fileHash.isEmpty() && snapshot.child("hashes").child(fileHash).exists();
					if (dupName || dupHash) {
						callback.onResult(false, nominal, "duplicate", "Bukti transfer ini sudah pernah digunakan sebelumnya.");
						return;
					}
					runOcrAndSave(activity, imageUri, userKey, displayName, email, nominal, rawFileName, safeFileKey, fileHash, callback);
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {
					runOcrAndSave(activity, imageUri, userKey, displayName, email, nominal, rawFileName, safeFileKey, fileHash, callback);
				}
			});
	}

	private static void runOcrAndSave(
		@NonNull final Activity activity,
		@NonNull final Uri imageUri,
		@NonNull final String userKey,
		@NonNull final String displayName,
		@NonNull final String email,
		final long nominal,
		@NonNull final String rawFileName,
		@NonNull final String safeFileKey,
		@NonNull final String fileHash,
		@NonNull final VerificationCallback callback
	) {
		try {
			InputImage image = InputImage.fromFilePath(activity, imageUri);
			TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
			recognizer.process(image)
				.addOnSuccessListener(new OnSuccessListener<Text>() {
					@Override
					public void onSuccess(Text visionText) {
						String rawText = visionText != null ? visionText.getText() : "";
						ReceiptCheckResult check = analyzeReceiptText(rawText, nominal);
						saveDonationAndNotify(activity, imageUri, userKey, displayName, email, nominal, rawFileName, safeFileKey, fileHash, check, callback);
					}
				})
				.addOnFailureListener(new OnFailureListener() {
					@Override
					public void onFailure(@NonNull Exception e) {
						ReceiptCheckResult check = new ReceiptCheckResult();
						check.autoVerified = false;
						check.summaryReason = "Menunggu cek manual (gambar bukti belum terbaca OCR)";
						check.ocrSnippet = "";
						saveDonationAndNotify(activity, imageUri, userKey, displayName, email, nominal, rawFileName, safeFileKey, fileHash, check, callback);
					}
				});
		} catch (IOException e) {
			ReceiptCheckResult check = new ReceiptCheckResult();
			check.autoVerified = false;
			check.summaryReason = "Menunggu cek manual (gagal membaca file gambar)";
			check.ocrSnippet = "";
			saveDonationAndNotify(activity, imageUri, userKey, displayName, email, nominal, rawFileName, safeFileKey, fileHash, check, callback);
		}
	}

	private static void saveDonationAndNotify(
		@NonNull final Activity activity,
		@NonNull final Uri imageUri,
		@NonNull final String userKey,
		@NonNull final String displayName,
		@NonNull final String email,
		final long nominal,
		@NonNull final String rawFileName,
		@NonNull final String safeFileKey,
		@NonNull final String fileHash,
		@NonNull final ReceiptCheckResult check,
		@NonNull final VerificationCallback callback
	) {
		final String status = check.autoVerified ? "verified" : "pending";
		final long now = System.currentTimeMillis();
		final String dateStr = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID")).format(new Date(now));

		DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(userKey);
		DatabaseReference donationItemRef = userRef.child("donations").push();
		String donationId = donationItemRef.getKey() != null ? donationItemRef.getKey() : String.valueOf(now);

		Map<String, Object> record = new HashMap<>();
		record.put("id", donationId);
		record.put("nominal", nominal);
		record.put("timestamp", now);
		record.put("status", status);
		record.put("method", "QRIS");
		record.put("merchant", "RZ CELL");
		record.put("fileName", rawFileName);
		record.put("fileHash", fileHash);
		record.put("reason", check.summaryReason);
		record.put("merchantMatched", check.merchantMatched);
		record.put("nominalMatched", check.nominalMatched);
		record.put("dateMatched", check.dateMatched);
		donationItemRef.setValue(record);

		DatabaseReference proofsRef = FirebaseDatabase.getInstance().getReference("donation_proofs");
		Map<String, Object> proofMeta = new HashMap<>();
		proofMeta.put("userKey", userKey);
		proofMeta.put("fileName", rawFileName);
		proofMeta.put("nominal", nominal);
		proofMeta.put("timestamp", now);
		if (!safeFileKey.isEmpty()) {
			proofsRef.child("user_files").child(userKey).child(safeFileKey).setValue(proofMeta);
		}
		if (!fileHash.isEmpty()) {
			proofsRef.child("hashes").child(fileHash).setValue(proofMeta);
		}

		if (check.autoVerified) {
			Map<String, Object> updates = new HashMap<>();
			updates.put("isDonatur", true);
			updates.put("donaturNominal", nominal);
			updates.put("donaturAt", now);
			userRef.updateChildren(updates);
		}

		// Kirim bukti transfer (foto + detail) ke Telegram agar admin bisa cek manual / arsip
		String caption = (check.autoVerified ? "✅ DONASI TERVERIFIKASI OTOMATIS" : "⏳ DONASI DIPROSES (CEK MANUAL)")
			+ "\n\nID Donasi: " + donationId
			+ "\nNama: " + displayName
			+ "\nEmail: " + (email != null && !email.isEmpty() ? email : "-")
			+ "\nUserKey: " + userKey
			+ "\nNominal: " + formatRupiah(nominal)
			+ "\nFile: " + (rawFileName.isEmpty() ? "-" : rawFileName)
			+ "\nWaktu: " + dateStr
			+ "\nCek RZ CELL: " + (check.merchantMatched ? "Cocok" : "Tidak terbaca")
			+ "\nCek Nominal: " + (check.nominalMatched ? "Cocok" : "Tidak cocok")
			+ "\nCek Tanggal: " + (check.dateMatched ? "Cocok" : "Tidak cocok")
			+ "\nCatatan: " + check.summaryReason
			+ (check.ocrSnippet != null && !check.ocrSnippet.isEmpty() ? "\n\nOCR:\n" + check.ocrSnippet : "");

		sendTelegramPhoto(activity, imageUri, caption);
		callback.onResult(check.autoVerified, nominal, status, check.summaryReason);
	}

	private static void sendTelegramPhoto(final Context ctx, final Uri imageUri, final String caption) {
		try {
			final byte[] imageBytes = readUriBytes(ctx, imageUri);
			FirebaseDatabase.getInstance().getReference("settings")
				.addListenerForSingleValueEvent(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snapshot) {
						String token = snapshot.child("telebot_token").getValue() != null
							? snapshot.child("telebot_token").getValue().toString().trim() : "";
						String chatId = snapshot.child("chat_id").getValue() != null
							? snapshot.child("chat_id").getValue().toString().trim() : "";
						if (token.isEmpty() || chatId.isEmpty()) return;

						new Thread(new Runnable() {
							@Override
							public void run() {
								try {
									OkHttpClient client = new OkHttpClient();
									if (imageBytes != null && imageBytes.length > 0) {
										String safeCaption = caption.length() > 1000 ? caption.substring(0, 1000) : caption;
										RequestBody reqBody = new MultipartBody.Builder()
											.setType(MultipartBody.FORM)
											.addFormDataPart("chat_id", chatId)
											.addFormDataPart("caption", safeCaption)
											.addFormDataPart(
												"photo",
												"bukti_tf.jpg",
												RequestBody.create(imageBytes, MediaType.parse("image/jpeg"))
											)
											.build();
										Request req = new Request.Builder()
											.url("https://api.telegram.org/bot" + token + "/sendPhoto")
											.post(reqBody)
											.build();
										Response resp = client.newCall(req).execute();
										resp.close();
									} else {
										JSONObject json = new JSONObject();
										json.put("chat_id", chatId);
										json.put("text", caption);
										RequestBody body = RequestBody.create(
											json.toString(),
											MediaType.parse("application/json; charset=utf-8")
										);
										Request req = new Request.Builder()
											.url("https://api.telegram.org/bot" + token + "/sendMessage")
											.post(body)
											.build();
										Response resp = client.newCall(req).execute();
										resp.close();
									}
								} catch (Exception ignored) {}
							}
						}).start();
					}

					@Override
					public void onCancelled(@NonNull DatabaseError error) {}
				});
		} catch (Exception ignored) {}
	}

	private static String extractDisplayFileName(Context ctx, Uri uri) {
		if (ctx == null || uri == null) return "";
		String name = "";
		if ("content".equalsIgnoreCase(uri.getScheme())) {
			Cursor cursor = null;
			try {
				cursor = ctx.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
				if (cursor != null && cursor.moveToFirst()) {
					int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
					if (idx >= 0) {
						String val = cursor.getString(idx);
						if (val != null) name = val.trim();
					}
				}
			} catch (Exception ignored) {
			} finally {
				if (cursor != null) cursor.close();
			}
		}
		if (name.isEmpty()) {
			String seg = uri.getLastPathSegment();
			if (seg != null) name = seg.trim();
		}
		return name;
	}

	private static String sanitizeFirebaseKey(String raw) {
		if (raw == null) return "";
		return raw.trim().toLowerCase(Locale.US).replaceAll("[.#$\\[\\]/\\\\\\s]+", "_");
	}

	private static String computeSha256(byte[] data) {
		if (data == null || data.length == 0) return "";
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			byte[] digest = md.digest(data);
			StringBuilder sb = new StringBuilder();
			for (byte b : digest) {
				sb.append(String.format(Locale.US, "%02x", b & 0xff));
			}
			return sb.toString();
		} catch (Exception e) {
			return "";
		}
	}

	private static byte[] readUriBytes(Context ctx, Uri uri) {
		try {
			InputStream is = ctx.getContentResolver().openInputStream(uri);
			if (is == null) return null;
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			int n;
			while ((n = is.read(buf)) != -1) {
				bos.write(buf, 0, n);
			}
			is.close();
			return bos.toByteArray();
		} catch (Exception e) {
			return null;
		}
	}
}
