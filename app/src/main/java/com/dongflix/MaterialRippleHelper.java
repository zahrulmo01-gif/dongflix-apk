package com.dongflix;

import android.app.Activity;
import android.app.Application;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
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
        view.setTag(R.id.dongflix_ripple_tag, Boolean.TRUE);

        int rippleColor = MaterialColors.getColor(
            view,
            com.google.android.material.R.attr.colorControlHighlight,
            FALLBACK_RIPPLE_COLOR
        );
        ColorStateList rippleCsl = ColorStateList.valueOf(rippleColor);

        if (view instanceof MaterialCardView) {
            ((MaterialCardView) view).setRippleColor(rippleCsl);
            return;
        }
        if (view instanceof MaterialButton) {
            ((MaterialButton) view).setRippleColor(rippleCsl);
            return;
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;

        Drawable bg = view.getBackground();
        Drawable fg = view.getForeground();
        if (bg instanceof RippleDrawable || fg instanceof RippleDrawable) return;
        if (fg != null) return;

        Drawable mask = createMaskDrawable(view, bg);
        view.setForeground(new RippleDrawable(rippleCsl, null, mask));
    }

    @Nullable
    private static Drawable createMaskDrawable(@NonNull View view, @Nullable Drawable bg) {
        if (bg == null) {
            float density = view.getResources().getDisplayMetrics().density;
            int maxIconPx = (int) (56f * density);
            if (view.getWidth() > 0 && view.getWidth() <= maxIconPx && view.getHeight() > 0 && view.getHeight() <= maxIconPx) {
                return null;
            }
            return new ColorDrawable(Color.WHITE);
        }

        if (bg instanceof GradientDrawable) {
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(Color.WHITE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                try {
                    float[] radii = ((GradientDrawable) bg).getCornerRadii();
                    if (radii != null) {
                        mask.setCornerRadii(radii);
                        return mask;
                    }
                } catch (Throwable ignored) {
                }
                try {
                    float radius = ((GradientDrawable) bg).getCornerRadius();
                    if (radius > 0f) {
                        mask.setCornerRadius(radius);
                        return mask;
                    }
                } catch (Throwable ignored) {
                }
            }
            return mask;
        }

        return new ColorDrawable(Color.WHITE);
    }
}
