package com.dongflix;

import android.app.Activity;
import android.app.Application;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.webkit.WebView;
import android.widget.AbsListView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.lang.ref.WeakReference;

/**
 * Attaches Material Components ripple feedback to clickable views across all Activities.
 */
public final class MaterialRippleHelper {

    private static final int FALLBACK_RIPPLE_COLOR = 0x38FFFFFF;

    private MaterialRippleHelper() {
    }

    public static void install(@NonNull Application app) {
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                attachToActivity(activity);
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
    }

    public static void attachToActivity(@Nullable Activity activity) {
        if (activity == null || activity.getWindow() == null) return;
        final View decor = activity.getWindow().getDecorView();
        if (decor == null) return;

        applyRecursively(decor);

        Object installed = decor.getTag(R.id.dongflix_ripple_tag);
        if (Boolean.TRUE.equals(installed)) return;
        decor.setTag(R.id.dongflix_ripple_tag, Boolean.TRUE);

        final WeakReference<View> decorRef = new WeakReference<>(decor);
        decor.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                View root = decorRef.get();
                if (root != null && root.isAttachedToWindow()) {
                    applyRecursively(root);
                }
            }
        });
    }

    public static void applyRecursively(@Nullable View view) {
        if (view == null) return;

        if ((view.isClickable() || view.isLongClickable()) && shouldApplyRipple(view)) {
            applyMaterialRipple(view);
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            int count = group.getChildCount();
            for (int i = 0; i < count; i++) {
                applyRecursively(group.getChildAt(i));
            }
        }
    }

    private static boolean shouldApplyRipple(@NonNull View view) {
        if (Boolean.TRUE.equals(view.getTag(R.id.dongflix_ripple_tag))) return false;
        if (view instanceof EditText
            || view instanceof SeekBar
            || view instanceof Switch
            || view instanceof CheckBox
            || view instanceof RadioButton
            || view instanceof WebView
            || view instanceof SurfaceView
            || view instanceof TextureView
            || view instanceof ScrollView
            || view instanceof NestedScrollView
            || view instanceof RecyclerView
            || view instanceof ViewPager2
            || view instanceof AbsListView) {
            return false;
        }
        return true;
    }

    private static void applyMaterialRipple(@NonNull View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;

        if (view instanceof MaterialCardView) {
            int rippleColor = MaterialColors.getColor(
                view,
                com.google.android.material.R.attr.colorControlHighlight,
                FALLBACK_RIPPLE_COLOR
            );
            view.setTag(R.id.dongflix_ripple_tag, Boolean.TRUE);
            ((MaterialCardView) view).setRippleColor(ColorStateList.valueOf(rippleColor));
            return;
        }
        if (view instanceof MaterialButton) {
            int rippleColor = MaterialColors.getColor(
                view,
                com.google.android.material.R.attr.colorControlHighlight,
                FALLBACK_RIPPLE_COLOR
            );
            view.setTag(R.id.dongflix_ripple_tag, Boolean.TRUE);
            ((MaterialButton) view).setRippleColor(ColorStateList.valueOf(rippleColor));
            return;
        }

        Drawable bg = view.getBackground();
        Drawable fg = view.getForeground();
        if (bg instanceof RippleDrawable || fg instanceof RippleDrawable) {
            view.setTag(R.id.dongflix_ripple_tag, Boolean.TRUE);
            return;
        }
        if (fg != null) {
            view.setTag(R.id.dongflix_ripple_tag, Boolean.TRUE);
            return;
        }

        // Wait until the view is measured so we know its exact shape/dimensions.
        if (view.getWidth() <= 0 || view.getHeight() <= 0) return;

        view.setTag(R.id.dongflix_ripple_tag, Boolean.TRUE);
        int rippleColor = MaterialColors.getColor(
            view,
            com.google.android.material.R.attr.colorControlHighlight,
            FALLBACK_RIPPLE_COLOR
        );
        ColorStateList rippleCsl = ColorStateList.valueOf(rippleColor);
        Drawable mask = createMaskDrawable(view, bg);
        view.setForeground(new RippleDrawable(rippleCsl, null, mask));
    }

    @Nullable
    private static Drawable unwrapDrawable(@Nullable Drawable d) {
        for (int i = 0; i < 4 && d != null; i++) {
            if (d instanceof StateListDrawable) {
                d = d.getCurrent();
            } else if (d instanceof LayerDrawable) {
                LayerDrawable ld = (LayerDrawable) d;
                if (ld.getNumberOfLayers() > 0) {
                    d = ld.getDrawable(0);
                } else {
                    break;
                }
            } else if (d instanceof InsetDrawable) {
                d = ((InsetDrawable) d).getDrawable();
            } else {
                break;
            }
        }
        if (d instanceof ColorDrawable && ((ColorDrawable) d).getColor() == Color.TRANSPARENT) {
            return null;
        }
        return d;
    }

    @NonNull
    private static Drawable createMaskDrawable(@NonNull View view, @Nullable Drawable rawBg) {
        Drawable bg = unwrapDrawable(rawBg);
        float density = view.getResources().getDisplayMetrics().density;
        int w = view.getWidth();
        int h = view.getHeight();
        int minDim = Math.min(w, h);
        boolean isSquareishIcon = (view instanceof ImageView && Math.abs(w - h) <= (int) (8f * density))
            || (w <= (int) (64f * density) && h <= (int) (64f * density) && Math.abs(w - h) <= (int) (8f * density));

        if (bg instanceof GradientDrawable) {
            GradientDrawable gd = (GradientDrawable) bg;
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(Color.WHITE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                if (gd.getShape() == GradientDrawable.OVAL) {
                    mask.setShape(GradientDrawable.OVAL);
                    return mask;
                }
                try {
                    float[] radii = gd.getCornerRadii();
                    if (radii != null) {
                        mask.setCornerRadii(radii);
                        return mask;
                    }
                } catch (Throwable ignored) {
                }
                try {
                    float radius = gd.getCornerRadius();
                    if (radius > 0f) {
                        mask.setCornerRadius(radius);
                        return mask;
                    }
                } catch (Throwable ignored) {
                }
            }
            if (isSquareishIcon) {
                mask.setShape(GradientDrawable.OVAL);
            } else {
                mask.setCornerRadius(Math.min(14f * density, minDim * 0.25f));
            }
            return mask;
        }

        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        if (isSquareishIcon) {
            mask.setShape(GradientDrawable.OVAL);
        } else if (h > 0 && h <= (int) (52f * density) && w >= h * 2) {
            mask.setCornerRadius(h / 2f);
        } else {
            mask.setCornerRadius(Math.min(14f * density, minDim * 0.25f));
        }
        return mask;
    }
}
