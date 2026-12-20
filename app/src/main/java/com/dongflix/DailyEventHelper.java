package com.dongflix;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Tracks and claims Daily Event missions in Firebase RTDB under users/<userKey>/dailyEvents/<yyyy-MM-dd>.
 */
public final class DailyEventHelper {

	public static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	public static final String MISSION_UPLOAD_VIDEO = "uploadVideo";
	public static final String MISSION_COMMENT_DONGHUA = "commentDonghua";
	public static final String MISSION_WATCH_DONGHUA = "watchDonghua";
	public static final String MISSION_SHARE_APP = "shareApp";

	public static final long REWARD_UPLOAD_VIDEO = 1000L;
	public static final long REWARD_COMMENT_DONGHUA = 500L;
	public static final long REWARD_WATCH_DONGHUA = 1000L;
	public static final long REWARD_SHARE_APP = 1000L;

	public static final int TARGET_WATCH_DONGHUA = 3;

	public interface ClaimCallback {
		void onResult(boolean success, String message, long newTotalExp);
	}

	private DailyEventHelper() {
	}

	public static String getTodayDate() {
		return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
	}

	public static String getCurrentUserKey() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || user.getEmail() == null) return "";
		String email = user.getEmail().trim().toLowerCase(Locale.US);
		if (email.isEmpty()) return "";
		return email.replace(".", ",");
	}

	private static DatabaseReference getTodayEventRef(String userKey) {
		return FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.child(userKey)
			.child("dailyEvents")
			.child(getTodayDate());
	}

	public static void recordVideoUpload() {
		String uKey = getCurrentUserKey();
		if (uKey.isEmpty()) return;
		getTodayEventRef(uKey).child(MISSION_UPLOAD_VIDEO).setValue(true);
	}

	public static void recordDonghuaComment() {
		String uKey = getCurrentUserKey();
		if (uKey.isEmpty()) return;
		getTodayEventRef(uKey).child(MISSION_COMMENT_DONGHUA).setValue(true);
	}

	public static void recordDonghuaWatch(String slug) {
		String uKey = getCurrentUserKey();
		if (uKey.isEmpty() || slug == null) return;
		String clean = slug.trim().toLowerCase(Locale.US).replaceAll("[.#$\\[\\]/]", "_");
		if (clean.isEmpty()) return;
		getTodayEventRef(uKey).child("watchDonghuaSlugs").child(clean).setValue(true);
	}

	public static void recordShareApp() {
		String uKey = getCurrentUserKey();
		if (uKey.isEmpty()) return;
		getTodayEventRef(uKey).child(MISSION_SHARE_APP).setValue(true);
	}

	public static void claimMission(
		@Nullable final Context ctx,
		@NonNull final String missionKey,
		final long expReward,
		@Nullable final ClaimCallback callback
	) {
		final String uKey = getCurrentUserKey();
		if (uKey.isEmpty()) {
			if (callback != null) callback.onResult(false, "Silakan masuk akun terlebih dahulu", 0L);
			return;
		}
		final String today = getTodayDate();
		final DatabaseReference userRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.child(uKey);

		userRef.runTransaction(new Transaction.Handler() {
			@NonNull
			@Override
			public Transaction.Result doTransaction(@NonNull MutableData currentData) {
				MutableData dayNode = currentData.child("dailyEvents").child(today);
				Boolean claimed = dayNode.child(missionKey + "Claimed").getValue(Boolean.class);
				if (Boolean.TRUE.equals(claimed)) {
					return Transaction.abort();
				}

				boolean completed;
				if (MISSION_WATCH_DONGHUA.equals(missionKey)) {
					long count = dayNode.child("watchDonghuaSlugs").getChildrenCount();
					completed = count >= TARGET_WATCH_DONGHUA;
				} else {
					Boolean flag = dayNode.child(missionKey).getValue(Boolean.class);
					completed = Boolean.TRUE.equals(flag);
				}

				if (!completed) {
					return Transaction.abort();
				}

				dayNode.child(missionKey + "Claimed").setValue(true);

				long curExp = parseLongSafe(currentData.child("exp").getValue());
				long updatedExp = curExp + expReward;
				currentData.child("exp").setValue(updatedExp);

				Object dObj = currentData.child("expTodayDate").getValue();
				String savedDate = dObj != null ? dObj.toString() : "";
				long curToday = today.equals(savedDate) ? parseLongSafe(currentData.child("expToday").getValue()) : 0L;
				currentData.child("expTodayDate").setValue(today);
				currentData.child("expToday").setValue(curToday + expReward);

				return Transaction.success(currentData);
			}

			@Override
			public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot snapshot) {
				if (callback == null) return;
				if (error != null) {
					callback.onResult(false, "Gagal mengklaim: " + error.getMessage(), 0L);
				} else if (!committed) {
					callback.onResult(false, "Misi belum selesai atau sudah diklaim hari ini", 0L);
				} else {
					long totalExp = snapshot != null ? parseLongSafe(snapshot.child("exp").getValue()) : 0L;
					FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("users_public").child(uKey).child("exp").setValue(totalExp);
					callback.onResult(true, "Berhasil klaim +" + expReward + " EXP!", totalExp);
				}
			}
		});
	}

	public static long parseLongSafe(Object val) {
		if (val == null) return 0L;
		if (val instanceof Number) return ((Number) val).longValue();
		try {
			return Long.parseLong(val.toString().trim());
		} catch (Exception e) {
			return 0L;
		}
	}
}
