package com.dongflix

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.text.TextUtils
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.app.NotificationCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.google.firebase.auth.FirebaseAuth
import eightbitlab.com.blurview.BlurView
import eightbitlab.com.blurview.RenderEffectBlur
import eightbitlab.com.blurview.RenderScriptBlur
import java.lang.ref.WeakReference

class DongflixPlayerManager private constructor() {

    companion object {
        const val CHANNEL_ID = "dongflix_playback_channel"
        const val NOTIF_ID = 7788
        const val ACTION_TOGGLE_PLAY = "com.dongflix.ACTION_TOGGLE_PLAY"
        const val ACTION_CLOSE_PLAYER = "com.dongflix.ACTION_CLOSE_PLAYER"

        @Volatile
        private var instance: DongflixPlayerManager? = null

        @JvmStatic
        @Synchronized
        fun getInstance(): DongflixPlayerManager {
            return instance ?: DongflixPlayerManager().also { instance = it }
        }

        @JvmStatic
        fun createSafeBlurView(activity: Activity, radius: Float): BlurView {
            return SafeComposeBlurView(activity).also { bv ->
                configureGlassBlur(activity, bv, radius)
            }
        }

        @JvmStatic
        fun configureGlassBlur(activity: Activity?, blurView: BlurView?, radius: Float) {
            if (activity == null || blurView == null) return
            blurView.visibility = View.VISIBLE
            blurView.setBackgroundColor(Color.parseColor("#D910131A"))
            blurView.post {
                if (activity.isFinishing || activity.isDestroyed || !blurView.isAttachedToWindow) return@post
                try {
                    var root: ViewGroup? = activity.findViewById(R.id.root_main_container)
                    if (root == null && activity.window.decorView is ViewGroup) {
                        root = activity.window.decorView as ViewGroup
                    }
                    if (root != null) {
                        val winBg = activity.window.decorView.background
                        val algo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            RenderEffectBlur()
                        } else {
                            @Suppress("DEPRECATION")
                            RenderScriptBlur(activity)
                        }
                        blurView.setupWith(root, algo)
                            .setFrameClearDrawable(winBg)
                            .setBlurRadius(radius.coerceIn(4f, 25f))
                            .setBlurEnabled(true)
                        blurView.setOverlayColor(Color.parseColor("#D910131A"))
                        blurView.setBackgroundColor(Color.TRANSPARENT)
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    private class SafeComposeBlurView(context: Context) : BlurView(context) {
        private var isDrawingSelf = false

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            post {
                if (isAttachedToWindow) {
                    try {
                        super.onSizeChanged(w, h, oldw, oldh)
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        override fun draw(canvas: Canvas) {
            if (isDrawingSelf) return
            isDrawingSelf = true
            try {
                super.draw(canvas)
            } catch (_: Throwable) {
            } finally {
                isDrawingSelf = false
            }
        }
    }

    @JvmField var sharedMediaPlayer: MediaPlayer? = null
    @JvmField var isMiniPlayerActive = false
    @JvmField var userPausedMiniPlayer = false
    private var sharedMiniTexture: TextureView? = null
    private var sharedMiniSurface: Surface? = null
    private var mediaSession: MediaSessionCompat? = null
    private var cachedNotifCover: Bitmap? = null
    private var cachedNotifCoverUrl = ""

    @JvmField var activeSlug = ""
    @JvmField var activeTitle = ""
    @JvmField var activeEpisodeLabel = ""
    @JvmField var activeCoverUrl = ""
    @JvmField var activeStreamUrl = ""
    @JvmField var activeEpisodeIndex = 0
    @JvmField var activeEpisodeList = ArrayList<HashMap<String, Any>>()

    @JvmField var cachedAllCatalogJson = ""
    @JvmField var cachedEpisodesJson = ""
    @JvmField var activeServerName = ""
    @JvmField var activeSelectedServerIndex = 0
    @JvmField var activeServerNames = ArrayList<String>()
    @JvmField var activeServerUrls = ArrayList<String>()
    @JvmField var activeQualityNames = ArrayList<String>()
    @JvmField var activeQualityUrls = ArrayList<String>()
    @JvmField var activeSelectedQualityIndex = 0
    @JvmField var activeIsAutoQuality = true

    @JvmField var isScrolledDownCompact = false

    private var isReceiverRegistered = false
    private var isAuthListenerRegistered = false
    private var appContext: Application? = null
    private var startedActivityCount = 0
    private var currentActivityRef = WeakReference<Activity?>(null)
    private var miniPlayerHostRef = WeakReference<Activity?>(null)
    private var miniPlayBtnRef = WeakReference<ImageView?>(null)
    private var keepPlayingAcrossSwitch = false
    private val lifecycleHandler = Handler(Looper.getMainLooper())
    private var pendingBackgroundPauseRunnable: Runnable? = null

    fun initWithApplication(app: Application) {
        if (appContext != null) return
        appContext = app
        createNotificationChannel(app)
        registerNotificationReceiver(app)
        registerAuthLogoutListener(app)

        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivityCount++
                pendingBackgroundPauseRunnable?.let {
                    lifecycleHandler.removeCallbacks(it)
                    pendingBackgroundPauseRunnable = null
                }
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = maxOf(0, startedActivityCount - 1)
            }

            override fun onActivityResumed(activity: Activity) {
                currentActivityRef = WeakReference(activity)
                if (FirebaseAuth.getInstance().currentUser == null) {
                    if (isMiniPlayerActive || sharedMediaPlayer != null) {
                        stopAndCloseEverything(activity)
                    }
                    return
                }
                if (activity is WatchActivity || activity is SplashActivity || activity is LoginActivity) {
                    removeMiniPlayerFromActivity(activity)
                } else if (isMiniPlayerActive && sharedMediaPlayer != null) {
                    attachMiniPlayerToActivity(activity)
                    ensureMiniPlayerPlaying(activity)
                    lifecycleHandler.postDelayed({
                        val cur = currentActivityRef.get()
                        if (cur != null && cur !is WatchActivity) {
                            ensureMiniPlayerPlaying(cur)
                        }
                    }, 220L)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

            override fun onActivityPaused(activity: Activity) {
                if (isMiniPlayerActive && sharedMediaPlayer != null && activity !is WatchActivity) {
                    try {
                        keepPlayingAcrossSwitch = sharedMediaPlayer?.isPlaying == true
                    } catch (_: Exception) {
                    }
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

            override fun onActivityDestroyed(activity: Activity) {
                if (currentActivityRef.get() === activity) {
                    currentActivityRef.clear()
                }
            }
        })
    }

    private fun registerAuthLogoutListener(app: Application) {
        if (isAuthListenerRegistered) return
        try {
            FirebaseAuth.getInstance().addAuthStateListener { firebaseAuth ->
                if (firebaseAuth.currentUser == null) {
                    val activeAct = currentActivityRef.get()
                    if (activeAct != null && !activeAct.isFinishing && !activeAct.isDestroyed) {
                        stopAndCloseEverything(activeAct)
                    } else {
                        stopAndCloseEverything(app)
                    }
                }
            }
            isAuthListenerRegistered = true
        } catch (_: Exception) {
        }
    }

    private fun createNotificationChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Pemutar Video Dongflix", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Kontrol pemutaran Dongflix"
                setShowBadge(false)
            }
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    private fun registerNotificationReceiver(ctx: Context) {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_TOGGLE_PLAY)
            addAction(ACTION_CLOSE_PLAYER)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    ACTION_TOGGLE_PLAY -> {
                        sharedMediaPlayer?.let { mp ->
                            try {
                                if (mp.isPlaying) {
                                    mp.pause()
                                    userPausedMiniPlayer = true
                                    keepPlayingAcrossSwitch = false
                                } else {
                                    mp.start()
                                    userPausedMiniPlayer = false
                                    keepPlayingAcrossSwitch = true
                                }
                                updatePlaybackNotification(context)
                            } catch (_: Exception) {
                            }
                        }
                    }
                    ACTION_CLOSE_PLAYER -> stopAndCloseEverything(context)
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            ctx.registerReceiver(receiver, filter)
        }
        isReceiverRegistered = true
    }

    fun updatePlaybackNotification(ctx: Context?) {
        if (!isMiniPlayerActive || sharedMediaPlayer == null || ctx == null) return

        val isPlaying = try {
            sharedMediaPlayer?.isPlaying == true
        } catch (_: Exception) {
            false
        }

        miniPlayBtnRef.get()?.let { miniBtn ->
            try {
                miniBtn.setImageResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play1)
                miniBtn.setColorFilter(Color.WHITE)
            } catch (_: Exception) {
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openWatchIntent = Intent(ctx, WatchActivity::class.java).apply {
            putExtra("slug", activeSlug)
            putExtra("resume_mini_player", true)
            putExtra("from_mini_player", true)
            putExtra("skip_reload", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val contentPi = PendingIntent.getActivity(ctx, 100, openWatchIntent, flags)
        val togglePi = PendingIntent.getBroadcast(
            ctx, 101, Intent(ACTION_TOGGLE_PLAY).setPackage(ctx.packageName), flags
        )
        val closePi = PendingIntent.getBroadcast(
            ctx, 102, Intent(ACTION_CLOSE_PLAYER).setPackage(ctx.packageName), flags
        )

        val subText = if (activeEpisodeLabel.isEmpty()) "Dongflix" else "Episode $activeEpisodeLabel"

        if (mediaSession == null) {
            try {
                mediaSession = MediaSessionCompat(ctx.applicationContext, "DongflixMedia").apply {
                    setCallback(object : MediaSessionCompat.Callback() {
                        override fun onPlay() {
                            sharedMediaPlayer?.let { mp ->
                                try {
                                    mp.start()
                                    userPausedMiniPlayer = false
                                    updatePlaybackNotification(appContext ?: ctx)
                                } catch (_: Throwable) {
                                }
                            }
                        }

                        override fun onPause() {
                            sharedMediaPlayer?.let { mp ->
                                try {
                                    if (mp.isPlaying) mp.pause()
                                    userPausedMiniPlayer = true
                                    updatePlaybackNotification(appContext ?: ctx)
                                } catch (_: Throwable) {
                                }
                            }
                        }
                    })
                    isActive = true
                }
            } catch (_: Throwable) {
            }
        }

        var posMs = 0L
        var durMs = 0L
        try {
            posMs = (sharedMediaPlayer?.currentPosition ?: 0).toLong()
            durMs = (sharedMediaPlayer?.duration ?: 0).toLong()
        } catch (_: Throwable) {
        }

        mediaSession?.let { session ->
            try {
                val meta = MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, activeTitle.ifEmpty { "Dongflix" })
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, subText)
                if (durMs > 0L) meta.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durMs)
                val coverBmp = cachedNotifCover
                if (coverBmp != null && !coverBmp.isRecycled) {
                    meta.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, coverBmp)
                }
                session.setMetadata(meta.build())
                session.setPlaybackState(
                    PlaybackStateCompat.Builder()
                        .setActions(
                            PlaybackStateCompat.ACTION_PLAY or
                                PlaybackStateCompat.ACTION_PAUSE or
                                PlaybackStateCompat.ACTION_PLAY_PAUSE
                        )
                        .setState(
                            if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                            posMs,
                            1.0f
                        )
                        .build()
                )
            } catch (_: Throwable) {
            }
        }

        val trimmedCover = activeCoverUrl.trim()
        if (trimmedCover.isNotEmpty() && trimmedCover != cachedNotifCoverUrl) {
            cachedNotifCoverUrl = trimmedCover
            cachedNotifCover = null
            try {
                Glide.with(ctx.applicationContext)
                    .asBitmap()
                    .load(Uri.parse(trimmedCover))
                    .into(object : CustomTarget<Bitmap>() {
                        override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                            cachedNotifCover = resource
                            if (isMiniPlayerActive && sharedMediaPlayer != null) {
                                updatePlaybackNotification(appContext ?: ctx)
                            }
                        }

                        override fun onLoadCleared(placeholder: Drawable?) {}
                    })
            } catch (_: Throwable) {
            }
        }

        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_play1)
            .setColor(Color.parseColor("#0B0C10"))
            .setContentTitle(activeTitle.ifEmpty { "Dongflix" })
            .setContentText(subText)
            .setSubText("Dongflix")
            .setContentIntent(contentPi)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isMiniPlayerActive)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(
                if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play1,
                if (isPlaying) "Jeda" else "Putar",
                togglePi
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tutup", closePi)

        cachedNotifCover?.let {
            if (!it.isRecycled) builder.setLargeIcon(it)
        }
        mediaSession?.let {
            builder.setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(it.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
        }

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIF_ID, builder.build())
    }

    fun clearCache() {
        cachedAllCatalogJson = ""
        cachedEpisodesJson = ""
        activeSlug = ""
        activeTitle = ""
        activeEpisodeLabel = ""
        activeCoverUrl = ""
        activeStreamUrl = ""
        activeEpisodeIndex = 0
        activeEpisodeList.clear()
        activeServerName = ""
        activeSelectedServerIndex = 0
        activeServerNames.clear()
        activeServerUrls.clear()
        activeQualityNames.clear()
        activeQualityUrls.clear()
        activeSelectedQualityIndex = 0
        activeIsAutoQuality = true
    }

    private fun ensureMiniPlayerPlaying(activity: Activity?) {
        if (!isMiniPlayerActive || sharedMediaPlayer == null) return
        if (!userPausedMiniPlayer) {
            try {
                if (sharedMediaPlayer?.isPlaying == false) {
                    sharedMediaPlayer?.start()
                }
            } catch (_: Throwable) {
            }
        }
        if (activity != null) updatePlaybackNotification(activity)
    }

    private fun releasePersistentMiniSurface() {
        sharedMiniTexture?.let { tex ->
            try {
                (tex.parent as? ViewGroup)?.removeView(tex)
            } catch (_: Throwable) {
            }
            sharedMiniTexture = null
        }
        sharedMiniSurface?.let { surf ->
            try {
                surf.release()
            } catch (_: Throwable) {
            }
            sharedMiniSurface = null
        }
    }

    fun stopAndCloseEverything(ctx: Context?) {
        isMiniPlayerActive = false
        isScrolledDownCompact = false
        userPausedMiniPlayer = false
        clearCache()
        sharedMediaPlayer?.let { mp ->
            try { mp.setSurface(null) } catch (_: Throwable) {}
            try {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            } catch (_: Exception) {
            }
            sharedMediaPlayer = null
        }
        releasePersistentMiniSurface()
        mediaSession?.let { ms ->
            try {
                ms.isActive = false
                ms.release()
            } catch (_: Throwable) {
            }
            mediaSession = null
        }
        cachedNotifCover = null
        cachedNotifCoverUrl = ""
        ctx?.let {
            val nm = it.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIF_ID)
        }

        val targetAct = (ctx as? Activity) ?: currentActivityRef.get()
        if (targetAct != null && !targetAct.isFinishing && !targetAct.isDestroyed) {
            removeMiniPlayerFromActivity(targetAct)
            if (targetAct is MainActivity) {
                targetAct.resetNavbarToExpanded()
            }
        }
    }

    fun removeMiniPlayerFromActivity(activity: Activity?) {
        if (activity == null) return
        val decor = activity.window.decorView as ViewGroup
        val existing = decor.findViewWithTag<View>("DONGFLIX_MINI_PLAYER")
        (existing?.parent as? ViewGroup)?.removeView(existing)
        val inlineSlot = activity.findViewById<FrameLayout>(R.id.mini_player_inline_slot)
        if (inlineSlot != null) {
            inlineSlot.removeAllViews()
            inlineSlot.visibility = View.GONE
        }
    }

    fun setCompactScrollMode(activity: Activity?, compact: Boolean) {
        if (activity == null) return
        if (!isMiniPlayerActive || sharedMediaPlayer == null) {
            isScrolledDownCompact = false
            return
        }
        isScrolledDownCompact = compact
        val decor = activity.window.decorView as ViewGroup
        val existing = decor.findViewWithTag<View>("DONGFLIX_MINI_PLAYER")
        if (existing != null) {
            val d = activity.resources.displayMetrics.density
            (existing.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                val bottomNav = activity.findViewById<View>(R.id.navbar_wrapper)
                val sideMarginPx = if (activity is MainActivity && bottomNav != null && bottomNav.paddingLeft > 0) {
                    bottomNav.paddingLeft
                } else {
                    if (activity is MainActivity) (26 * d).toInt() else (18 * d).toInt()
                }
                val targetRight = if (compact && activity is MainActivity) sideMarginPx + (74 * d).toInt() else sideMarginPx
                if (lp.rightMargin != targetRight) {
                    lp.rightMargin = targetRight
                    existing.layoutParams = lp
                }
            }
            val targetY = if (compact && activity is MainActivity) 82f * d else 0f
            existing.animate().cancel()
            existing.animate()
                .translationY(targetY)
                .setDuration(180L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun applyCenterCropMatrix(tv: TextureView?, viewW: Int, viewH: Int) {
        if (tv == null || viewW <= 0 || viewH <= 0) return
        var vidW = 16
        var vidH = 9
        sharedMediaPlayer?.let { mp ->
            try {
                val mw = mp.videoWidth
                val mh = mp.videoHeight
                if (mw > 0 && mh > 0) {
                    vidW = mw
                    vidH = mh
                }
            } catch (_: Exception) {
            }
        }

        var scaleX = 1f
        var scaleY = 1f
        val vidRatio = vidW.toFloat() / vidH.toFloat()
        val viewRatio = viewW.toFloat() / viewH.toFloat()

        if (vidRatio > viewRatio) {
            scaleX = vidRatio / viewRatio
        } else if (viewRatio > vidRatio) {
            scaleY = viewRatio / vidRatio
        }

        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        tv.setTransform(matrix)
    }

    fun openMiniPlayerImmediately(activity: Activity?) {
        if (activity == null || sharedMediaPlayer == null) return
        if (!activity.getSharedPreferences("dongflix_prefs", Context.MODE_PRIVATE).getBoolean("mini_player_enabled", true)) {
            stopAndCloseEverything(activity)
            return
        }
        isMiniPlayerActive = true
        attachMiniPlayerToActivity(activity)
        updatePlaybackNotification(activity)
    }

    private fun resumeWithoutReload(activity: Activity?) {
        if (activity == null) return
        isMiniPlayerActive = false
        isScrolledDownCompact = false
        keepPlayingAcrossSwitch = false

        sharedMediaPlayer?.let { mp ->
            try { mp.setSurface(null) } catch (_: Exception) {}
        }
        releasePersistentMiniSurface()
        mediaSession?.let { ms ->
            try {
                ms.isActive = false
                ms.release()
            } catch (_: Throwable) {
            }
            mediaSession = null
        }
        cachedNotifCover = null
        cachedNotifCoverUrl = ""

        val intent = Intent(activity, WatchActivity::class.java).apply {
            putExtra("slug", activeSlug)
            putExtra("resume_mini_player", true)
            putExtra("from_mini_player", true)
            putExtra("skip_reload", true)
            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        activity.startActivity(intent)
        activity.overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim)

        removeMiniPlayerFromActivity(activity)
        val nm = activity.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(NOTIF_ID)
    }

    private fun buildMiniPlayerPillView(activity: Activity, isInlineCompact: Boolean): View {
        val d = activity.resources.displayMetrics.density

        val glassRoot = FrameLayout(activity).apply {
            tag = "DONGFLIX_MINI_PLAYER"
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EB111318"))
                cornerRadius = 1000f
                setStroke(maxOf(1, (1 * d).toInt()), Color.parseColor("#24FFFFFF"))
            }
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, 1000f)
                }
            }
            clipToOutline = true
        }

        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val hPad = if (isInlineCompact) (8 * d).toInt() else (10 * d).toInt()
            val vPad = if (isInlineCompact) (6 * d).toInt() else (8 * d).toInt()
            setPadding(hPad, vPad, hPad, vPad)
        }
        glassRoot.addView(row)

