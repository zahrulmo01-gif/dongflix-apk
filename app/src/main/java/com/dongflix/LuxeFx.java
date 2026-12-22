package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Random;

public final class LuxeFx {
    private LuxeFx() {}

    /** Teks emas, angka menghitung naik, dan grafik tumbuh. */
    public static void enhance(View v) {
        if (v instanceof Card) return;
        if ("bar".equals(v.getTag())) {
            final float target = v.getScaleX();
            v.setTag(null);
            v.setScaleX(0f);
            v.animate().scaleX(target).setStartDelay(350).setDuration(900)
                    .setInterpolator(new DecelerateInterpolator()).start();
        } else if ("col".equals(v.getTag())) {
            v.setPivotY(v.getLayoutParams().height);
            v.setScaleY(0f);
            v.animate().scaleY(1f).setStartDelay(350).setDuration(900)
                    .setInterpolator(new DecelerateInterpolator()).start();
        } else if (v instanceof TextView) {
            TextView tv = (TextView) v;
            float sp = tv.getTextSize() / tv.getResources().getDisplayMetrics().scaledDensity;
            if (sp < 34f) return;
            tv.getPaint().setShader(new LinearGradient(0, 0, 0, tv.getTextSize() * 1.25f,
                    new int[]{0xFFFFFFFF, 0xFFFFE3A0, 0xFFD99A3D}, null, Shader.TileMode.MIRROR));
            tv.setShadowLayer(28f, 0f, 0f, 0x66FFC861);
            if (tv.getTag() == null) countUp(tv);
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) enhance(g.getChildAt(i));
        }
    }

    private static void countUp(final TextView tv) {
        String s = tv.getText().toString();
        if (!s.matches("\\d{1,7}( jam)?")) return;
        final String suffix = s.endsWith(" jam") ? " jam" : "";
        final int target = Integer.parseInt(s.replace(" jam", ""));
        // Tahun tidak ikut dihitung naik
        if (suffix.isEmpty() && target >= 2000 && target <= 2100) return;
        tv.setTag(s);
        ValueAnimator a = ValueAnimator.ofInt(0, target);
        a.setDuration(1400);
        a.setInterpolator(new DecelerateInterpolator(2f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator x) {
                tv.setText(x.getAnimatedValue() + suffix);
                if (x.getAnimatedFraction() >= 1f) tv.setTag(null);
            }
        });
        a.start();
    }

    /** Transisi 3D antar slide. */
    public static void attach(RecyclerView rv) {
        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(RecyclerView r, int dx, int dy) {
                for (int i = 0; i < r.getChildCount(); i++) {
                    View c = r.getChildAt(i);
                    float o = Math.max(-1f, Math.min(1f, c.getTop() / (float) Math.max(1, r.getHeight())));
                    float k = Math.abs(o);
                    c.setAlpha(1f - k * 0.7f);
                    c.setScaleX(1f - k * 0.14f);
                    c.setScaleY(1f - k * 0.14f);
                    c.setRotationX(-o * 18f);
                }
            }
        });
    }

    /** Lapisan bintang berkelip dan kembang api. Tidak mengambil sentuhan. */
    public static class Sparkle extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path star = new Path();
        private final float d = getResources().getDisplayMetrics().density;
        private final float[][] s = new float[22][3];
        private long burstAt = 0;

        public Sparkle(Context c) {
            super(c);
            Random r = new Random(7);
            for (float[] a : s) { a[0] = r.nextFloat(); a[1] = r.nextFloat(); a[2] = r.nextFloat(); }
        }

        public void burst() { burstAt = System.currentTimeMillis(); invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float t = (System.currentTimeMillis() % 100000) / 1000f;
            for (float[] a : s) {
                float g = (float) Math.max(0, Math.sin(t * 1.6f + a[2] * 12f));
                p.setColor(Color.argb((int) (190 * g), 255, 232, 170));
                drawStar(c, p, star, a[0] * getWidth(), a[1] * getHeight(), (2 + a[2] * 4) * d * g);
            }
            float u = (System.currentTimeMillis() - burstAt) / 1100f;
            if (u < 1f) {
                float e = 1f - (1f - u) * (1f - u);
                for (int i = 0; i < 36; i++) {
                    double ang = i * Math.PI * 2 / 36;
                    float rad = e * (90 + (i % 3) * 45) * d;
                    p.setColor(i % 2 == 0 ? 0xFFFFD77A : 0xFFD9B8FF);
                    p.setAlpha((int) (255 * (1f - u)));
                    c.drawCircle(getWidth() / 2f + (float) Math.cos(ang) * rad,
                            getHeight() * 0.36f + (float) Math.sin(ang) * rad + u * u * 60 * d,
                            (3 - 2 * u) * d, p);
                }
            }
            postInvalidateDelayed(u < 1f ? 16 : 40);
        }
    }

    static void drawStar(Canvas c, Paint p, Path path, float x, float y, float r) {
        path.reset();
        path.moveTo(x, y - r);
        path.quadTo(x, y, x + r, y);
        path.quadTo(x, y, x, y + r);
        path.quadTo(x, y, x - r, y);
        path.quadTo(x, y, x, y - r);
        c.drawPath(path, p);
    }

    /** Kartu Wrapped: foil emas, hologram bergerak, dan miring saat disentuh. */
    public static class Card extends LinearLayout {
        public boolean still = false; // true saat diekspor jadi gambar
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path(), star = new Path();
        private final RectF box = new RectF();
        private final float d = getResources().getDisplayMetrics().density;

        public Card(Context c) {
            super(c);
            setWillNotDraw(false);
            setClickable(true);
            setCameraDistance(9000 * d);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = 28 * d;
            float t = still ? 0.3f : (System.currentTimeMillis() % 4500) / 4500f;
            box.set(0, 0, w, h);
            clip.reset();
            clip.addRoundRect(box, r, r, Path.Direction.CW);
            c.save();
            c.clipPath(clip);

            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.BLACK);
            p.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xFF241447, 0xFF0E0B1F, 0xFF1F1307}, null, Shader.TileMode.CLAMP));
            c.drawRect(box, p);
            p.setShader(new RadialGradient(w, 0, w * 0.8f, 0x66B065FF, 0x00B065FF, Shader.TileMode.CLAMP));
            c.drawRect(box, p);
            p.setShader(new RadialGradient(0, h, w * 0.8f, 0x55E8A83A, 0x00E8A83A, Shader.TileMode.CLAMP));
            c.drawRect(box, p);

            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(0x1AFFE3A0);
            for (int i = 1; i <= 7; i++) c.drawCircle(w * 0.88f, h * 0.16f, i * 24 * d, p);

            float x = -w + t * 3 * w;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.BLACK);
            p.setShader(new LinearGradient(x, 0, x + w * 0.6f, h * 0.3f,
                    new int[]{0x00FFFFFF, 0x1466E0FF, 0x24FFF1C9, 0x14FF8AD8, 0x00FFFFFF},
                    null, Shader.TileMode.CLAMP));
            c.drawRect(box, p);
            c.restore();

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * d);
            p.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xFFFFF0C2, 0xFFA8742A, 0xFFFFDf95, 0xFF7A5320, 0xFFFFE7AE},
                    null, Shader.TileMode.CLAMP));
            box.inset(d, d);
            c.drawRoundRect(box, r, r, p);
            p.setStrokeWidth(0.7f * d);
            box.inset(6 * d, 6 * d);
            c.drawRoundRect(box, r - 6 * d, r - 6 * d, p);

            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            float[][] at = {{0.93f, 0.07f}, {0.06f, 0.62f}, {0.80f, 0.40f}, {0.55f, 0.96f}};
            for (int i = 0; i < at.length; i++) {
                float g = 0.5f + 0.5f * (float) Math.sin((t + i * 0.25f) * Math.PI * 2);
                p.setColor(Color.argb((int) (230 * g), 255, 232, 170));
                drawStar(c, p, star, w * at[i][0], h * at[i][1], (3 + 5 * g) * d);
            }
            if (!still) postInvalidateDelayed(32);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                setRotationY((e.getX() / getWidth() - 0.5f) * 14f);
                setRotationX((0.5f - e.getY() / getHeight()) * 10f);
            } else {
                animate().rotationX(0).rotationY(0).setDuration(350).start();
            }
            return true;
        }
    }
}
