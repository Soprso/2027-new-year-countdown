package com.shadowstudiolabs.newyear2027.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Small, dependency-free asset image loader for the bento grid.
 *
 * - Decodes off the main thread with inSampleSize, so full-resolution cards are
 *   never inflated for thumbnails.
 * - Caches only appropriately sized thumbnails in a byte-bounded LruCache.
 * - Reuses a cached bitmap when the same card scrolls back into view.
 */
object AssetImageLoader {

    private const val MIN_CACHE_BYTES = 12L * 1024L * 1024L
    private const val MAX_CACHE_BYTES = 40L * 1024L * 1024L

    private val cacheBytes: Long = (Runtime.getRuntime().maxMemory() / 8L)
        .coerceIn(MIN_CACHE_BYTES, MAX_CACHE_BYTES)

    private val cache = object : LruCache<String, Bitmap>(cacheBytes.toInt()) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    private val lock = Any()

    suspend fun loadThumbnail(
        context: Context,
        assetPath: String,
        targetWidthPx: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val bucket = bucketFor(targetWidthPx)
        val key = "$assetPath@$bucket"
        synchronized(lock) { cache.get(key) }?.let { return@withContext it }

        val decoded = decode(context, assetPath, bucket) ?: return@withContext null
        synchronized(lock) {
            val existing = cache.get(key)
            if (existing != null) {
                decoded.recycle()
                existing
            } else {
                cache.put(key, decoded)
                decoded
            }
        }
    }

    /** Decodes a bounded-size source for the live editor preview. Not globally cached. */
    suspend fun loadForEditing(
        context: Context,
        assetPath: String,
        maxDimensionPx: Int = 1440
    ): Bitmap? = withContext(Dispatchers.IO) {
        decode(context, assetPath, maxDimensionPx)
    }

    /** Full-resolution decode for the downloaded file. */
    suspend fun loadFull(context: Context, assetPath: String): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(
                        stream,
                        null,
                        BitmapFactory.Options().apply {
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                    )
                }
            }.getOrNull()
        }

    fun trimMemory() {
        synchronized(lock) { cache.evictAll() }
    }

    private fun decode(context: Context, assetPath: String, targetWidthPx: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= targetWidthPx) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        }.getOrNull()
    }

    private fun bucketFor(targetWidthPx: Int): Int = when {
        targetWidthPx <= 320 -> 320
        targetWidthPx <= 512 -> 512
        targetWidthPx <= 768 -> 768
        targetWidthPx <= 1080 -> 1080
        else -> 1440
    }
}
