package com.zcode.mobile

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tiny diagnostic trail for the digital-assistant (side-key) entry point.
 * Writes timestamps and launch outcomes (never conversation content) to a
 * shared Downloads file so a failed long-press can be traced without ADB.
 */
object AssistantDebug {
    private const val FILE_NAME = "z-agent-assistant-debug.log"

    fun log(context: Context, message: String) {
        runCatching {
            val app = context.applicationContext
            val resolver = app.contentResolver
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            var uri: Uri? = null
            resolver.query(
                collection,
                arrayOf(MediaStore.Downloads._ID),
                "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                arrayOf(FILE_NAME),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) uri = ContentUris.withAppendedId(collection, cursor.getLong(0))
            }
            if (uri == null) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, FILE_NAME)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/")
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                uri = resolver.insert(collection, values)
            }
            val target = uri ?: return@runCatching
            val line = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date()) + " " + message + "\n"
            val bytes = line.toByteArray(Charsets.UTF_8)
            val pfd = resolver.openFileDescriptor(target, "rw")
            if (pfd != null) {
                pfd.use {
                    FileOutputStream(it.fileDescriptor).use { out ->
                        out.channel.position(out.channel.size())
                        out.write(bytes)
                    }
                }
            } else {
                resolver.openOutputStream(target, "wa")?.use { it.write(bytes) }
            }
        }
    }
}
