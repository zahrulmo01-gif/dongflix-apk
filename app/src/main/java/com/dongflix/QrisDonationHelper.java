package com.dongflix;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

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

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dynamic QRIS generator (EMVCo Tag 54 nominal + CRC16-CCITT) and automatic receipt OCR verifier.
 */
public final class QrisDonationHelper {

    public static final int REQ_PICK_DONATION_PROOF = 790;
    private static final String FIREBASE_DB_URL =
        "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
    private static final String FALLBACK_STATIC_QRIS =
        "00020101021126610014COM.GO-JEK.WWW01189360091431163053210210G1163053210303UMI51440014ID.CO.QRIS.WWW0215ID10243116305320303UMI5204581253033605802ID5912DONGFLIX APP6007JAKARTA6105121906304";

    private static long pendingNominal = 10000L;
    private static String pendingUserKey = "";
    private static String pendingUserName = "";
    private static String pendingUserEmail = "";
    private static DonationSuccessListener pendingListener;
    private static Dialog activeDialog;
    private static ProgressBar activeVerifySpinner;
    private static TextView activeVerifyBtn;

    public interface DonationSuccessListener {
        void onVerified(long nominal);
    }

    private QrisDonationHelper() {
    }

    public static void showDonationSheet(
        final Activity activity,
        final String userKey,
        final String userName,
        final String userEmail,
        final DonationSuccessListener listener
    ) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        pendingUserKey = userKey != null ? userKey : "";
        pendingUserName = userName != null ? userName : "Pengguna";
        pendingUserEmail = userEmail != null ? userEmail : "";
        pendingListener = listener;
        if (pendingNominal < 1000L) pendingNominal = 10000L;

