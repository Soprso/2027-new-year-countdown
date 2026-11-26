package com.shadowstudiolabs.newyear2027.data.repository

import android.content.Context
import android.util.Log
import com.shadowstudiolabs.newyear2027.data.model.Postcard
import com.shadowstudiolabs.newyear2027.data.model.PostcardPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The asset manifest is the assets/cards directory itself. Files are sorted by
 * name (card_001.webp ... card_050.webp), which determines display order, and
 * free/locked status is derived from that order. Adding or replacing artwork
 * never requires editing Kotlin.
 */
class PostcardRepository(private val context: Context) {

    private val mutex = Mutex()
    private var cached: List<Postcard>? = null

    suspend fun getPostcards(): List<Postcard> = mutex.withLock {
        cached ?: loadFromAssets().also { cached = it }
    }

    suspend fun getPostcard(id: String): Postcard? =
        getPostcards().firstOrNull { it.id == id }

    private suspend fun loadFromAssets(): List<Postcard> = withContext(Dispatchers.IO) {
        val files = runCatching { context.assets.list("cards")?.toList().orEmpty() }
            .getOrElse {
                Log.e(TAG, "Unable to list bundled postcards", it)
                emptyList()
            }
            .filter { name -> name.matches(FILE_PATTERN) }
            .sorted()

        files.mapIndexedNotNull { index, fileName ->
            val id = fileName.removePrefix("card_").substringBeforeLast('.')
            if (PostcardPolicy.sanitizeId(id) == null) return@mapIndexedNotNull null
            val order = index + 1
            Postcard(
                id = id,
                fileName = fileName,
                order = order,
                isFree = PostcardPolicy.isFree(order)
            )
        }
    }

    private companion object {
        const val TAG = "PostcardRepository"
        val FILE_PATTERN = Regex("""card_\d{3}\.webp""", RegexOption.IGNORE_CASE)
    }
}
