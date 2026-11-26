package com.shadowstudiolabs.newyear2027.data.local

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.shadowstudiolabs.newyear2027.domain.UniqueFileName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

data class SavedPostcard(val displayName: String, val uri: Uri)

/**
 * Saves into Pictures/NewYear2027 through MediaStore. Works with scoped storage
 * on every supported version (minSdk 29) and needs no storage permission.
 */
class PostcardImageSaver(private val context: Context) {

    suspend fun save(
        cardId: String,
        personalized: Boolean,
        bitmap: Bitmap?,
        assetPath: String
    ): SavedPostcard = withContext(Dispatchers.IO) {
        val prefix = if (personalized) {
            "NewYear2027_Personalized_$cardId"
        } else {
            "NewYear2027_$cardId"
        }
        val existing = queryExistingNames(prefix)
        val displayName = UniqueFileName.generate(prefix, "webp", existing)

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, MIME_TYPE)
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/NewYear2027"
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val collection = MediaStore.Images.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY
        )
        val uri = resolver.insert(collection, values)
            ?: throw IOException("MediaStore rejected the new image")

        try {
            resolver.openOutputStream(uri)?.use { output ->
                if (bitmap != null) {
                    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    if (!bitmap.compress(format, WEBP_QUALITY, output)) {
                        throw IOException("Bitmap compression failed")
                    }
                } else {
                    context.assets.open(assetPath).use { input -> input.copyTo(output) }
                }
            } ?: throw IOException("Unable to open MediaStore output stream")

            val publish = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, publish, null, null)
            SavedPostcard(displayName = displayName, uri = uri)
        } catch (throwable: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw throwable
        }
    }

    private fun queryExistingNames(prefix: String): Set<String> {
        val collection = MediaStore.Images.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY
        )
        val names = mutableSetOf<String>()
        runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.Images.Media.DISPLAY_NAME),
                "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
                arrayOf("$prefix%"),
                null
            )?.use { cursor ->
                val index = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    cursor.getString(index)?.let(names::add)
                }
            }
        }
        return names
    }

    private companion object {
        const val MIME_TYPE = "image/webp"
        const val WEBP_QUALITY = 95
    }
}
