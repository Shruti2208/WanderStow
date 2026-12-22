package com.shruti.wanderstow.maps

import android.content.Context
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.buffer
import org.maplibre.android.MapLibre
import org.maplibre.android.module.http.HttpRequestUtil

internal object MapNetwork {
    @Volatile
    private var downloadBudget: AtomicLong? = null

    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return

        // MapLibre's HTTP module reads the SDK's application context during initialization.
        MapLibre.getInstance(context)
        val dispatcher = Dispatcher().apply {
            maxRequests = 4
            maxRequestsPerHost = 4
        }
        val client = OkHttpClient.Builder().dispatcher(dispatcher).addInterceptor { chain ->
            val budget = downloadBudget
            val request = chain.request().newBuilder()
                .header("User-Agent", "WanderStow Android (com.shruti.wanderstow)")
                .build()
            val response = chain.proceed(request)
            val body = response.body
            if (budget == null || body == null) response
            else response.newBuilder().body(BudgetedBody(body, budget)).build()
        }.build()
        HttpRequestUtil.setOkHttpClient(client)
        initialized = true
    }

    fun startDownload(bytesRemaining: Long) {
        downloadBudget = AtomicLong(bytesRemaining)
    }

    fun endDownload() {
        downloadBudget = null
    }

    private class BudgetedBody(
        private val body: ResponseBody,
        private val budget: AtomicLong,
    ) : ResponseBody() {
        private val source = object : ForwardingSource(body.source()) {
            override fun read(sink: Buffer, byteCount: Long): Long {
                if (byteCount == 0L) return 0
                val reserved = budget.getAndUpdate { it - minOf(it, byteCount) }
                    .coerceAtMost(byteCount)
                if (reserved == 0L) {
                    throw IOException("Offline map download size limit reached")
                }
                var read = 0L
                try {
                    read = super.read(sink, reserved)
                    return read
                } finally {
                    budget.addAndGet(reserved - read.coerceAtLeast(0))
                }
            }
        }.buffer()

        override fun contentType() = body.contentType()
        override fun contentLength() = body.contentLength()
        override fun source() = source
    }
}
