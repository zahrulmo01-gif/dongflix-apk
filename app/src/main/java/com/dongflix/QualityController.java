package com.dongflix;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.util.List;

/**
 * Logika kualitas independen dari library player (ExoPlayer/Media3/VideoView).
 *
 * 1) initialIndex()  -> pilih kualitas AWAL sesuai kecepatan jaringan (bukan selalu tertinggi)
 * 2) StallWatcher    -> turunkan kualitas otomatis kalau buffering lama / berulang
 * 3) fallbackFromAuto() -> kalau HLS "Auto" error, pindah ke MP4 yang sesuai sinyal
 *
 * Catatan: "Auto" (HLS) sudah adaptif oleh player sendiri. Kualitas MP4 per-resolusi
 * adalah URL terpisah, jadi penurunan harus dilakukan manual lewat StallWatcher.
 */
public class QualityController {

	public interface OnDowngrade {
		void onDowngrade(int newIndex, String newLabel);
	}

	public static final String AUTO = "Auto";

	// ---------------------------------------------------------------
	// Estimasi kecepatan
	// ---------------------------------------------------------------

	/** Estimasi kasar kbps dari sistem. Kalau punya ukuran nyata (mis. BandwidthMeter), pakai itu. */
	public static int estimateKbps(Context ctx) {
		try {
			if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return 1000;
			ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
			if (cm == null) return 1000;
			Network n = cm.getActiveNetwork();
			if (n == null) return 500;
			NetworkCapabilities nc = cm.getNetworkCapabilities(n);
			if (nc == null) return 500;
			int kbps = nc.getLinkDownstreamBandwidthKbps();
			if (kbps <= 0) return 1500;
			// angka sistem di seluler sering terlalu optimis
			if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) kbps = (int) (kbps * 0.5);
			return kbps;
		} catch (Exception e) {
			return 1000;
		}
	}

	/** Batas bitrate (bps) untuk dipasang ke player pada mode Auto supaya tidak mulai terlalu tinggi. */
	public static int autoMaxBitrateBps(Context ctx, int measuredKbps) {
		int kbps = measuredKbps > 0 ? measuredKbps : estimateKbps(ctx);
		return (int) (kbps * 0.7 * 1000);
	}

	// ---------------------------------------------------------------
	// Pilih kualitas awal
	// ---------------------------------------------------------------

	private static int qualityValue(String label) {
		try {
			return Integer.parseInt(label.replace("p", ""));
		} catch (Exception e) {
			return 0;
		}
	}

	/** Perkiraan kebutuhan bitrate (kbps) per resolusi untuk MP4 progresif. */
	private static int needKbps(String label) {
		int p = qualityValue(label);
		if (p >= 2160) return 18000;
		if (p >= 1440) return 9000;
		if (p >= 1080) return 5000;
		if (p >= 720) return 2800;
		if (p >= 480) return 1400;
		if (p >= 360) return 900;
		if (p >= 240) return 500;
		return 300;
	}

	/**
	 * @param measuredKbps kecepatan terukur (<=0 untuk memakai estimasi sistem)
	 * Jika ada "Auto" (HLS), itu yang dipilih; ABR player yang mengatur kualitas.
	 */
	public static int initialIndex(Context ctx, List<String> names, int measuredKbps) {
		int auto = names.indexOf(AUTO);
		if (auto >= 0) return auto;
		return bestProgressiveIndex(ctx, names, measuredKbps);
	}

	/** Pilih MP4 tertinggi yang muat di ~60% bandwidth; kalau tidak ada yang muat, yang terendah. */
	public static int bestProgressiveIndex(Context ctx, List<String> names, int measuredKbps) {
		int bw = measuredKbps > 0 ? measuredKbps : estimateKbps(ctx);
		int budget = (int) (bw * 0.6);

		int best = -1;
		int bestVal = -1;
		int lowest = -1;
		int lowestVal = Integer.MAX_VALUE;

		for (int i = 0; i < names.size(); i++) {
			String label = names.get(i);
			if (AUTO.equals(label)) continue;
			int val = qualityValue(label);
			if (val < lowestVal) { lowestVal = val; lowest = i; }
			if (needKbps(label) <= budget && val > bestVal) { bestVal = val; best = i; }
		}
		if (best >= 0) return best;
		return lowest >= 0 ? lowest : 0;
	}

	/** Dipanggil saat stream "Auto" (HLS) error: pindah ke MP4 yang sesuai sinyal. -1 kalau tidak ada. */
	public static int fallbackFromAuto(Context ctx, List<String> names, int measuredKbps) {
		boolean hasProgressive = false;
		for (String n : names) if (!AUTO.equals(n)) { hasProgressive = true; break; }
		if (!hasProgressive) return -1;
		return bestProgressiveIndex(ctx, names, measuredKbps);
	}

	/** Indeks satu tingkat di bawah kualitas sekarang (hanya MP4). -1 kalau sudah terendah / Auto. */
	public static int lowerIndex(List<String> names, int current) {
		if (current < 0 || current >= names.size()) return -1;
		if (AUTO.equals(names.get(current))) return -1;
		int curVal = qualityValue(names.get(current));
		int best = -1;
		int bestVal = -1;
		for (int i = 0; i < names.size(); i++) {
			if (AUTO.equals(names.get(i))) continue;
			int val = qualityValue(names.get(i));
			if (val < curVal && val > bestVal) { bestVal = val; best = i; }
		}
		return best;
	}

	// ---------------------------------------------------------------
	// Penurun kualitas otomatis
	// ---------------------------------------------------------------

	public static class StallWatcher {
		private static final long LONG_STALL_MS = 5000;     // buffering > 5 detik
		private static final long WINDOW_MS = 40000;        // jendela hitung stall berulang
		private static final int MAX_STALLS_IN_WINDOW = 2;  // 2 stall dalam jendela -> turun

		private final Handler handler = new Handler(Looper.getMainLooper());
		private final List<String> names;
		private final OnDowngrade callback;
		private int current;
		private int stallCount = 0;
		private long windowStart = 0;

		private final Runnable longStall = new Runnable() {
			@Override
			public void run() {
				downgrade();
			}
		};

		public StallWatcher(List<String> names, int currentIndex, OnDowngrade callback) {
			this.names = names;
			this.current = currentIndex;
			this.callback = callback;
		}

		public void setCurrent(int index) {
			this.current = index;
			this.stallCount = 0;
			this.windowStart = SystemClock.elapsedRealtime();
		}

		/**
		 * Panggil saat player masuk STATE_BUFFERING.
		 * @param isInitial true untuk buffering awal sebelum video pertama kali jalan
		 */
		public void onBufferingStart(boolean isInitial) {
			handler.removeCallbacks(longStall);
			if (!isInitial) {
				long now = SystemClock.elapsedRealtime();
				if (now - windowStart > WINDOW_MS) {
					windowStart = now;
					stallCount = 0;
				}
				stallCount++;
				if (stallCount >= MAX_STALLS_IN_WINDOW) {
					downgrade();
					return;
				}
			}
			handler.postDelayed(longStall, LONG_STALL_MS);
		}

		/** Panggil saat buffering selesai (STATE_READY / playing). */
		public void onBufferingEnd() {
			handler.removeCallbacks(longStall);
		}

		public void release() {
			handler.removeCallbacks(longStall);
		}

		private void downgrade() {
			int next = lowerIndex(names, current);
			if (next < 0 || next == current) return;
			current = next;
			stallCount = 0;
			windowStart = SystemClock.elapsedRealtime();
			callback.onDowngrade(next, names.get(next));
		}
	}

	/*
	 * ===================== CONTOH PEMASANGAN (Media3/ExoPlayer) =====================
	 *
	 * // di onSuccess(names, urls, referer, cookie):
	 * int start = QualityController.initialIndex(this, names, 0);
	 * play(urls.get(start), referer, cookie);
	 *
	 * final StallWatcher watcher = new StallWatcher(names, start, new QualityController.OnDowngrade() {
	 *     public void onDowngrade(int i, String label) {
	 *         long pos = player.getCurrentPosition();
	 *         player.setMediaItem(MediaItem.fromUri(urls.get(i)), pos);
	 *         player.prepare();
	 *         player.play();
	 *         // update teks kualitas di UI
	 *     }
	 * });
	 *
	 * player.addListener(new Player.Listener() {
	 *     boolean started = false;
	 *     public void onPlaybackStateChanged(int state) {
	 *         if (state == Player.STATE_BUFFERING) watcher.onBufferingStart(!started);
	 *         else {
	 *             if (state == Player.STATE_READY) started = true;
	 *             watcher.onBufferingEnd();
	 *         }
	 *     }
	 *     public void onPlayerError(PlaybackException e) {
	 *         // 1) kalau sedang Auto (HLS): int i = fallbackFromAuto(ctx, names, 0); lalu putar MP4 i
	 *         // 2) kalau MP4 gagal: ekstrak ulang SEKALI (URL OK.ru terikat IP & kedaluwarsa),
	 *         //    lalu lanjutkan dari posisi terakhir
	 *     }
	 * });
	 *
	 * // Header wajib untuk semua request media (manifest + segmen):
	 * Map<String,String> h = new HashMap<>();
	 * h.put("Referer", referer);
	 * h.put("Origin", origin);            // mis. https://geo.dailymotion.com
	 * if (!cookie.isEmpty()) h.put("Cookie", cookie);
	 * new DefaultHttpDataSource.Factory().setUserAgent(UA).setDefaultRequestProperties(h);
	 *
	 * // Mode Auto: batasi bitrate awal sesuai sinyal
	 * player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
	 *     .setMaxVideoBitrate(QualityController.autoMaxBitrateBps(ctx, 0)).build());
	 */
}
