package com.localmusic.player.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import java.io.File

object SongRepository {

    /** 기기의 모든 오디오 파일 (알림음·벨소리·알람 제외, 녹음 파일 포함) */
    @Suppress("DEPRECATION")
    fun load(context: Context): List<Song> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            MediaStore.Audio.Media.DATA
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.AudioColumns.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            pathColumn,
        )
        val selection = "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
            "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM} = 0"

        val songs = ArrayList<Song>()
        context.contentResolver.query(collection, projection, selection, null, null)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.DURATION)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val pathCol = c.getColumnIndexOrThrow(pathColumn)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val fileName = c.getString(nameCol) ?: continue
                val dot = fileName.lastIndexOf('.')
                val title = if (dot > 0) fileName.substring(0, dot) else fileName
                val ext = if (dot > 0) fileName.substring(dot + 1).lowercase() else ""
                songs += Song(
                    id = id,
                    title = title,
                    fileName = fileName,
                    ext = ext,
                    folder = folderOf(c.getString(pathCol)),
                    sizeBytes = c.getLong(sizeCol),
                    dateModifiedSec = c.getLong(dateCol),
                    durationMs = c.getLong(durCol),
                    mimeType = c.getString(mimeCol) ?: "",
                    uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                )
            }
        }
        return songs
    }

    private fun folderOf(raw: String?): String {
        if (raw.isNullOrEmpty()) return "/"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "/" + raw.trimEnd('/')                      // "Music/Demos/" -> "/Music/Demos"
        } else {
            val parent = File(raw).parent ?: return "/"  // 전체 경로 -> 상위 폴더
            parent.removePrefix("/storage/emulated/0").ifEmpty { "/" }
        }
    }
}
