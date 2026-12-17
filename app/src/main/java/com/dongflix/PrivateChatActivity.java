package com.dongflix;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.TimeZone;

public class PrivateChatActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String CACHE_PREFS = "dongflix_private_chat_cache";

	private String myEmail = "";
	private String peerEmail = "";

	private LinearLayout inboxContainer;
	private LinearLayout threadContainer;
	private RecyclerView rvInbox;
	private RecyclerView rvThread;
	private EditText etSearchInbox;
	private EditText etMsgInput;
	private TextView tvThreadName;
	private TextView tvThreadSub;
	private ImageView ivThreadAvatar;

	private final ArrayList<HashMap<String, Object>> allMessages = new ArrayList<>();
	private final ArrayList<HashMap<String, Object>> threadMessages = new ArrayList<>();
	private final ArrayList<String[]> allFirebaseUsers = new ArrayList<>();
	private final HashMap<String, String[]> userCache = new HashMap<>();
	private final HashSet<String> pendingProfiles = new HashSet<>();

	private final Handler pollHandler = new Handler(Looper.getMainLooper());
	private final Runnable pollRunnable = new Runnable() {
		@Override public void run() {
			if (!isFinishing() && !isDestroyed()) {
				fetchMessagesFromNetwork(false);
				pollHandler.postDelayed(this, 3500);
			}
		}
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null || fu.getEmail() == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu");
			finish();
			return;
		}
		myEmail = fu.getEmail().trim().toLowerCase(Locale.US);
		String peerExtra = getIntent().getStringExtra("peer_email");
		peerEmail = peerExtra != null ? peerExtra.trim().toLowerCase(Locale.US) : "";

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#12151C"));
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		buildUi();
		loadCachedMessages();
		loadFirebaseUsersList();
		fetchMessagesFromNetwork(true);
		pollHandler.postDelayed(pollRunnable, 3500);
	}

	@Override
	protected void onDestroy() {
		pollHandler.removeCallbacksAndMessages(null);
		super.onDestroy();
	}

	private void buildUi() {
		final float d = getResources().getDisplayMetrics().density;
		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));

		// 1. INBOX VIEW (Daftar Chat + Cari Pengguna)
		inboxContainer = new LinearLayout(this);
		inboxContainer.setOrientation(LinearLayout.VERTICAL);

		LinearLayout inboxTop = new LinearLayout(this);
		inboxTop.setOrientation(LinearLayout.HORIZONTAL);
		inboxTop.setGravity(Gravity.CENTER_VERTICAL);
		inboxTop.setBackgroundColor(Color.parseColor("#12151C"));
		inboxTop.setPadding((int) (14 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));

		ImageView ivInboxBack = new ImageView(this);
		ivInboxBack.setImageResource(R.drawable.ic_back_arrow);
		ivInboxBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivInboxBack.setPadding((int) (6 * d), (int) (6 * d), (int) (10 * d), (int) (6 * d));
		ivInboxBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		inboxTop.addView(ivInboxBack, new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));

		TextView tvInboxTitle = new TextView(this);
		tvInboxTitle.setText("Pesan Pribadi");
		tvInboxTitle.setTextColor(Color.WHITE);
		tvInboxTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvInboxTitle.setTypeface(null, Typeface.BOLD);
		inboxTop.addView(tvInboxTitle);
		inboxContainer.addView(inboxTop);

		View divInbox = new View(this);
		divInbox.setBackgroundColor(Color.parseColor("#1E222D"));
		inboxContainer.addView(divInbox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (1 * d)));

		etSearchInbox = new EditText(this);
		etSearchInbox.setHint("Cari teman atau pengguna...");
		etSearchInbox.setHintTextColor(Color.parseColor("#64748B"));
		etSearchInbox.setTextColor(Color.WHITE);
		etSearchInbox.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		etSearchInbox.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setColor(Color.parseColor("#161922"));
		sBg.setCornerRadius(14 * d);
		etSearchInbox.setBackground(sBg);
		LinearLayout.LayoutParams esLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		esLp.setMargins((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (8 * d));
		etSearchInbox.setLayoutParams(esLp);
		etSearchInbox.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderInbox(); }
			@Override public void afterTextChanged(Editable s) {}
		});
		inboxContainer.addView(etSearchInbox);

		rvInbox = new RecyclerView(this);
		rvInbox.setLayoutManager(new LinearLayoutManager(this));
		inboxContainer.addView(rvInbox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		// 2. THREAD VIEW (Chat Global-like UI, tanpa banner)
		threadContainer = new LinearLayout(this);
		threadContainer.setOrientation(LinearLayout.VERTICAL);

		LinearLayout threadTop = new LinearLayout(this);
		threadTop.setOrientation(LinearLayout.HORIZONTAL);
		threadTop.setGravity(Gravity.CENTER_VERTICAL);
		threadTop.setBackgroundColor(Color.parseColor("#12151C"));
		threadTop.setPadding((int) (12 * d), (int) (12 * d), (int) (16 * d), (int) (12 * d));

		ImageView ivThreadBack = new ImageView(this);
		ivThreadBack.setImageResource(R.drawable.ic_back_arrow);
		ivThreadBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivThreadBack.setPadding((int) (6 * d), (int) (6 * d), (int) (8 * d), (int) (6 * d));
		ivThreadBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (getIntent().hasExtra("peer_email")) {
					finish();
				} else {
					peerEmail = "";
					updateModeVisibility();
				}
			}
		});
		threadTop.addView(ivThreadBack, new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));

		ivThreadAvatar = new ImageView(this);
		int avSz = (int) (38 * d);
		LinearLayout.LayoutParams tavLp = new LinearLayout.LayoutParams(avSz, avSz);
		tavLp.leftMargin = (int) (4 * d);
		tavLp.rightMargin = (int) (10 * d);
		ivThreadAvatar.setLayoutParams(tavLp);
		ivThreadAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable avBg = new GradientDrawable();
		avBg.setShape(GradientDrawable.OVAL);
		avBg.setColor(Color.parseColor("#1E293B"));
		ivThreadAvatar.setBackground(avBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivThreadAvatar.setClipToOutline(true);
		threadTop.addView(ivThreadAvatar);

		LinearLayout nameCol = new LinearLayout(this);
		nameCol.setOrientation(LinearLayout.VERTICAL);
		nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		tvThreadName = new TextView(this);
		tvThreadName.setTextColor(Color.WHITE);
		tvThreadName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvThreadName.setTypeface(null, Typeface.BOLD);
		tvThreadName.setMaxLines(1);
		tvThreadName.setEllipsize(TextUtils.TruncateAt.END);
		nameCol.addView(tvThreadName);

		tvThreadSub = new TextView(this);
		tvThreadSub.setTextColor(Color.parseColor("#94A3B8"));
		tvThreadSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvThreadSub.setMaxLines(1);
		nameCol.addView(tvThreadSub);

		View.OnClickListener openPeerProfile = new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (!peerEmail.isEmpty()) {
					Intent pi = new Intent(PrivateChatActivity.this, ProfileActivity.class);
					pi.putExtra("email", peerEmail);
					startActivity(pi);
				}
			}
		};
		ivThreadAvatar.setOnClickListener(openPeerProfile);
		nameCol.setOnClickListener(openPeerProfile);
		threadTop.addView(nameCol);
		threadContainer.addView(threadTop);

		View divThread = new View(this);
		divThread.setBackgroundColor(Color.parseColor("#1E222D"));
		threadContainer.addView(divThread, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (1 * d)));

		rvThread = new RecyclerView(this);
		LinearLayoutManager lm = new LinearLayoutManager(this);
		lm.setStackFromEnd(true);
		rvThread.setLayoutManager(lm);
		rvThread.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
		rvThread.setClipToPadding(false);
		threadContainer.addView(rvThread, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		LinearLayout inputBar = new LinearLayout(this);
		inputBar.setOrientation(LinearLayout.HORIZONTAL);
		inputBar.setGravity(Gravity.CENTER_VERTICAL);
		inputBar.setBackgroundColor(Color.parseColor("#12151C"));
		inputBar.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (12 * d));

		etMsgInput = new EditText(this);
		etMsgInput.setHint("Tulis pesan...");
		etMsgInput.setHintTextColor(Color.parseColor("#64748B"));
		etMsgInput.setTextColor(Color.WHITE);
		etMsgInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etMsgInput.setMaxLines(4);
		etMsgInput.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (10 * d));
		GradientDrawable inBg = new GradientDrawable();
		inBg.setColor(Color.parseColor("#191D28"));
		inBg.setCornerRadius(100 * d);
		etMsgInput.setBackground(inBg);
		etMsgInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		inputBar.addView(etMsgInput);

		ImageView ivSend = new ImageView(this);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
		sLp.leftMargin = (int) (10 * d);
		ivSend.setLayoutParams(sLp);
		ivSend.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		GradientDrawable sendBg = new GradientDrawable();
		sendBg.setShape(GradientDrawable.OVAL);
		sendBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		ivSend.setBackground(sendBg);
		ivSend.setImageResource(R.drawable.ic_send);
		ivSend.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivSend.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { sendMessage(); }
		});
		inputBar.addView(ivSend);
		threadContainer.addView(inputBar);

		root.addView(inboxContainer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		root.addView(threadContainer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		setContentView(root);
		updateModeVisibility();
	}

	private void updateModeVisibility() {
		if (peerEmail.isEmpty()) {
			inboxContainer.setVisibility(View.VISIBLE);
			threadContainer.setVisibility(View.GONE);
			renderInbox();
		} else {
			inboxContainer.setVisibility(View.GONE);
			threadContainer.setVisibility(View.VISIBLE);
			updateThreadHeader();
			renderThread();
		}
	}

	private void updateThreadHeader() {
		String[] info = getCachedUser(peerEmail);
		tvThreadName.setText(info[0]);
		tvThreadSub.setText(!info[2].isEmpty() ? ("@" + info[2]) : peerEmail);
		if (!info[1].isEmpty()) Glide.with(this).load(info[1]).circleCrop().into(ivThreadAvatar);
		else ivThreadAvatar.setImageResource(R.drawable.ic_profile);
		resolveProfile(peerEmail, new Runnable() {
			@Override public void run() {
				String[] live = getCachedUser(peerEmail);
				tvThreadName.setText(live[0]);
				tvThreadSub.setText(!live[2].isEmpty() ? ("@" + live[2]) : peerEmail);
				if (!live[1].isEmpty()) Glide.with(PrivateChatActivity.this).load(live[1]).circleCrop().into(ivThreadAvatar);
			}
		});
	}

	private void sendMessage() {
		if (peerEmail.isEmpty()) return;
		final String txt = etMsgInput.getText() != null ? etMsgInput.getText().toString().trim() : "";
		if (txt.isEmpty()) return;
		etMsgInput.setText("");

		HashMap<String, Object> optMsg = new HashMap<>();
		optMsg.put("sender_email", myEmail);
		optMsg.put("receiver_email", peerEmail);
		optMsg.put("message", txt);
		optMsg.put("created_at", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(new Date()));
		allMessages.add(0, optMsg);
		renderThread();

		FeedStorageConfig.sendPrivateMessageToSupabase(myEmail, peerEmail, txt, "", new FeedStorageConfig.SupabasePostCallback() {
			@Override public void onSuccess() { fetchMessagesFromNetwork(false); }
			@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
		});
	}

	private void fetchMessagesFromNetwork(final boolean forceScroll) {
		FeedStorageConfig.fetchPrivateMessagesForUser(myEmail, new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> msgs) {
				if (isFinishing() || isDestroyed()) return;
				allMessages.clear();
				if (msgs != null) allMessages.addAll(msgs);
				saveCachedMessages();
				if (peerEmail.isEmpty()) renderInbox();
				else renderThread();
			}
			@Override public void onError(String message) {}
		});
	}

	private void loadCachedMessages() {
		SharedPreferences sp = getSharedPreferences(CACHE_PREFS, MODE_PRIVATE);
		String raw = sp.getString("msgs_" + myEmail, "");
		if (raw == null || raw.isEmpty()) return;
		try {
			JSONArray arr = new JSONArray(raw);
			allMessages.clear();
			for (int i = 0; i < arr.length(); i++) {
				JSONObject o = arr.optJSONObject(i);
				if (o == null) continue;
				HashMap<String, Object> m = new HashMap<>();
				m.put("sender_email", o.optString("sender_email", ""));
				m.put("receiver_email", o.optString("receiver_email", ""));
				m.put("message", o.optString("message", ""));
				m.put("created_at", o.optString("created_at", ""));
				allMessages.add(m);
			}
			if (peerEmail.isEmpty()) renderInbox();
			else renderThread();
		} catch (Exception ignored) {}
	}

	private void saveCachedMessages() {
		try {
			JSONArray arr = new JSONArray();
			int cap = Math.min(allMessages.size(), 100);
			for (int i = 0; i < cap; i++) {
				HashMap<String, Object> m = allMessages.get(i);
				JSONObject o = new JSONObject();
				o.put("sender_email", safeStr(m, "sender_email", ""));
				o.put("receiver_email", safeStr(m, "receiver_email", ""));
				o.put("message", safeStr(m, "message", ""));
				o.put("created_at", safeStr(m, "created_at", ""));
				arr.put(o);
			}
			getSharedPreferences(CACHE_PREFS, MODE_PRIVATE).edit().putString("msgs_" + myEmail, arr.toString()).apply();
		} catch (Exception ignored) {}
	}

	private void renderInbox() {
		if (rvInbox == null) return;
		final float d = getResources().getDisplayMetrics().density;
		String q = etSearchInbox != null && etSearchInbox.getText() != null
			? etSearchInbox.getText().toString().trim().toLowerCase(Locale.US) : "";

		final ArrayList<String[]> items = new ArrayList<>();
		if (q.isEmpty()) {
			LinkedHashMap<String, HashMap<String, Object>> convos = new LinkedHashMap<>();
			for (HashMap<String, Object> m : allMessages) {
				String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
				String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
				String peer = s.equals(myEmail) ? r : s;
				if (!peer.isEmpty() && !peer.equals(myEmail) && !convos.containsKey(peer)) {
					convos.put(peer, m);
				}
			}
			for (String peer : convos.keySet()) {
				resolveProfile(peer, new Runnable() {
					@Override public void run() { if (rvInbox.getAdapter() != null) rvInbox.getAdapter().notifyDataSetChanged(); }
				});
				String[] info = getCachedUser(peer);
				String lastMsg = safeStr(convos.get(peer), "message", "");
				items.add(new String[]{peer, info[0], lastMsg, info[1]});
			}
		} else {
			for (String[] u : allFirebaseUsers) {
				if (u[1].toLowerCase(Locale.US).contains(q) || u[2].toLowerCase(Locale.US).contains(q) || u[0].contains(q)) {
					items.add(new String[]{u[0], u[1], u[2].isEmpty() ? u[0] : ("@" + u[2]), u[3]});
					if (items.size() >= 40) break;
				}
			}
		}

		rvInbox.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout row = new LinearLayout(parent.getContext());
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setGravity(Gravity.CENTER_VERTICAL);
				row.setPadding((int) (16 * d), (int) (11 * d), (int) (16 * d), (int) (11 * d));
				row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

				ImageView iv = new ImageView(parent.getContext());
				iv.setId(android.R.id.icon);
				LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (46 * d), (int) (46 * d));
				iLp.rightMargin = (int) (12 * d);
				iv.setLayoutParams(iLp);
				iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				GradientDrawable bg = new GradientDrawable();
				bg.setShape(GradientDrawable.OVAL);
				bg.setColor(Color.parseColor("#1E293B"));
				iv.setBackground(bg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
				row.addView(iv);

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
				t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
				t2.setMaxLines(1);
				t2.setEllipsize(TextUtils.TruncateAt.END);
				col.addView(t2);
				row.addView(col);
				return new RecyclerView.ViewHolder(row) {};
			}

			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
				final String[] it = items.get(pos);
				String[] live = getCachedUser(it[0]);
				ImageView iv = holder.itemView.findViewById(android.R.id.icon);
				TextView t1 = holder.itemView.findViewById(android.R.id.text1);
				TextView t2 = holder.itemView.findViewById(android.R.id.text2);
				t1.setText(live[0]);
				t2.setText(it[2]);
				String av = !live[1].isEmpty() ? live[1] : it[3];
				if (!av.isEmpty()) Glide.with(PrivateChatActivity.this).load(av).circleCrop().into(iv);
				else iv.setImageResource(R.drawable.ic_profile);
				holder.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						peerEmail = it[0];
						updateModeVisibility();
					}
				});
			}

			@Override public int getItemCount() { return items.size(); }
		});
	}

	private void renderThread() {
		if (rvThread == null) return;
		final float d = getResources().getDisplayMetrics().density;
		threadMessages.clear();
		for (int i = allMessages.size() - 1; i >= 0; i--) {
			HashMap<String, Object> m = allMessages.get(i);
			String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
			String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
			if ((s.equals(myEmail) && r.equals(peerEmail)) || (s.equals(peerEmail) && r.equals(myEmail))) {
				threadMessages.add(m);
			}
		}

		final int accent = ThemeAccentHelper.getPrimaryColor(this);
		rvThread.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout row = new LinearLayout(parent.getContext());
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setPadding((int) (12 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
				row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

				ImageView ivAv = new ImageView(parent.getContext());
				ivAv.setId(android.R.id.icon);
				LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams((int) (30 * d), (int) (30 * d));
				avLp.rightMargin = (int) (8 * d);
				avLp.gravity = Gravity.BOTTOM;
				ivAv.setLayoutParams(avLp);
				ivAv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				GradientDrawable abg = new GradientDrawable();
				abg.setShape(GradientDrawable.OVAL);
				abg.setColor(Color.parseColor("#1E293B"));
				ivAv.setBackground(abg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivAv.setClipToOutline(true);
				row.addView(ivAv);

				LinearLayout bubbleCol = new LinearLayout(parent.getContext());
				bubbleCol.setId(android.R.id.content);
				bubbleCol.setOrientation(LinearLayout.VERTICAL);
				bubbleCol.setPadding((int) (13 * d), (int) (9 * d), (int) (13 * d), (int) (8 * d));

				TextView tvMsg = new TextView(parent.getContext());
				tvMsg.setId(android.R.id.text1);
				tvMsg.setTextColor(Color.WHITE);
				tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
				bubbleCol.addView(tvMsg);

				TextView tvTime = new TextView(parent.getContext());
				tvTime.setId(android.R.id.text2);
				tvTime.setTextColor(Color.parseColor("#B3FFFFFF"));
				tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
				LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				tLp.topMargin = (int) (3 * d);
				tLp.gravity = Gravity.END;
				tvTime.setLayoutParams(tLp);
				bubbleCol.addView(tvTime);

				row.addView(bubbleCol);
				return new RecyclerView.ViewHolder(row) {};
			}

			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
				HashMap<String, Object> m = threadMessages.get(pos);
				boolean isMine = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US).equals(myEmail);
				LinearLayout row = (LinearLayout) holder.itemView;
				row.setGravity(isMine ? Gravity.END : Gravity.START);

				ImageView ivAv = row.findViewById(android.R.id.icon);
				LinearLayout bubbleCol = row.findViewById(android.R.id.content);
				TextView tvMsg = row.findViewById(android.R.id.text1);
				TextView tvTime = row.findViewById(android.R.id.text2);

				if (isMine) {
					ivAv.setVisibility(View.GONE);
				} else {
					ivAv.setVisibility(View.VISIBLE);
					String[] peerInfo = getCachedUser(peerEmail);
					if (!peerInfo[1].isEmpty()) Glide.with(PrivateChatActivity.this).load(peerInfo[1]).circleCrop().into(ivAv);
					else ivAv.setImageResource(R.drawable.ic_profile);
				}

				GradientDrawable bg = new GradientDrawable();
				bg.setColor(isMine ? accent : Color.parseColor("#191D28"));
				bg.setCornerRadius(16 * d);
				bubbleCol.setBackground(bg);

				tvMsg.setText(safeStr(m, "message", ""));
				tvMsg.setMaxWidth((int) (265 * d));
				tvTime.setText(formatShortTime(safeStr(m, "created_at", "")));
			}

			@Override public int getItemCount() { return threadMessages.size(); }
		});
		if (!threadMessages.isEmpty()) {
			rvThread.scrollToPosition(threadMessages.size() - 1);
		}
	}

	private void loadFirebaseUsersList() {
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.limitToFirst(200)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					allFirebaseUsers.clear();
					for (DataSnapshot ch : snap.getChildren()) {
						String key = ch.getKey();
						if (key == null) continue;
						String em = key.replace(",", ".").trim().toLowerCase(Locale.US);
						if (em.equals(myEmail)) continue;
						String n = ch.child("name").getValue() != null ? ch.child("name").getValue().toString().trim() : "";
						String u = ch.child("username").getValue() != null ? ch.child("username").getValue().toString().trim() : "";
						String av = ch.child("photoURL").getValue() != null ? ch.child("photoURL").getValue().toString().trim() : "";
						if (n.isEmpty()) n = !u.isEmpty() ? u : (em.contains("@") ? em.substring(0, em.indexOf("@")) : em);
						userCache.put(em, new String[]{n, av, u});
						allFirebaseUsers.add(new String[]{em, n, u, av});
					}
					if (peerEmail.isEmpty()) renderInbox();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void resolveProfile(final String email, final Runnable onDone) {
		if (email == null || email.isEmpty()) return;
		if (userCache.containsKey(email) || pendingProfiles.contains(email)) return;
		pendingProfiles.add(email);
		String key = email.replace(".", ",");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(key)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					pendingProfiles.remove(email);
					if (snap.exists()) {
						String n = snap.child("name").getValue() != null ? snap.child("name").getValue().toString().trim() : "";
						String av = snap.child("photoURL").getValue() != null ? snap.child("photoURL").getValue().toString().trim() : "";
						String u = snap.child("username").getValue() != null ? snap.child("username").getValue().toString().trim() : "";
						if (n.isEmpty()) n = !u.isEmpty() ? u : email;
						userCache.put(email, new String[]{n, av, u});
						if (onDone != null) onDone.run();
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) { pendingProfiles.remove(email); }
			});
	}

	private String[] getCachedUser(String email) {
		String[] info = userCache.get(email);
		if (info != null) return info;
		String fb = email.contains("@") ? email.substring(0, email.indexOf("@")) : email;
		return new String[]{fb, "", ""};
	}

	private String formatShortTime(String isoUtc) {
		if (isoUtc == null || isoUtc.length() < 16) return "";
		try {
			String clean = isoUtc.substring(0, 19);
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
			sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
			Date d = sdf.parse(clean);
			if (d == null) return "";
			return new SimpleDateFormat("HH:mm", Locale.US).format(d);
		} catch (Exception e) {
			return "";
		}
	}

	private String safeStr(HashMap<String, Object> m, String key, String fb) {
		if (m == null) return fb;
		Object v = m.get(key);
		return v != null ? v.toString() : fb;
	}
}