        val thumbW = if (isInlineCompact) (46 * d).toInt() else (56 * d).toInt()
        val thumbH = (46 * d).toInt()
        val thumbCard = CardView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(thumbW, thumbH)
            radius = if (isInlineCompact) 23 * d else 12 * d
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#0B0C10"))
        }

        if (sharedMiniTexture == null) {
            val texCtx: Context = appContext ?: activity.applicationContext
            sharedMiniTexture = TextureView(texCtx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        applyCenterCropMatrix(sharedMiniTexture, if (width > 0) width else thumbW, if (height > 0) height else thumbH)
                        sharedMiniSurface?.let { try { it.release() } catch (_: Throwable) {} }
                        sharedMiniSurface = Surface(surface)
                        sharedMediaPlayer?.let { mp ->
                            try {
                                mp.setSurface(sharedMiniSurface)
                                if (!userPausedMiniPlayer && !mp.isPlaying) {
                                    mp.start()
                                }
                            } catch (_: Throwable) {
                            }
                        }
                        keepPlayingAcrossSwitch = false
                    }

                    override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) {
                        applyCenterCropMatrix(sharedMiniTexture, w, h)
                    }

                    override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean {
                        return !(isMiniPlayerActive && sharedMediaPlayer != null)
                    }

                    override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
                }
            }
        } else {
            (sharedMiniTexture?.parent as? ViewGroup)?.removeView(sharedMiniTexture)
        }

        val tex = sharedMiniTexture!!
        tex.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        thumbCard.addView(tex)
        tex.post { applyCenterCropMatrix(sharedMiniTexture, thumbW, thumbH) }
        row.addView(thumbCard)

        val infoCol = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins((10 * d).toInt(), 0, (6 * d).toInt(), 0)
            }
        }

        val tvTitle = TextView(activity).apply {
            text = activeTitle.ifEmpty { "Dongflix" }
            setTextColor(Color.WHITE)
            textSize = if (isInlineCompact) 12.5f else 14f
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        infoCol.addView(tvTitle)

        val tvSub = TextView(activity).apply {
            text = if (activeEpisodeLabel.isEmpty()) "Dongflix" else "Episode $activeEpisodeLabel"
            setTextColor(Color.parseColor("#9CA3AF"))
            textSize = if (isInlineCompact) 10.5f else 12f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        infoCol.addView(tvSub)
        row.addView(infoCol)

        val btnMiniPlay = ImageView(activity).apply {
            layoutParams = LinearLayout.LayoutParams((34 * d).toInt(), (34 * d).toInt())
            setPadding((7 * d).toInt(), (7 * d).toInt(), (7 * d).toInt(), (7 * d).toInt())
            setColorFilter(Color.WHITE)
        }
        miniPlayBtnRef = WeakReference(btnMiniPlay)
        var playingNow = !userPausedMiniPlayer
        try {
            sharedMediaPlayer?.let { mp ->
                playingNow = mp.isPlaying || !userPausedMiniPlayer
            }
        } catch (_: Exception) {
        }
        btnMiniPlay.setImageResource(if (playingNow) R.drawable.ic_pause else R.drawable.ic_play1)

        btnMiniPlay.setOnClickListener {
            sharedMediaPlayer?.let { mp ->
                try {
                    if (mp.isPlaying) {
                        mp.pause()
                        userPausedMiniPlayer = true
                        btnMiniPlay.setImageResource(R.drawable.ic_play1)
                    } else {
                        mp.start()
                        userPausedMiniPlayer = false
                        btnMiniPlay.setImageResource(R.drawable.ic_pause)
                    }
                    btnMiniPlay.setColorFilter(Color.WHITE)
                    updatePlaybackNotification(activity)
                } catch (_: Exception) {
                }
            }
        }
        row.addView(btnMiniPlay)

        if (!isInlineCompact) {
            val btnClose = ImageView(activity).apply {
                layoutParams = LinearLayout.LayoutParams((30 * d).toInt(), (30 * d).toInt()).apply {
                    leftMargin = (2 * d).toInt()
                }
                setPadding((6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt())
                setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
                setColorFilter(Color.parseColor("#CBD5E1"))
                setOnClickListener { stopAndCloseEverything(activity) }
            }
            row.addView(btnClose)
        }

        glassRoot.setOnClickListener { resumeWithoutReload(activity) }
        return glassRoot
    }

    fun attachMiniPlayerToActivity(activity: Activity?) {
        if (activity == null || activity is SplashActivity || activity is LoginActivity) return
        if (!activity.getSharedPreferences("dongflix_prefs", Context.MODE_PRIVATE).getBoolean("mini_player_enabled", true)) {
            stopAndCloseEverything(activity)
            return
        }
        if (!isMiniPlayerActive || sharedMediaPlayer == null) return
        if (FirebaseAuth.getInstance().currentUser == null) {
            stopAndCloseEverything(activity)
            return
        }

        val prevHost = miniPlayerHostRef.get()
        if (prevHost != null && prevHost !== activity && !prevHost.isFinishing && !prevHost.isDestroyed) {
            removeMiniPlayerFromActivity(prevHost)
        }
        miniPlayerHostRef = WeakReference(activity)
        val contentRoot = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val alreadyAttached = contentRoot.findViewWithTag<View>("DONGFLIX_MINI_PLAYER")
        if (alreadyAttached != null) {
            alreadyAttached.visibility = View.VISIBLE
            if (activity is MainActivity) {
                setCompactScrollMode(activity, isScrolledDownCompact)
            } else {
                alreadyAttached.translationY = 0f
            }
            updatePlaybackNotification(activity)
            return
        }
        removeMiniPlayerFromActivity(activity)
        val d = activity.resources.displayMetrics.density

        val bottomNav = activity.findViewById<View>(R.id.navbar_wrapper)
        val navCard = activity.findViewById<View>(R.id.navbar)
        val navVisible = navCard != null && navCard.visibility == View.VISIBLE

        val isMainScreen = activity is MainActivity
        if (!isMainScreen) isScrolledDownCompact = false

        val sideMarginPx = if (isMainScreen && bottomNav != null && bottomNav.paddingLeft > 0) {
            bottomNav.paddingLeft
        } else {
            if (isMainScreen) (26 * d).toInt() else (18 * d).toInt()
        }

        val bottomMarginPx = when {
            isMainScreen -> (bottomNav?.paddingBottom ?: (8 * d).toInt()) + (82 * d).toInt()
            activity is LeaderboardActivity -> (96 * d).toInt()
            else -> if (bottomNav != null && bottomNav.visibility == View.VISIBLE) (102 * d).toInt() else (24 * d).toInt()
        }

        val floatingPill = buildMiniPlayerPillView(activity, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            floatingPill.elevation = 24f
        }

        val rightMarginPx = if (isMainScreen && isScrolledDownCompact && !navVisible) {
            sideMarginPx + (74 * d).toInt()
        } else {
            sideMarginPx
        }

        val rootLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (64 * d).toInt()
        ).apply {
            gravity = Gravity.BOTTOM
            setMargins(sideMarginPx, 0, rightMarginPx, bottomMarginPx)
        }
        if (isMainScreen && isScrolledDownCompact && !navVisible) {
            floatingPill.translationY = 82f * d
        }
        contentRoot.addView(floatingPill, rootLp)
    }
}
