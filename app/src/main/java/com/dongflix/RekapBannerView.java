package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class RekapBannerView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Path clip = new Path();
    private final float d = getResources().getDisplayMetrics().density;
    private Typeface font = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private ValueAnimator anim;
    private float t = 0f;
    private long lastFrameMs = 0L;

    public RekapBannerView(Context c) { this(c, null); }
    public RekapBannerView(Context c, AttributeSet a) {
        super(c, a);
        setClickable(true);
        setContentDescription("Rekap Donghua 2026");
    }

    /** Opsional: samakan dengan font aplikasi. */
    public void setFont(Typeface f) { font = f; invalidate(); }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), (int) (100 * d));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = 22 * d;
        box.set(d, d, w - d, h - d);
        clip.reset();
        clip.addRoundRect(box, r, r, Path.Direction.CW);

        c.save();
        c.clipPath(clip);

        // Latar ungu tinta
        fill(new LinearGradient(0, 0, w, h,
                new int[]{0xFF2A1B4A, 0xFF141026, 0xFF0B0D1C}, null, Shader.TileMode.CLAMP));
        c.drawRect(box, p);
        // Cahaya emas lembut di belakang angka
        fill(new RadialGradient(50 * d, h / 2, 90 * d,
                0x55E8B75A, 0x00E8B75A, Shader.TileMode.CLAMP));
        c.drawRect(box, p);

        // Cincin qi di sisi kanan
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        for (int i = 0; i < 5; i++) {
            float k = i + t;
            p.setColor(Color.argb((int) (48 * (1 - k / 5f)), 245, 212, 138));
            c.drawCircle(w - 30 * d, h / 2, k * 22 * d + d, p);
        }

        // Partikel emas yang naik
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 18; i++) {
            float u = (i * 0.618f + t) % 1f;
            float glow = (float) (Math.sin(u * Math.PI)
                    * (0.5 + 0.5 * Math.sin(2 * Math.PI * (t + i * 0.37f))));
            p.setColor(Color.argb((int) (200 * glow), 255, 224, 150));
            c.drawCircle(w * ((i * 0.381f + 0.07f) % 1f), h * (1 - u),
                    (0.6f + (i % 3) * 0.3f) * d, p);
        }

        // Kilau yang lewat
        if (t < 0.6f) {
            float x = -80 * d + (t / 0.6f) * (w + 160 * d);
            fill(new LinearGradient(x, 0, x + 60 * d, 30 * d,
                    new int[]{0x00FFFFFF, 0x26FFF1C9, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawRect(box, p);
        }
        c.restore();

        // Bingkai emas
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f * d);
        p.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xFFFFE7AE, 0x55B8863B, 0x22B8863B, 0xFFD9A84E},
                new float[]{0f, 0.3f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, r, r, p);

        // Angka 26 berlapis emas
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
        p.setTextSize(44 * d);
        p.setTextAlign(Paint.Align.CENTER);
        p.setShader(new LinearGradient(0, h / 2 - 18 * d, 0, h / 2 + 18 * d,
                new int[]{0xFFFFF3CF, 0xFFE8B75A, 0xFFA87328}, null, Shader.TileMode.CLAMP));
        c.drawText("26", 48 * d, h / 2 + 15 * d, p);

        // Garis pemisah
        p.setShader(new LinearGradient(0, 20 * d, 0, h - 20 * d,
                new int[]{0x00E8B75A, 0xAAE8B75A, 0x00E8B75A}, null, Shader.TileMode.CLAMP));
        c.drawRect(88 * d, 20 * d, 89 * d, h - 20 * d, p);

        // Teks (mengecil otomatis di layar sempit)
        p.setShader(null);
        p.setTextAlign(Paint.Align.LEFT);
        float tx = 102 * d, max = w - tx - 56 * d;
        text(c, "Rekap Donghua 2026", tx, h / 2 - 4 * d, 18, max, 0xFFFFF8E8,
                Typeface.create(font, Typeface.BOLD));
        text(c, "Lihat perjalanan nontonmu tahun ini", tx, h / 2 + 19 * d, 12.5f, max,
                0xFFC9BBDD, font);

        // Tombol panah emas
        float cx = w - 32 * d + (float) Math.sin(t * 4 * Math.PI) * 1.5f * d, cy = h / 2;
        p.setShader(new LinearGradient(cx, cy - 15 * d, cx, cy + 15 * d,
                0xFFFFE3A0, 0xFFC08A36, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, 15 * d, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF1B1230);
        c.drawLine(cx - 2.5f * d, cy - 5 * d, cx + 2.5f * d, cy, p);
        c.drawLine(cx + 2.5f * d, cy, cx - 2.5f * d, cy + 5 * d, p);
    }

    private void fill(Shader s) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.BLACK);
        p.setShader(s);
    }

    private void text(Canvas c, String s, float x, float y, float dp, float max,
                      int color, Typeface tf) {
        p.setTypeface(tf);
        p.setColor(color);
        p.setTextSize(dp * d);
        float len = p.measureText(s);
        if (len > max) p.setTextSize(dp * d * max / len);
        c.drawText(s, x, y, p);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            animate().scaleX(1f).scaleY(1f).setDuration(140).start();
        }
        return super.onTouchEvent(e);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (ThemeAccentHelper.isLiteModeEnabled(getContext())) {
            t = 0.25f;
            return;
        }
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(3600);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(v -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastFrameMs < 33L) return;
            lastFrameMs = now;
            t = (float) v.getAnimatedValue();
            if (isShown()) invalidate();
        });
        anim.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }
}
