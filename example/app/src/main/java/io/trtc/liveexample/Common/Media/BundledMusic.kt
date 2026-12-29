package io.trtc.liveexample.Common.Media

import android.content.Context
import androidx.annotation.RawRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** MusicStore needs a filesystem path. Publish the cache file only after the copy completes. */
internal suspend fun Context.musicFilePath(@RawRes resource: Int): String? = withContext(Dispatchers.IO) {
    val file = File(cacheDir, resources.getResourceEntryName(resource) + ".wav")
    if (file.length() > 0) return@withContext file.absolutePath
    try {
        val temp = File.createTempFile("music", ".wav", cacheDir)
        try {
            resources.openRawResource(resource).use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            if (temp.renameTo(file)) file.absolutePath else null
        } finally {
            temp.delete()
        }
    } catch (_: IOException) {
        null
    }
}
