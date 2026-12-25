package com.dongflix;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;

public class FliixSearchActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private EditText etQuery;
	private RecyclerView rvResults;
	private LinearLayout skeletonView;
	private SkeletonPlaceholderHelper skeletonHelper;
	private TextView tvEmpty;
	private String activeTab = "video"; // "video" | "user"

	private final ArrayList<HashMap<String, Object>> allPosts = new ArrayList<>();
	private final ArrayList<String[]> allUsers = new ArrayList<>();
	private static final ArrayList<String[]> sUsersCache = new ArrayList<>();
	private static long sUsersCachedAtMs = 0L;
	private static final long USERS_CACHE_TTL_MS = 5L * 60L * 1000L;
	private final java.util.HashSet<String> storyAuthorEmails = new java.util.HashSet<>();
	private com.google.android.exoplayer2.ExoPlayer activeDialogPlayer;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#0B0C10"));
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}
		buildUi();
		String initQuery = getIntent() != null ? getIntent().getStringExtra("query") : null;
		if (initQuery != null && !initQuery.trim().isEmpty() && etQuery != null) {
			etQuery.setText(initQuery.trim());
			etQuery.setSelection(etQuery.getText().length());
		}
		loadPosts();
		loadUsers();
		FeedStorageConfig.fetchStoriesFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> stories) {
				if (isFinishing() || isDestroyed()) return;
				storyAuthorEmails.clear();
				if (stories != null) {
					for (HashMap<String, Object> s : stories) {
						String em = safeStr(s, "author_email", "").trim().toLowerCase(Locale.US);
						if (!em.isEmpty()) storyAuthorEmails.add(em);
					}
				}
				if ("user".equals(activeTab) && rvResults != null && rvResults.getAdapter() != null) {
					rvResults.getAdapter().notifyDataSetChanged();
				}
			}
			@Override public void onError(String message) {}
		});
	}

	private void buildUi() {
		final float d = getResources().getDisplayMetrics().density;
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));

		// Top search bar
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (12 * d), (int) (12 * d), (int) (14 * d), (int) (10 * d));

		ImageView ivBack = new ImageView(this);
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivBack.setPadding((int) (6 * d), (int) (6 * d), (int) (8 * d), (int) (6 * d));
		ivBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		topBar.addView(ivBack, new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));

		etQuery = new EditText(this);
		etQuery.setHint("Cari video Fliix atau pengguna...");
		etQuery.setHintTextColor(Color.parseColor("#64748B"));
		etQuery.setTextColor(Color.WHITE);
		etQuery.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etQuery.setSingleLine(true);
		etQuery.setPadding((int) (14 * d), (int) (9 * d), (int) (14 * d), (int) (9 * d));
		GradientDrawable qBg = new GradientDrawable();
		qBg.setColor(Color.parseColor("#171A23"));
		qBg.setCornerRadius(100 * d);
		etQuery.setBackground(qBg);
		LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		qLp.leftMargin = (int) (6 * d);
		qLp.rightMargin = (int) (8 * d);
		etQuery.setLayoutParams(qLp);
		etQuery.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderResults(); }
			@Override public void afterTextChanged(Editable s) {}
		});
		topBar.addView(etQuery);

		TextView tvSearchBtn = new TextView(this);
		tvSearchBtn.setText("Cari");
		tvSearchBtn.setTextColor(Color.parseColor("#FE2C55"));
		tvSearchBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvSearchBtn.setTypeface(null, Typeface.BOLD);
		tvSearchBtn.setPadding((int) (6 * d), (int) (6 * d), (int) (4 * d), (int) (6 * d));
		tvSearchBtn.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { renderResults(); }
		});
		topBar.addView(tvSearchBtn);
		root.addView(topBar);

		// Tabs: Video & Post | Pengguna
		final LinearLayout tabsRow = new LinearLayout(this);
		tabsRow.setOrientation(LinearLayout.HORIZONTAL);
		final String[] tKeys = new String[]{"video", "user"};
		final String[] tNames = new String[]{"Video & Post", "Pengguna"};
		for (int i = 0; i < tKeys.length; i++) {
			final String tk = tKeys[i];
			LinearLayout tw = new LinearLayout(this);
			tw.setOrientation(LinearLayout.VERTICAL);
			tw.setGravity(Gravity.CENTER);
			tw.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tv = new TextView(this);
			tv.setText(tNames[i]);
			tv.setGravity(Gravity.CENTER);
			tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tv.setTextColor(tk.equals(activeTab) ? Color.WHITE : Color.parseColor("#8E8E93"));
			tv.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
			tw.addView(tv);

			View ind = new View(this);
			ind.setBackgroundColor(tk.equals(activeTab) ? Color.WHITE : Color.TRANSPARENT);
			tw.addView(ind, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (2 * d)));

			tw.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					activeTab = tk;
					for (int j = 0; j < tabsRow.getChildCount(); j++) {
						LinearLayout item = (LinearLayout) tabsRow.getChildAt(j);
						boolean sel = tKeys[j].equals(activeTab);
						((TextView) item.getChildAt(0)).setTextColor(sel ? Color.WHITE : Color.parseColor("#8E8E93"));
						item.getChildAt(1).setBackgroundColor(sel ? Color.WHITE : Color.TRANSPARENT);
					}
					renderResults();
				}
			});
			tabsRow.addView(tw);
		}
		root.addView(tabsRow);

		FrameLayout body = new FrameLayout(this);
		body.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		rvResults = new RecyclerView(this);
		rvResults.setPadding((int) (6 * d), (int) (8 * d), (int) (6 * d), (int) (12 * d));
		rvResults.setClipToPadding(false);
		body.addView(rvResults, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		skeletonHelper = new SkeletonPlaceholderHelper();
		skeletonView = skeletonHelper.createGridSkeleton(this, 3);
		skeletonView.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
		body.addView(skeletonView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		skeletonHelper.start();

		tvEmpty = new TextView(this);
		tvEmpty.setTextColor(Color.parseColor("#94A3B8"));
		tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvEmpty.setGravity(Gravity.CENTER);
		tvEmpty.setVisibility(View.GONE);
		body.addView(tvEmpty, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		final android.widget.ProgressBar pbLoadMore = new android.widget.ProgressBar(this);
		pbLoadMore.setId(android.R.id.progress);
		pbLoadMore.setVisibility(View.GONE);
		FrameLayout.LayoutParams pbLp = new FrameLayout.LayoutParams((int) (28 * d), (int) (28 * d), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
		pbLp.bottomMargin = (int) (14 * d);
		body.addView(pbLoadMore, pbLp);

		root.addView(body);
		setContentView(root);
	}

	private void loadPosts() {
		FeedStorageConfig.fetchPostsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> list) {
				if (isFinishing() || isDestroyed()) return;
				allPosts.clear();
				if (list != null) allPosts.addAll(list);
				if ("video".equals(activeTab)) renderResults();
			}
			@Override public void onError(String message) {}
		});
	}

	private void loadUsers() {
		if (!sUsersCache.isEmpty() && (System.currentTimeMillis() - sUsersCachedAtMs) < USERS_CACHE_TTL_MS) {
			allUsers.clear();
			allUsers.addAll(sUsersCache);
			if ("user".equals(activeTab)) renderResults();
			return;
		}
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.orderByChild("exp")
			.limitToLast(40)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					allUsers.clear();
					for (DataSnapshot ch : snap.getChildren()) {
						String key = ch.getKey();
						if (key == null) continue;
						String email = key.replace(",", ".").trim().toLowerCase(Locale.US);
						String name = ch.child("name").getValue() != null ? ch.child("name").getValue().toString().trim() : "";
						String uname = ch.child("username").getValue() != null ? ch.child("username").getValue().toString().trim() : "";
						String av = ch.child("photoURL").getValue() != null ? ch.child("photoURL").getValue().toString().trim() : "";
						if (name.isEmpty()) name = !uname.isEmpty() ? uname : (email.contains("@") ? email.substring(0, email.indexOf("@")) : email);
						allUsers.add(new String[]{email, name, uname, av});
					}
					sUsersCache.clear();
					sUsersCache.addAll(allUsers);
					sUsersCachedAtMs = System.currentTimeMillis();
					if ("user".equals(activeTab)) renderResults();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void renderResults() {
		if (skeletonView != null) skeletonView.setVisibility(View.GONE);
		if (skeletonHelper != null) skeletonHelper.stop();
		final float d = getResources().getDisplayMetrics().density;
		String q = etQuery.getText() != null ? etQuery.getText().toString().trim().toLowerCase(Locale.US) : "";

		if ("video".equals(activeTab)) {
			final ArrayList<HashMap<String, Object>> scored = new ArrayList<>();
			String[] tokens = q.isEmpty() ? new String[0] : q.split("\\s+");

			for (HashMap<String, Object> p : allPosts) {
				String caption = safeStr(p, "caption", "").toLowerCase(Locale.US);
				String aName = safeStr(p, "author_name", "").toLowerCase(Locale.US);
				String aUser = safeStr(p, "author_username", "").toLowerCase(Locale.US);
				String mType = safeStr(p, "media_type", "text");
				if ("text".equals(mType)) continue;

				int score = 0;
				if (q.isEmpty()) {
					score = 10;
				} else {
					if (caption.contains(q)) score += 100;
					if (aName.contains(q) || aUser.contains(q)) score += 70;
					for (String tok : tokens) {
						if (tok.isEmpty()) continue;
						if (caption.contains(tok)) score += 30;
						if (aName.contains(tok) || aUser.contains(tok)) score += 20;
					}
				}
				if (score > 0) {
					int views = (int) parseLongSafe(p.get("views_count"));
					int likes = (int) parseLongSafe(p.get("likes_count"));
					if ("video".equals(mType)) score += 15;
					score += Math.min(50, views + likes * 3);
					HashMap<String, Object> copy = new HashMap<>(p);
					copy.put("_search_score", score);
					scored.add(copy);
				}
			}

			if (q.isEmpty()) {
				Collections.shuffle(scored);
			} else {
				Collections.sort(scored, new Comparator<HashMap<String, Object>>() {
					@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
						return Long.compare(parseLongSafe(b.get("_search_score")), parseLongSafe(a.get("_search_score")));
					}
				});
			}

			final boolean isDefaultBrowse = q.isEmpty();
			final int pageSize = 10;
			final ArrayList<HashMap<String, Object>> visibleList = new ArrayList<>();
			if (isDefaultBrowse) {
				int initEnd = Math.min(pageSize, scored.size());
				for (int i = 0; i < initEnd; i++) visibleList.add(scored.get(i));
			} else {
				visibleList.addAll(scored);
			}
			final boolean[] isLoadingMore = new boolean[]{false};
			final android.widget.ProgressBar pbMore = findViewById(android.R.id.progress);
			if (pbMore != null) pbMore.setVisibility(View.GONE);

			tvEmpty.setVisibility(visibleList.isEmpty() ? View.VISIBLE : View.GONE);
			tvEmpty.setText(q.isEmpty() ? "Belum ada video Fliix" : "Video tidak ditemukan");
			final GridLayoutManager glm = new GridLayoutManager(this, 2);
			rvResults.setLayoutManager(glm);
			rvResults.clearOnScrollListeners();
			final RecyclerView.Adapter<RecyclerView.ViewHolder> vidAdapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
				@NonNull @Override
				public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
					LinearLayout card = new LinearLayout(parent.getContext());
					card.setOrientation(LinearLayout.VERTICAL);
					RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					lp.setMargins((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (10 * d));
					card.setLayoutParams(lp);

					FrameLayout thumbWrap = new FrameLayout(parent.getContext());
					thumbWrap.setBackgroundColor(Color.parseColor("#161922"));
					GradientDrawable tBg = new GradientDrawable();
					tBg.setColor(Color.parseColor("#161922"));
					tBg.setCornerRadius(10 * d);
					thumbWrap.setBackground(tBg);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) thumbWrap.setClipToOutline(true);

					ImageView ivThumb = new ImageView(parent.getContext());
					ivThumb.setId(android.R.id.icon);
					ivThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
					thumbWrap.addView(ivThumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (230 * d)));

					TextView tvBadge = new TextView(parent.getContext());
					tvBadge.setId(android.R.id.text2);
					tvBadge.setTextColor(Color.WHITE);
					tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
					tvBadge.setPadding((int) (8 * d), (int) (4 * d), (int) (8 * d), (int) (6 * d));
					tvBadge.setBackground(new GradientDrawable(
						GradientDrawable.Orientation.BOTTOM_TOP,
						new int[]{Color.parseColor("#B3000000"), Color.TRANSPARENT}
					));
					thumbWrap.addView(tvBadge, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

					card.addView(thumbWrap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (230 * d)));

					TextView tvCap = new TextView(parent.getContext());
					tvCap.setId(android.R.id.text1);
					tvCap.setTextColor(Color.WHITE);
					tvCap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
					tvCap.setMaxLines(2);
					tvCap.setEllipsize(TextUtils.TruncateAt.END);
					tvCap.setPadding((int) (2 * d), (int) (6 * d), (int) (2 * d), (int) (2 * d));
					card.addView(tvCap);
					return new RecyclerView.ViewHolder(card) {};
				}

				@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
					final HashMap<String, Object> item = visibleList.get(pos);
					ImageView ivThumb = h.itemView.findViewById(android.R.id.icon);
					TextView tvCap = h.itemView.findViewById(android.R.id.text1);
					TextView tvBadge = h.itemView.findViewById(android.R.id.text2);

					String mediaUrl = safeStr(item, "media_url", "");
					String firstUrl = mediaUrl;
					if (mediaUrl.trim().startsWith("[")) {
						try {
							org.json.JSONArray arr = new org.json.JSONArray(mediaUrl.trim());
							if (arr.length() > 0) firstUrl = arr.optString(0, "");
						} catch (Exception ignored) {}
					}
					Glide.with(FliixSearchActivity.this).load(firstUrl).centerCrop().into(ivThumb);

					String cap = safeStr(item, "caption", "");
					String aName = safeStr(item, "author_name", "Pengguna");
					tvCap.setText(cap.isEmpty() ? aName : cap);
					int views = (int) parseLongSafe(item.get("views_count"));
					int likes = (int) parseLongSafe(item.get("likes_count"));
					tvBadge.setText(views + " tayangan  •  ♥ " + likes);

					h.itemView.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							Intent vi = new Intent(FliixSearchActivity.this, FliixViewerActivity.class);
							vi.putExtra("post_json", new org.json.JSONObject(item).toString());
							startActivity(vi);
						}
					});
				}

				@Override public int getItemCount() { return visibleList.size(); }
			};
			rvResults.setAdapter(vidAdapter);
			if (isDefaultBrowse && scored.size() > visibleList.size()) {
				rvResults.addOnScrollListener(new RecyclerView.OnScrollListener() {
					@Override public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
						if (dy <= 0 || isLoadingMore[0] || visibleList.size() >= scored.size()) return;
						int lastVis = glm.findLastVisibleItemPosition();
						if (lastVis >= visibleList.size() - 2) {
							isLoadingMore[0] = true;
							if (pbMore != null) pbMore.setVisibility(View.VISIBLE);
							rv.postDelayed(new Runnable() {
								@Override public void run() {
									if (isFinishing() || isDestroyed()) return;
									int start = visibleList.size();
									int nextEnd = Math.min(scored.size(), start + pageSize);
									for (int i = start; i < nextEnd; i++) visibleList.add(scored.get(i));
									vidAdapter.notifyItemRangeInserted(start, nextEnd - start);
									if (pbMore != null) pbMore.setVisibility(View.GONE);
									isLoadingMore[0] = false;
								}
							}, 350L);
						}
					}
				});
			}
		} else {
			final ArrayList<String[]> matched = new ArrayList<>();
			for (String[] u : allUsers) {
				if (q.isEmpty() || u[1].toLowerCase(Locale.US).contains(q) || u[2].toLowerCase(Locale.US).contains(q) || u[0].contains(q)) {
					matched.add(u);
					if (matched.size() >= 60) break;
				}
			}
			tvEmpty.setVisibility(matched.isEmpty() ? View.VISIBLE : View.GONE);
			tvEmpty.setText("Pengguna tidak ditemukan");
			rvResults.setLayoutManager(new LinearLayoutManager(this));
			rvResults.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
				@NonNull @Override
				public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
					LinearLayout row = new LinearLayout(parent.getContext());
					row.setOrientation(LinearLayout.HORIZONTAL);
					row.setGravity(Gravity.CENTER_VERTICAL);
					row.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
					row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

					FrameLayout avRing = new FrameLayout(parent.getContext());
					avRing.setId(android.R.id.background);
					LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (50 * d), (int) (50 * d));
					iLp.rightMargin = (int) (12 * d);
					avRing.setLayoutParams(iLp);

					ImageView iv = new ImageView(parent.getContext());
					iv.setId(android.R.id.icon);
					iv.setLayoutParams(new FrameLayout.LayoutParams((int) (44 * d), (int) (44 * d), Gravity.CENTER));
					iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
					GradientDrawable bg = new GradientDrawable();
					bg.setShape(GradientDrawable.OVAL);
					bg.setColor(Color.parseColor("#1E293B"));
					iv.setBackground(bg);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
					avRing.addView(iv);
					row.addView(avRing);

					LinearLayout col = new LinearLayout(parent.getContext());
					col.setOrientation(LinearLayout.VERTICAL);
					col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
					TextView t1 = new TextView(parent.getContext());
					t1.setId(android.R.id.text1);
					t1.setTextColor(Color.WHITE);
					t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
					t1.setTypeface(null, Typeface.BOLD);
					col.addView(t1);
					TextView t2 = new TextView(parent.getContext());
					t2.setId(android.R.id.text2);
					t2.setTextColor(Color.parseColor("#94A3B8"));
					t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
					col.addView(t2);
					row.addView(col);
					return new RecyclerView.ViewHolder(row) {};
				}

				@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
					final String[] u = matched.get(pos);
					FrameLayout avRing = h.itemView.findViewById(android.R.id.background);
					ImageView iv = h.itemView.findViewById(android.R.id.icon);
					TextView t1 = h.itemView.findViewById(android.R.id.text1);
					TextView t2 = h.itemView.findViewById(android.R.id.text2);
					t1.setText(u[1]);
					t2.setText(u[2].isEmpty() ? u[0] : ("@" + u[2]));
					if (!u[3].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(FliixSearchActivity.this, u[3], iv, R.drawable.ic_profile);
					else iv.setImageResource(R.drawable.ic_profile);
					if (avRing != null) {
						if (storyAuthorEmails.contains(u[0])) {
							GradientDrawable ring = new GradientDrawable();
							ring.setShape(GradientDrawable.OVAL);
							ring.setColor(Color.TRANSPARENT);
							ring.setStroke((int) (2 * d), Color.parseColor("#F97316"));
							avRing.setBackground(ring);
							avRing.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									Intent mi = new Intent(FliixSearchActivity.this, MainActivity.class);
									mi.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
									mi.putExtra("open_story_email", u[0]);
									startActivity(mi);
								}
							});
						} else {
							avRing.setBackground(null);
							avRing.setOnClickListener(null);
						}
					}
					h.itemView.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							Intent pi = new Intent(FliixSearchActivity.this, ProfileActivity.class);
							pi.putExtra("email", u[0]);
							startActivity(pi);
						}
					});
				}

				@Override public int getItemCount() { return matched.size(); }
			});
		}
	}

	private void openPostPlayerDialog(HashMap<String, Object> item) {
		final float d = getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.BLACK);

		String mType = safeStr(item, "media_type", "image");
		String mUrl = safeStr(item, "media_url", "");
		final com.google.android.exoplayer2.ExoPlayer[] epRef = new com.google.android.exoplayer2.ExoPlayer[]{null};

		if ("video".equals(mType) && !mUrl.isEmpty()) {
			com.google.android.exoplayer2.ExoPlayer ep = new com.google.android.exoplayer2.ExoPlayer.Builder(this)
				.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(this))
				.build();
			ep.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
			ep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(mUrl));
			ep.prepare();
			ep.play();
			epRef[0] = ep;
			activeDialogPlayer = ep;

			final com.google.android.exoplayer2.ui.AspectRatioFrameLayout af =
				new com.google.android.exoplayer2.ui.AspectRatioFrameLayout(this);
			af.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
			android.view.TextureView tv = new android.view.TextureView(this);
			tv.setKeepScreenOn(true);
			af.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			ep.setVideoTextureView(tv);
			ep.addListener(new com.google.android.exoplayer2.Player.Listener() {
				@Override public void onVideoSizeChanged(com.google.android.exoplayer2.video.VideoSize vs) {
					if (vs.width > 0 && vs.height > 0) af.setAspectRatio((float) vs.width / (float) vs.height);
				}
			});
			af.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (epRef[0] != null) {
						if (epRef[0].isPlaying()) epRef[0].pause();
						else epRef[0].play();
					}
				}
			});
			root.addView(af, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
		} else {
			String firstUrl = mUrl;
			if (mUrl.trim().startsWith("[")) {
				try {
					org.json.JSONArray arr = new org.json.JSONArray(mUrl.trim());
					if (arr.length() > 0) firstUrl = arr.optString(0, "");
				} catch (Exception ignored) {}
			}
			ImageView iv = new ImageView(this);
			iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
			Glide.with(this).load(firstUrl).into(iv);
			root.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		}

		ImageView ivBack = new ImageView(this);
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivBack.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		ivBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams((int) (44 * d), (int) (44 * d), Gravity.TOP | Gravity.START);
		bLp.topMargin = (int) (14 * d);
		bLp.leftMargin = (int) (12 * d);
		root.addView(ivBack, bLp);

		dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override public void onDismiss(android.content.DialogInterface dialog) {
				if (activeDialogPlayer == epRef[0]) activeDialogPlayer = null;
				if (epRef[0] != null) {
					try { epRef[0].stop(); epRef[0].release(); } catch (Exception ignored) {}
				}
			}
		});
		dlg.setContentView(root);
		dlg.show();
	}

	@Override
	protected void onPause() {
		super.onPause();
		if (activeDialogPlayer != null) {
			try {
				activeDialogPlayer.setPlayWhenReady(false);
				activeDialogPlayer.pause();
			} catch (Exception ignored) {}
		}
	}

	@Override
	protected void onStop() {
		super.onStop();
		if (activeDialogPlayer != null) {
			try {
				activeDialogPlayer.setPlayWhenReady(false);
				activeDialogPlayer.pause();
			} catch (Exception ignored) {}
		}
	}

	@Override
	protected void onDestroy() {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (activeDialogPlayer != null) {
			try { activeDialogPlayer.stop(); activeDialogPlayer.release(); } catch (Exception ignored) {}
			activeDialogPlayer = null;
		}
		super.onDestroy();
	}

	private String safeStr(HashMap<String, Object> m, String key, String fb) {
		if (m == null) return fb;
		Object v = m.get(key);
		return v != null ? v.toString() : fb;
	}

	private long parseLongSafe(Object o) {
		if (o == null) return 0L;
		try { return Long.parseLong(o.toString().trim()); } catch (Exception e) { return 0L; }
	}
}
