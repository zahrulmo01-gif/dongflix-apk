package com.dongflix

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.util.Locale

object DongflixNotificationHelper {
    private const val FIREBASE_DB_URL =
        "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
    private const val CHANNEL_ID = "dongflix_chat_alerts"
    private const val CHANNEL_NAME = "Notifikasi Dongflix"
    private const val DOT_VIEW_TAG = "notif_unread_dot"

    private var activeNotifRef: DatabaseReference? = null
    private var activeNotifListener: ValueEventListener? = null
    private val shownSystemNotifIds = HashSet<String>()
    private var initialSnapshotLoaded = false

    @JvmStatic
    fun attachUnreadBadgeAndSystemPush(activity: Activity?, bellContainer: FrameLayout?) {
        if (activity == null || bellContainer == null) return

        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email ?: return

        val dotView = ensureDotView(activity, bellContainer)
        val userKey = email.trim().lowercase(Locale.US).replace(".", ",")

        detachListener()
        initialSnapshotLoaded = false

        val ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("notifications")
            .child(userKey)
        activeNotifRef = ref

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (activity.isFinishing || activity.isDestroyed) return

                var hasUnread = false
                if (snapshot.exists()) {
                    for (child in snapshot.children) {
                        val key = child.key ?: ""
                        val isRead = child.child("read").getValue() == true

                        if (!isRead) {
                            hasUnread = true
                            if (initialSnapshotLoaded && key.isNotEmpty() && !shownSystemNotifIds.contains(key)) {
                                shownSystemNotifIds.add(key)
                                val actorName = child.child("actorName").getValue()?.toString() ?: "Pengguna"
                                val type = child.child("type").getValue()?.toString() ?: "mention"
                                val snippet = child.child("snippet").getValue()?.toString() ?: ""

                                val bodyText = if ("reply".equals(type, ignoreCase = true)) {
                                    "$actorName membalas di Live Chat: $snippet"
                                } else {
                                    "$actorName menyebut di Live Chat: $snippet"
                                }

                                pushPhoneNotification(activity, "Notifikasi Dongflix", bodyText, key.hashCode())
                            } else if (!initialSnapshotLoaded && key.isNotEmpty()) {
                                shownSystemNotifIds.add(key)
                            }
                        }
                    }
                }
                initialSnapshotLoaded = true
                dotView.visibility = if (hasUnread) View.VISIBLE else View.GONE
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        activeNotifListener = listener
        ref.limitToLast(40).addValueEventListener(listener)
    }

    @JvmStatic
    fun detachListener() {
        val ref = activeNotifRef
        val listener = activeNotifListener
        if (ref != null && listener != null) {
            ref.removeEventListener(listener)
        }
        activeNotifListener = null
        activeNotifRef = null
    }

    private fun ensureDotView(ctx: Context, container: FrameLayout): View {
        val existing = container.findViewWithTag<View>(DOT_VIEW_TAG)
        if (existing != null) return existing

        val d = ctx.resources.displayMetrics.density
        val dotSize = (8.5f * d).toInt()

        val dot = View(ctx).apply {
            tag = DOT_VIEW_TAG
            layoutParams = FrameLayout.LayoutParams(dotSize, dotSize, Gravity.TOP or Gravity.END).apply {
                topMargin = (7 * d).toInt()
                rightMargin = (7 * d).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#EF4444"))
                setStroke(maxOf(1, (1.2f * d).toInt()), Color.parseColor("#0B0C10"))
            }
            visibility = View.GONE
        }

        container.addView(dot)
        return dot
    }

    @JvmStatic
    fun pushPhoneNotification(context: Context?, title: String, message: String, notifId: Int) {
        if (context == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi balasan dan mention Live Chat Dongflix"
                    enableLights(true)
                    lightColor = Color.parseColor("#38BDF8")
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }

            val intent = Intent(context, NotificationActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            var flags = PendingIntent.FLAG_UPDATE_CURRENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags = flags or PendingIntent.FLAG_IMMUTABLE
            }
            val pi = PendingIntent.getActivity(context, notifId, intent, flags)

            var smallIcon = context.resources.getIdentifier("ic_notifications", "drawable", context.packageName)
            if (smallIcon <= 0) {
                smallIcon = R.drawable.ic_play1
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(smallIcon)
                .setColor(Color.parseColor("#3B82F6"))
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi)

            nm.notify(notifId, builder.build())
        } catch (_: Throwable) {
        }
    }
}
