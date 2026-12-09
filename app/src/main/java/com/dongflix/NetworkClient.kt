package com.dongflix

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object NetworkClient {
    @Volatile
    private var client: OkHttpClient? = null

    @JvmStatic
    fun getInstance(): OkHttpClient {
        return client ?: synchronized(this) {
            client ?: OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
                .also { client = it }
        }
    }
}
