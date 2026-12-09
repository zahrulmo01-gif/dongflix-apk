package com.dongflix

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Process
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class DongflixApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        installGlobalCrashHandler()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .allowHardware(false)
            .crossfade(true)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    private fun installGlobalCrashHandler() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                val pw = PrintWriter(sw)
                if (throwable != null) {
                    throwable.printStackTrace(pw)
                } else {
                    pw.println("Unknown uncaught exception on thread: ${thread?.name ?: "unknown"}")
                }
                pw.flush()

                val intent = Intent(this@DongflixApp, CrashLogActivity::class.java).apply {
                    putExtra(CrashLogActivity.EXTRA_CRASH_LOG, sw.toString())
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                }
                startActivity(intent)
            } catch (_: Throwable) {
                if (previousHandler != null && throwable != null) {
                    previousHandler.uncaughtException(thread, throwable)
                    return@setDefaultUncaughtExceptionHandler
                }
            }

            try {
                Thread.sleep(300)
            } catch (_: InterruptedException) {
            }

            Process.killProcess(Process.myPid())
            exitProcess(10)
        }
    }
}
