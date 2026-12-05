package com.shadowstudiolabs.newyear2027.data.local

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.domain.wallpapers.WallpaperItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class SavedWallpaper(
    val displayName: String,
    val uri: Uri,
    val alreadyPresent: Boolean
)

/**
 * Download and share for bundled wallpapers.
 *
 * Downloads copy the original, already-decoded bytes straight into MediaStore
 * (no bitmap re-compression), so JPG/PNG/WebP quality is preserved exactly.
 * Sharing writes the same bytes to a private cache folder and exposes them
 * through a FileProvider read-only URI, so no filesystem path leaks to the
 * receiving app.
 */
object WallpaperMedia {

    private const val ALBUM = "New Year Countdown"
    private const val SHARE_DIR = "shared_wallpapers"

    suspend fun download(
        context: Context,
        item: WallpaperItem
    ): SavedWallpaper = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY
        )
        val displayName = "${item.downloadName}.${item.extension}"

        // One deterministic name per wallpaper: re-downloading never creates
        // another copy of the same image.
        queryExisting(resolver, collection, displayName)?.let { existing ->
            return@withContext SavedWallpaper(displayName, existing, alreadyPresent = true)
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, item.mimeType)
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/$ALBUM"
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(collection, values)
            ?: throw IOException("MediaStore rejected the wallpaper")

        try {
            resolver.openOutputStream(uri)?.use { output ->
                context.assets.open(item.assetPath).use { input ->
                    input.copyTo(output)
                }
            } ?: throw IOException("Unable to open MediaStore output")

            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                null,
                null
            )
            SavedWallpaper(displayName, uri, alreadyPresent = false)
        } catch (throwable: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw throwable
        }
    }

    /** Copies the wallpaper to cache and launches the native share sheet. */
    suspend fun share(context: Context, item: WallpaperItem) {
        val cached = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
            val file = File(dir, "${item.downloadName}.${item.extension}")
            context.assets.open(item.assetPath).use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            file
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cached
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(
                Intent.EXTRA_TEXT,
                "${item.title} · New Year Countdown 2027"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            send,
            context.getString(R.string.wallpaper_share_chooser)
        ).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) { context.startActivity(chooser) }
    }

    private fun queryExisting(
        resolver: android.content.ContentResolver,
        collection: Uri,
        displayName: String
    ): Uri? = runCatching {
        resolver.query(
            collection,
            arrayOf(MediaStore.Images.Media._ID),
            "${MediaStore.Images.Media.DISPLAY_NAME} = ?",
            arrayOf(displayName),
            null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val id = cursor.getLong(
                cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            )
            Uri.withAppendedPath(collection, id.toString())
        }
    }.getOrNull()
}