        final float d = activity.getResources().getDisplayMetrics().density;
        final Dialog sheet = new Dialog(activity);
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
        activeDialog = sheet;

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int) (20 * d), (int) (18 * d), (int) (20 * d), (int) (24 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#11141C"));
        float r = 24 * d;
        bg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
        root.setBackground(bg);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("Donasi Pengembangan Aplikasi");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        root.addView(tvTitle);

        TextView tvDesc = new TextView(activity);
        tvDesc.setText("Bantu aplikasi ini berkembang. Donatur otomatis mendapat centang biru di profil, chat, komentar & leaderboard.");
        tvDesc.setTextColor(Color.parseColor("#94A3B8"));
        tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        dLp.topMargin = (int) (4 * d);
        dLp.bottomMargin = (int) (14 * d);
        tvDesc.setLayoutParams(dLp);
        root.addView(tvDesc);

        final long[] presets = {5000L, 10000L, 25000L, 50000L, 100000L};
        LinearLayout presetRow = new LinearLayout(activity);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        prLp.bottomMargin = (int) (10 * d);
        presetRow.setLayoutParams(prLp);

        final EditText etNominal = new EditText(activity);
        etNominal.setInputType(InputType.TYPE_CLASS_NUMBER);
        etNominal.setText(String.valueOf(pendingNominal));
        etNominal.setTextColor(Color.WHITE);
        etNominal.setHint("Nominal (min Rp 1.000)");
        etNominal.setHintTextColor(Color.parseColor("#64748B"));
        etNominal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        etNominal.setPadding((int) (14 * d), (int) (11 * d), (int) (14 * d), (int) (11 * d));
        GradientDrawable etBg = new GradientDrawable();
        etBg.setColor(Color.parseColor("#181C26"));
        etBg.setCornerRadius(12 * d);
        etBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2A3244"));
        etNominal.setBackground(etBg);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        etLp.bottomMargin = (int) (14 * d);
        etNominal.setLayoutParams(etLp);

        final ImageView ivQris = new ImageView(activity);
        int qrSz = (int) (210 * d);
        LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(qrSz, qrSz);
        qrLp.gravity = Gravity.CENTER_HORIZONTAL;
        ivQris.setLayoutParams(qrLp);
        ivQris.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
        GradientDrawable qrBox = new GradientDrawable();
        qrBox.setColor(Color.WHITE);
        qrBox.setCornerRadius(16 * d);
        ivQris.setBackground(qrBox);

        final TextView tvNominalBadge = new TextView(activity);
        tvNominalBadge.setTextColor(Color.parseColor("#38BDF8"));
        tvNominalBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tvNominalBadge.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nbLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        nbLp.topMargin = (int) (8 * d);
        nbLp.bottomMargin = (int) (14 * d);
        tvNominalBadge.setLayoutParams(nbLp);

        final String[] staticQrisHolder = {FALLBACK_STATIC_QRIS};
        final Runnable refreshQr = new Runnable() {
            @Override
            public void run() {
                long amt = Math.max(1000L, pendingNominal);
                tvNominalBadge.setText("Scan QRIS • Nominal: " + formatRupiah(amt));
                String dynPayload = buildDynamicQris(staticQrisHolder[0], amt);
                Bitmap bmp = generateQrBitmap(dynPayload, 520);
                if (bmp != null) {
                    ivQris.setImageBitmap(bmp);
                }
            }
        };

        final List<TextView> chips = new ArrayList<>();
        final int accent = ThemeAccentHelper.getPrimaryColor(activity);
        for (final long amt : presets) {
            final TextView chip = new TextView(activity);
            chip.setText((amt / 1000) + "rb");
            chip.setTextColor(Color.WHITE);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cLp.rightMargin = (int) (6 * d);
            chip.setLayoutParams(cLp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pendingNominal = amt;
                    etNominal.setText(String.valueOf(amt));
                    etNominal.setSelection(etNominal.getText().length());
                    refreshPresetChipStyles(chips, presets, amt, accent, d);
                    refreshQr.run();
                }
            });
            chips.add(chip);
            presetRow.addView(chip);
        }
        refreshPresetChipStyles(chips, presets, pendingNominal, accent, d);

        etNominal.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                try {
                    long parsed = Long.parseLong(s.toString().trim());
                    if (parsed >= 1000L) {
                        pendingNominal = parsed;
                        refreshPresetChipStyles(chips, presets, parsed, accent, d);
                        refreshQr.run();
                    }
                } catch (Exception ignored) {}
            }
        });

        root.addView(presetRow);
        root.addView(etNominal);
        root.addView(ivQris);
        root.addView(tvNominalBadge);

        activeVerifySpinner = new ProgressBar(activity);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams((int) (26 * d), (int) (26 * d));
        spLp.gravity = Gravity.CENTER_HORIZONTAL;
        spLp.bottomMargin = (int) (8 * d);
        activeVerifySpinner.setLayoutParams(spLp);
        activeVerifySpinner.setVisibility(View.GONE);
        root.addView(activeVerifySpinner);

        activeVerifyBtn = new TextView(activity);
        activeVerifyBtn.setText("Sudah Transfer? Upload Bukti Pembayaran");
        activeVerifyBtn.setTextColor(Color.WHITE);
        activeVerifyBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        activeVerifyBtn.setGravity(Gravity.CENTER);
        activeVerifyBtn.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(accent);
        btnBg.setCornerRadius(14 * d);
        activeVerifyBtn.setBackground(btnBg);
        activeVerifyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pendingNominal < 1000L) {
                    DongflixToast.show(activity, "Minimal donasi Rp 1.000");
                    return;
                }
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("image/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/jpeg", "image/png", "image/webp"});
                }
                activity.startActivityForResult(Intent.createChooser(intent, "Pilih Bukti Transfer"), REQ_PICK_DONATION_PROOF);
            }
        });
        root.addView(activeVerifyBtn);

        scroll.addView(root);
        sheet.setContentView(scroll);
        Window win = sheet.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            win.setGravity(Gravity.BOTTOM);
        }

        refreshQr.run();
        FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("settings")
            .addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snap) {
                    if (!snap.exists()) return;
                    String q1 = snap.child("qris_payload").getValue() != null ? snap.child("qris_payload").getValue().toString().trim() : "";
                    String q2 = snap.child("qris_code").getValue() != null ? snap.child("qris_code").getValue().toString().trim() : "";
                    String chosen = !q1.isEmpty() ? q1 : q2;
                    if (!chosen.isEmpty()) {
                        staticQrisHolder[0] = chosen;
                        refreshQr.run();
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });

        sheet.show();
    }

    public static void handleDonationProofResult(final Activity activity, final Uri imageUri) {
        if (activity == null || imageUri == null) return;
        if (activeVerifySpinner != null) activeVerifySpinner.setVisibility(View.VISIBLE);
        if (activeVerifyBtn != null) {
            activeVerifyBtn.setEnabled(false);
            activeVerifyBtn.setText("Memverifikasi bukti transfer...");
        }

        try {
            InputImage image = InputImage.fromFilePath(activity, imageUri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                .addOnSuccessListener(new OnSuccessListener<Text>() {
                    @Override
                    public void onSuccess(Text visionText) {
                        String rawText = visionText != null ? visionText.getText() : "";
                        verifyRecognizedReceiptText(activity, rawText);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        resetVerifyButton();
                        DongflixToast.show(activity, "Gagal membaca bukti transfer");
                    }
                });
        } catch (Exception e) {
            resetVerifyButton();
            DongflixToast.show(activity, "Tidak dapat memproses gambar");
        }
    }

    private static void verifyRecognizedReceiptText(final Activity activity, String rawText) {
        String low = (rawText != null ? rawText : "").toLowerCase(Locale.US);
        String digitsOnly = low.replaceAll("[^0-9]", "");
        String expectedDigits = String.valueOf(Math.max(1000L, pendingNominal));

        String[] keywords = {
            "berhasil", "sukses", "success", "transaksi", "transfer",
            "pembayaran", "qris", "dana", "gopay", "ovo", "shopeepay",
            "linkaja", "bca", "bri", "bni", "mandiri", "seabank", "jago",
            "nominal", "total", "rp", "idr"
        };
        int kwMatches = 0;
        for (String kw : keywords) {
            if (low.contains(kw)) kwMatches++;
        }
        boolean hasAmount = digitsOnly.contains(expectedDigits);

        if (kwMatches < 2 && !(kwMatches >= 1 && hasAmount)) {
            resetVerifyButton();
            DongflixToast.show(activity, "Bukti transfer tidak terbaca sebagai transaksi valid");
            return;
        }
        if (!hasAmount) {
            resetVerifyButton();
            DongflixToast.show(activity, "Nominal " + formatRupiah(pendingNominal) + " tidak ditemukan di bukti");
            return;
        }

        if (!pendingUserKey.isEmpty()) {
            DatabaseReference userRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
                .getReference("users")
                .child(pendingUserKey);
            Map<String, Object> updates = new HashMap<>();
            updates.put("isDonatur", true);
            updates.put("donaturNominal", pendingNominal);
            updates.put("donaturAt", System.currentTimeMillis());
            userRef.updateChildren(updates);
        }

        String tgMsg = "DONASI BARU TERVERIFIKASI OTOMATIS\n"
            + "User: " + pendingUserName + "\n"
            + "Email: " + pendingUserEmail + "\n"
            + "Nominal: " + formatRupiah(pendingNominal);
        TelegramReportHelper.sendMessage(activity, tgMsg, null);

        resetVerifyButton();
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        DongflixToast.show(activity, "Terima kasih! Centang biru donatur aktif");
        if (pendingListener != null) {
            pendingListener.onVerified(pendingNominal);
        }
    }

    private static void resetVerifyButton() {
        if (activeVerifySpinner != null) activeVerifySpinner.setVisibility(View.GONE);
        if (activeVerifyBtn != null) {
            activeVerifyBtn.setEnabled(true);
            activeVerifyBtn.setText("Sudah Transfer? Upload Bukti Pembayaran");
        }
    }

    private static void refreshPresetChipStyles(List<TextView> chips, long[] presets, long activeAmt, int accent, float d) {
        for (int i = 0; i < chips.size(); i++) {
            boolean sel = (presets[i] == activeAmt);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(10 * d);
            bg.setColor(sel ? accent : Color.parseColor("#1A1F2B"));
            chips.get(i).setBackground(bg);
        }
    }

    public static String buildDynamicQris(String staticQris, long amountIdr) {
        if (staticQris == null || staticQris.trim().isEmpty()) return "";
        String qris = staticQris.trim();
        int crcIdx = qris.lastIndexOf("6304");
        if (crcIdx > 0) {
            qris = qris.substring(0, crcIdx);
        }
        qris = qris.replaceFirst("010211", "010212");

        String amtStr = String.valueOf(Math.max(1000L, amountIdr));
        String tag54 = "54" + String.format(Locale.US, "%02d", amtStr.length()) + amtStr;

        // Strip existing tag 54 if present, then insert right before 5802ID
        String cleaned = stripTlvTag(qris, "54");
        int countryIdx = cleaned.indexOf("5802ID");
        String payload;
        if (countryIdx > 0) {
            payload = cleaned.substring(0, countryIdx) + tag54 + cleaned.substring(countryIdx);
        } else {
            payload = cleaned + tag54;
        }
        String withCrcHeader = payload + "6304";
        return withCrcHeader + computeCrc16Ccitt(withCrcHeader);
    }

    private static String stripTlvTag(String tlv, String targetTag) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i + 4 <= tlv.length()) {
            String tag = tlv.substring(i, i + 2);
            int len;
            try {
                len = Integer.parseInt(tlv.substring(i + 2, i + 4));
            } catch (Exception e) {
                return tlv;
            }
            int end = i + 4 + len;
            if (end > tlv.length()) return tlv;
            if (!targetTag.equals(tag)) {
                sb.append(tlv, i, end);
            }
            i = end;
        }
        return sb.toString();
    }

    private static String computeCrc16Ccitt(String input) {
        int crc = 0xFFFF;
        byte[] bytes = input.getBytes();
        for (byte b : bytes) {
            crc ^= ((b & 0xFF) << 8);
            for (int bit = 0; bit < 8; bit++) {
                if ((crc & 0x8000) != 0) {
                    crc = (crc << 1) ^ 0x1021;
                } else {
                    crc <<= 1;
                }
                crc &= 0xFFFF;
            }
        }
        return String.format(Locale.US, "%04X", crc);
    }

    private static Bitmap generateQrBitmap(String content, int sizePx) {
        try {
            Hashtable<EncodeHintType, Object> hints = new Hashtable<>();
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565);
            for (int y = 0; y < sizePx; y++) {
                for (int x = 0; x < sizePx; x++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    public static String formatRupiah(long amount) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
        return "Rp " + nf.format(amount);
    }
}
