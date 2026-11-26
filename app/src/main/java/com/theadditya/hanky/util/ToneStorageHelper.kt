package com.theadditya.hanky.util

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Persists user-picked audio files inside app-private storage (filesDir/tones/)
 * so background BroadcastReceivers and services never lose URI read permissions across reboots.
 */
object ToneStorageHelper {

    private const val TONES_DIR = "tones"

    private val commonAudioMimeExtensions = mapOf(
        "audio/mpeg" to "mp3",
        "audio/mp3" to "mp3",
        "audio/wav" to "wav",
        "audio/x-wav" to "wav",
        "audio/ogg" to "ogg",
        "application/ogg" to "ogg",
        "audio/mp4" to "m4a",
        "audio/aac" to "aac",
        "audio/flac" to "flac",
        "audio/opus" to "opus"
    )

    internal fun sanitizeExtension(mimeType: String?, displayName: String?): String {
        val fromName = displayName
            ?.substringAfterLast('.', "")
            ?.lowercase()
            ?.filter { it.isLetterOrDigit() }
            ?.takeIf { it in setOf("mp3", "wav", "ogg", "m4a", "aac", "flac", "opus") }
        if (fromName != null) return fromName

        val normalizedMime = mimeType?.lowercase()?.substringBefore(';')?.trim()
        val fromKnownMap = normalizedMime?.let { commonAudioMimeExtensions[it] }
        if (fromKnownMap != null) return fromKnownMap

        val fromMime = normalizedMime?.let {
            runCatching { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }.getOrNull()
        }
            ?.lowercase()
            ?.filter { it.isLetterOrDigit() }
            ?.takeIf { it.isNotBlank() }
        return fromMime ?: "audio"
    }

    fun shouldCopyUriToLocalStorage(uri: Uri, isFromDocumentPicker: Boolean): Boolean {
        if (isFromDocumentPicker) return true
        if (uri.scheme == ContentResolver.SCHEME_FILE) return false
        val authority = uri.authority ?: return true
        // Keep Android's built-in internal system media/settings URIs intact for RingtoneManager
        if (authority == "settings") return false
        if (authority == "media" && uri.path?.startsWith("/internal") == true) return false
        return true
    }

    suspend fun copyToneToAppStorage(
        context: Context,
        sourceUri: Uri,
        filePrefix: String
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(sourceUri)
            var displayName: String? = null
            runCatching {
                resolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) {
                        displayName = cursor.getString(idx)
                    }
                }
            }
            val ext = sanitizeExtension(mimeType, displayName)
            val tonesDir = File(context.filesDir, TONES_DIR).apply { mkdirs() }

            // Delete older files for this prefix
            tonesDir.listFiles()?.filter { it.name.startsWith(filePrefix) }?.forEach { it.delete() }

            val destFile = File(tonesDir, "${filePrefix}_${System.currentTimeMillis()}.$ext")
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            if (destFile.length() <= 0L) {
                destFile.delete()
                return@withContext null
            }
            Uri.fromFile(destFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearCachedTone(context: Context, filePrefix: String) {
        runCatching {
            val tonesDir = File(context.filesDir, TONES_DIR)
            tonesDir.listFiles()?.filter { it.name.startsWith(filePrefix) }?.forEach { it.delete() }
        }
    }
}
