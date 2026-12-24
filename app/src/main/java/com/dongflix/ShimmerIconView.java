package com.dongflix;

import android.content.Context;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * Lightweight badge ImageView (offscreen saveLayer shimmer disabled for smooth scrolling).
 */
public class ShimmerIconView extends AppCompatImageView {

	public ShimmerIconView(Context context) {
		super(context);
		setScaleType(ScaleType.FIT_CENTER);
	}
}
