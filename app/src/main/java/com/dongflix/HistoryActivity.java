package com.dongflix;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class HistoryActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL =
		"https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private RecyclerView recyclerHistory;
	private LinearLayout layoutEmpty;
	private TextView tvCountBadge;
	private final ArrayList<HashMap<String, Object>> historyItems = new ArrayList<>();
	private String currentUserKey = "";
	private DatabaseReference historyRef;
	private ValueEventListener historyListener;

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setupTransparentStatusBar();
		buildUi();
		attachHistoryListener();
	}

	@Override
	protected void onDestroy() {
		if (historyRef != null && historyListener != null) {
			historyRef.removeEventListener(historyListener);
		}
		super.onDestroy();
	}

	private void setupTransparentStatusBar() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			getWindow().setStatusBarColor(Color.TRANSPARENT);
		}
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (12 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout btnBack = new FrameLayout(this);
		int backSz = (int) (38 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(backSz, backSz);
		bLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(bLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#12141A"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		btnBack.setBackground(backBg);

		ImageView ivBack = new ImageView(this);
		int arSz = (int) (18 * d);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams(arSz, arSz, Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Riwayat Tontonan");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		tvCountBadge = new TextView(this);
		tvCountBadge.setText("0 item");
		tvCountBadge.setTextColor(Color.parseColor("#94A3B8"));
		tvCountBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvCountBadge.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			tvCountBadge.setFontFeatureSettings("tnum");
		}
		tvCountBadge.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
		GradientDrawable badgeBg = new GradientDrawable();
		badgeBg.setColor(Color.parseColor("#141720"));
		badgeBg.setCornerRadius(100f);
		badgeBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		tvCountBadge.setBackground(badgeBg);

		topBar.addView(btnBack);
		topBar.addView(tvTitle);
		topBar.addView(tvCountBadge);
		root.addView(topBar);

		layoutEmpty = new LinearLayout(this);
		layoutEmpty.setOrientation(LinearLayout.VERTICAL);
		layoutEmpty.setGravity(Gravity.CENTER);
		layoutEmpty.setPadding((int) (24 * d), (int) (48 * d), (int) (24 * d), (int) (80 * d));
		layoutEmpty.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		layoutEmpty.setVisibility(View.GONE);

		TextView tvEmptyTitle = new TextView(this);
		tvEmptyTitle.setText("Belum ada riwayat tontonan");
		tvEmptyTitle.setTextColor(Color.WHITE);
		tvEmptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvEmptyTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tvEmptyTitle.setGravity(Gravity.CENTER);

		TextView tvEmptyDesc = new TextView(this);
		tvEmptyDesc.setText("Episode yang kamu tonton akan muncul di sini.");
		tvEmptyDesc.setTextColor(Color.parseColor("#64748B"));
		tvEmptyDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvEmptyDesc.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvEmptyDesc.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams edLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		edLp.topMargin = (int) (6 * d);
		tvEmptyDesc.setLayoutParams(edLp);

		layoutEmpty.addView(tvEmptyTitle);
		layoutEmpty.addView(tvEmptyDesc);
		root.addView(layoutEmpty);

		recyclerHistory = new RecyclerView(this);
		recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
		recyclerHistory.setClipToPadding(false);
		recyclerHistory.setPadding((int) (16 * d), (int) (4 * d), (int) (16 * d), (int) (32 * d));
		recyclerHistory.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		root.addView(recyclerHistory);

		setContentView(root);
	}

	private void attachHistoryListener() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || user.getEmail() == null) {
			renderList();
			return;
		}
		currentUserKey = user.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");
		historyRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_history").child(currentUserKey);
		historyListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				historyItems.clear();
				for (DataSnapshot ch : snapshot.getChildren()) {
					if (ch.getValue() instanceof Map) {
						HashMap<String, Object> m = new HashMap<>();
						for (Map.Entry<?, ?> e : ((Map<?, ?>) ch.getValue()).entrySet()) {
							if (e.getKey() != null) m.put(e.getKey().toString(), e.getValue());
						}
						if (!m.containsKey("slug")) m.put("slug", ch.getKey());
						historyItems.add(m);
					}
				}
				Collections.sort(historyItems, new Comparator<HashMap<String, Object>>() {
					@Override
					public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
						return Long.compare(parseLongSafe(b.get("updatedAt")), parseLongSafe(a.get("updatedAt")));
					}
				});
				renderList();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {}
		};
		historyRef.orderByChild("updatedAt").limitToLast(60).addValueEventListener(historyListener);
	}

	private void renderList() {
		if (tvCountBadge != null) tvCountBadge.setText(historyItems.size() + " item");
		if (historyItems.isEmpty()) {
			if (layoutEmpty != null) layoutEmpty.setVisibility(View.VISIBLE);
			if (recyclerHistory != null) recyclerHistory.setVisibility(View.GONE);
		} else {
			if (layoutEmpty != null) layoutEmpty.setVisibility(View.GONE);
			if (recyclerHistory != null) {
				recyclerHistory.setVisibility(View.VISIBLE);
				recyclerHistory.setAdapter(new HistoryAdapter(historyItems));
			}
		}
	}

	private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
		private final ArrayList<HashMap<String, Object>> items;

		HistoryAdapter(ArrayList<HashMap<String, Object>> items) {
			this.items = items;
		}

		@NonNull
		@Override
		public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			LinearLayout card = new LinearLayout(parent.getContext());
			card.setOrientation(LinearLayout.HORIZONTAL);
			card.setGravity(Gravity.CENTER_VERTICAL);
			card.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
			RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.bottomMargin = (int) (10 * d);
			card.setLayoutParams(lp);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(Color.parseColor("#13161F"));
			bg.setCornerRadius(14 * d);
			bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
			card.setBackground(bg);

			CardView thumbCard = new CardView(parent.getContext());
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams((int) (60 * d), (int) (82 * d));
			tLp.rightMargin = (int) (12 * d);
			thumbCard.setLayoutParams(tLp);
			thumbCard.setRadius(10 * d);
			thumbCard.setCardElevation(0f);
			thumbCard.setCardBackgroundColor(Color.parseColor("#181C26"));

			ImageView thumb = new ImageView(parent.getContext());
			thumb.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
			));
			thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
			thumb.setTag("thumb");
			thumbCard.addView(thumb);

			LinearLayout info = new LinearLayout(parent.getContext());
			info.setOrientation(LinearLayout.VERTICAL);
			info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvTitle = new TextView(parent.getContext());
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
			tvTitle.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
			tvTitle.setMaxLines(2);
			tvTitle.setEllipsize(TextUtils.TruncateAt.END);
			tvTitle.setTag("title");

			TextView tvEp = new TextView(parent.getContext());
			tvEp.setTextColor(Color.parseColor("#38BDF8"));
			tvEp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			tvEp.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
			tvEp.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
			LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			eLp.topMargin = (int) (6 * d);
			tvEp.setLayoutParams(eLp);
			GradientDrawable epBg = new GradientDrawable();
			epBg.setColor(Color.parseColor("#182236"));
			epBg.setCornerRadius(100f);
			tvEp.setBackground(epBg);
			tvEp.setTag("ep");

			TextView tvSub = new TextView(parent.getContext());
			tvSub.setTextColor(Color.parseColor("#94A3B8"));
			tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvSub.setTypeface(FontHelper.getRegular(parent.getContext()), Typeface.NORMAL);
			LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			sLp.topMargin = (int) (4 * d);
			tvSub.setLayoutParams(sLp);
			tvSub.setTag("sub");

			info.addView(tvTitle);
			info.addView(tvEp);
			info.addView(tvSub);

			TextView btnRemove = new TextView(parent.getContext());
			btnRemove.setText("✕");
			btnRemove.setTextColor(Color.parseColor("#94A3B8"));
			btnRemove.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			btnRemove.setGravity(Gravity.CENTER);
			LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams((int) (30 * d), (int) (30 * d));
			rmLp.leftMargin = (int) (8 * d);
			btnRemove.setLayoutParams(rmLp);
			GradientDrawable rmBg = new GradientDrawable();
			rmBg.setShape(GradientDrawable.OVAL);
			rmBg.setColor(Color.parseColor("#181C26"));
			btnRemove.setBackground(rmBg);
			btnRemove.setTag("btn_remove");

			card.addView(thumbCard);
			card.addView(info);
			card.addView(btnRemove);
			return new ViewHolder(card);
		}

		@Override
		public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
			final HashMap<String, Object> item = items.get(position);
			if (item == null) return;
			final String slug = safeStr(item, "slug", "");
			String title = safeStr(item, "title", "Donghua");
			String epRaw = safeStr(item, "episode", "1").trim();
			String remaining = safeStr(item, "remainingText", "Lanjutkan menonton");
			String cov = safeStr(item, "cover", "");
			if (cov.isEmpty()) cov = safeStr(item, "poster", "");

			ImageView thumb = holder.itemView.findViewWithTag("thumb");
			TextView tvTitle = holder.itemView.findViewWithTag("title");
			TextView tvEp = holder.itemView.findViewWithTag("ep");
			TextView tvSub = holder.itemView.findViewWithTag("sub");
			TextView btnRemove = holder.itemView.findViewWithTag("btn_remove");

			if (tvTitle != null) tvTitle.setText(title);
			if (tvEp != null) tvEp.setText(epRaw.toUpperCase(Locale.US).startsWith("EP") ? epRaw.toUpperCase(Locale.US) : "EP " + epRaw);
			if (tvSub != null) tvSub.setText(remaining);
			if (thumb != null) {
				if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(HistoryActivity.this).load(Uri.parse(cov))
						.placeholder(R.drawable.default_image).error(R.drawable.default_image).into(thumb);
				} else {
					thumb.setImageResource(R.drawable.default_image);
				}
			}
			if (btnRemove != null) {
				btnRemove.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (!slug.isEmpty() && !currentUserKey.isEmpty()) {
							FirebaseDatabase.getInstance(FIREBASE_DB_URL)
								.getReference("user_history").child(currentUserKey).child(slug)
								.removeValue();
						}
					}
				});
			}
			holder.itemView.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (slug.isEmpty()) return;
					Intent intent = new Intent(HistoryActivity.this, WatchActivity.class);
					intent.putExtra("slug", slug);
					startActivity(intent);
				}
			});
		}

		@Override
		public int getItemCount() {
			return items.size();
		}

		class ViewHolder extends RecyclerView.ViewHolder {
			ViewHolder(@NonNull View itemView) { super(itemView); }
		}
	}

	private String safeStr(HashMap<String, Object> map, String key, String def) {
		if (map == null || !map.containsKey(key) || map.get(key) == null) return def;
		return String.valueOf(map.get(key));
	}

	private long parseLongSafe(Object val) {
		if (val == null) return 0L;
		try {
			return Long.parseLong(String.valueOf(val).trim());
		} catch (Exception e) {
			return 0L;
		}
	}
}
