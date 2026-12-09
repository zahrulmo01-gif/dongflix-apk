package com.dongflix

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

object QualityController {

    fun interface OnDowngrade {
        fun onDowngrade(newIndex: Int, newLabel: String)
    }

    const val AUTO = "Auto"

    @JvmStatic
    fun estimateKbps(ctx: Context): Int {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return 1000
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return 1000
            val n = cm.activeNetwork ?: return 500
            val nc = cm.getNetworkCapabilities(n) ?: return 500
            var kbps = nc.linkDownstreamBandwidthKbps
            if (kbps <= 0) return 1500
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) kbps = (kbps * 0.5).toInt()
            kbps
        } catch (_: Exception) {
            1000
        }
    }

    @JvmStatic
    fun autoMaxBitrateBps(ctx: Context, measuredKbps: Int): Int {
        val kbps = if (measuredKbps > 0) measuredKbps else estimateKbps(ctx)
        return (kbps * 0.7 * 1000).toInt()
    }

    private fun qualityValue(label: String): Int {
        return try {
            label.replace("p", "").toInt()
        } catch (_: Exception) {
            0
        }
    }

    private fun needKbps(label: String): Int {
        val p = qualityValue(label)
        return when {
            p >= 2160 -> 18000
            p >= 1440 -> 9000
            p >= 1080 -> 5000
            p >= 720 -> 2800
            p >= 480 -> 1400
            p >= 360 -> 900
            p >= 240 -> 500
            else -> 300
        }
    }

    @JvmStatic
    fun initialIndex(ctx: Context, names: List<String>, measuredKbps: Int): Int {
        val auto = names.indexOf(AUTO)
        if (auto >= 0) return auto
        return bestProgressiveIndex(ctx, names, measuredKbps)
    }

    @JvmStatic
    fun bestProgressiveIndex(ctx: Context, names: List<String>, measuredKbps: Int): Int {
        val bw = if (measuredKbps > 0) measuredKbps else estimateKbps(ctx)
        val budget = (bw * 0.6).toInt()

        var best = -1
        var bestVal = -1
        var lowest = -1
        var lowestVal = Int.MAX_VALUE

        for (i in names.indices) {
            val label = names[i]
            if (AUTO == label) continue
            val valNum = qualityValue(label)
            if (valNum < lowestVal) {
                lowestVal = valNum
                lowest = i
            }
            if (needKbps(label) <= budget && valNum > bestVal) {
                bestVal = valNum
                best = i
            }
        }
        if (best >= 0) return best
        return if (lowest >= 0) lowest else 0
    }

    @JvmStatic
    fun fallbackFromAuto(ctx: Context, names: List<String>, measuredKbps: Int): Int {
        val hasProgressive = names.any { AUTO != it }
        if (!hasProgressive) return -1
        return bestProgressiveIndex(ctx, names, measuredKbps)
    }

    @JvmStatic
    fun lowerIndex(names: List<String>, current: Int): Int {
        if (current < 0 || current >= names.size) return -1
        if (AUTO == names[current]) return -1
        val curVal = qualityValue(names[current])
        var best = -1
        var bestVal = -1
        for (i in names.indices) {
            if (AUTO == names[i]) continue
            val valNum = qualityValue(names[i])
            if (valNum < curVal && valNum > bestVal) {
                bestVal = valNum
                best = i
            }
        }
        return best
    }

    class StallWatcher(
        private val names: List<String>,
        private var current: Int,
        private val callback: OnDowngrade
    ) {
        companion object {
            private const val LONG_STALL_MS = 5000L
            private const val WINDOW_MS = 40000L
            private const val MAX_STALLS_IN_WINDOW = 2
        }

        private val handler = Handler(Looper.getMainLooper())
        private var stallCount = 0
        private var windowStart = 0L

        private val longStall = Runnable { downgrade() }

        fun setCurrent(index: Int) {
            current = index
            stallCount = 0
            windowStart = SystemClock.elapsedRealtime()
        }

        fun onBufferingStart(isInitial: Boolean) {
            handler.removeCallbacks(longStall)
            if (!isInitial) {
                val now = SystemClock.elapsedRealtime()
                if (now - windowStart > WINDOW_MS) {
                    windowStart = now
                    stallCount = 0
                }
                stallCount++
                if (stallCount >= MAX_STALLS_IN_WINDOW) {
                    downgrade()
                    return
                }
            }
            handler.postDelayed(longStall, LONG_STALL_MS)
        }

        fun onBufferingEnd() {
            handler.removeCallbacks(longStall)
        }

        fun release() {
            handler.removeCallbacks(longStall)
        }

        private fun downgrade() {
            val next = lowerIndex(names, current)
            if (next < 0 || next == current) return
            current = next
            stallCount = 0
            windowStart = SystemClock.elapsedRealtime()
            callback.onDowngrade(next, names[next])
        }
    }
}
