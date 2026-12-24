package com.dongflix;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class RekapBannerView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Path clip = new Path();
    private final float d = getResources().getDisplayMetrics().density;
    private Typeface font = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private Typeface boldFont = Typeface.create(font, Typeface.BOLD);
    private final Typeface numFont = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC);
    private static final float T = 0.25f;
    private float lastW = -1f, lastH = -1f;
    private LinearGradient bgShader, borderShader, numShader, sepShader, arrowShader;
    private RadialGradient glowShader;

    public RekapBannerView(Context c) { this(c, null); }
    public RekapBannerView(Context c, AttributeSet a) {
        super(c, a);
        setClickable(true);
        setContentDescription("Rekap Donghua 2026");
    }

    /** Opsional: samakan dengan font aplikasi. */
    public void setFont(Typeface f) {
        font = f;
        boldFont = Typeface.create(f, Typeface.BOLD);
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), (int) (100 * d));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = 22 * d;
        if (w <= 0f || h <= 0f) return;
        box.set(d, d, w - d, h - d);
        if (w != lastW || h != lastH) {
            lastW = w;
            lastH = h;
            bgShader = new LinearGradient(0, 0, w, h,
                    new int[]{0xFF2A1B4A, 0xFF141026, 0xFF0B0D1C}, null, Shader.TileMode.CLAMP);
            glowShader = new RadialGradient(50 * d, h / 2, 90 * d,
                    0x55E8B75A, 0x00E8B75A, Shader.TileMode.CLAMP);
            borderShader = new LinearGradient(0, 0, w, h,
                    new int[]{0xFFFFE7AE, 0x55B8863B, 0x22B8863B, 0xFFD9A84E},
                    new float[]{0f, 0.3f, 0.7f, 1f}, Shader.TileMode.CLAMP);
            numShader = new LinearGradient(0, h / 2 - 18 * d, 0, h / 2 + 18 * d,
                    new int[]{0xFFFFF3CF, 0xFFE8B75A, 0xFFA87328}, null, Shader.TileMode.CLAMP);
            sepShader = new LinearGradient(0, 20 * d, 0, h - 20 * d,
                    new int[]{0x00E8B75A, 0xAAE8B75A, 0x00E8B75A}, null, Shader.TileMode.CLAMP);
            float cx = w - 32 * d, cy = h / 2;
            arrowShader = new LinearGradient(cx, cy - 15 * d, cx, cy + 15 * d,
                    0xFFFFE3A0, 0xFFC08A36, Shader.TileMode.CLAMP);
        }
        clip.reset();
        clip.addRoundRect(box, r, r, Path.Direction.CW);

        c.save();
        c.clipPath(clip);

        fill(bgShader);
        c.drawRect(box, p);
        fill(glowShader);
        c.drawRect(box, p);

        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        for (int i = 0; i < 5; i++) {
            float k = i + T;
            p.setColor(Color.argb((int) (48 * (1 - k / 5f)), 245, 212, 138));
            c.drawCircle(w - 30 * d, h / 2, k * 22 * d + d, p);
        }

        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 18; i++) {
            float u = (i * 0.618f + T) % 1f;
            float glow = (float) (Math.sin(u * Math.PI)
                    * (0.5 + 0.5 * Math.sin(2 * Math.PI * (T + i * 0.37f))));
            p.setColor(Color.argb((int) (200 * glow), 255, 224, 150));
            c.drawCircle(w * ((i * 0.381f + 0.07f) % 1f), h * (1 - u),
                    (0.6f + (i % 3) * 0.3f) * d, p);
        }
        c.restore();

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f * d);
        p.setShader(borderShader);
        c.drawRoundRect(box, r, r, p);

        p.setStyle(Paint.Style.FILL);
        p.setTypeface(numFont);
        p.setTextSize(44 * d);
        p.setTextAlign(Paint.Align.CENTER);
        p.setShader(numShader);
        c.drawText("26", 48 * d, h / 2 + 15 * d, p);

        p.setShader(sepShader);
        c.drawRect(88 * d, 20 * d, 89 * d, h - 20 * d, p);

        p.setShader(null);
        p.setTextAlign(Paint.Align.LEFT);
        float tx = 102 * d, max = w - tx - 56 * d;
        text(c, "Rekap Donghua 2026", tx, h / 2 - 4 * d, 18, max, 0xFFFFF8E8, boldFont);
        text(c, "Lihat perjalanan nontonmu tahun ini", tx, h / 2 + 19 * d, 12.5f, max,
                0xFFC9BBDD, font);

        float cx = w - 32 * d, cy = h / 2;
        p.setShader(arrowShader);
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
}
