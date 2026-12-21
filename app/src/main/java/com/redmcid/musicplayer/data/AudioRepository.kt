package com.redmcid.musicplayer.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: Uri,
    val artworkUri: Uri
)

// Hanya membaca WebA (.weba) dari MediaStore audio, di folder Music dan subfolder-nya
class AudioRepository(private val context: Context) {

    fun loadSongs(): List<Song> {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }

        val isNewApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val musicPrefix = if (isNewApi) "" else "${musicDirectoryPath()}/"

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION
        ).apply { if (!isNewApi) add(MediaStore.Audio.Media.DATA) }.toTypedArray()

        // Android 10 ke atas: filter folder langsung di query (termasuk subfolder).
        // Android 8 dan 9: filter folder dilakukan di Kotlin dari path file.
        val selection: String
        val args: Array<String>
        if (isNewApi) {
            selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND " +
                "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            args = arrayOf("Music/%", "%.weba")
        } else {
            selection = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            args = arrayOf("%.weba")
        }

        val songs = mutableListOf<Song>()
        context.contentResolver.query(
            collection,
            projection,
            selection,
            args,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = if (isNewApi) -1 else cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

            while (cursor.moveToNext()) {
                if (!isNewApi) {
                    val path = cursor.getString(dataCol)
                    if (path == null || !path.startsWith(musicPrefix, ignoreCase = true)) continue
                }

                val id = cursor.getLong(idCol)
                songs += Song(
                    id = id,
                    title = cursor.getString(titleCol).orEmpty(),
                    artist = cursor.getString(artistCol).orEmpty(),
                    album = cursor.getString(albumCol).orEmpty(),
                    duration = cursor.getLong(durationCol),
                    uri = ContentUris.withAppendedId(collection, id),
                    artworkUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        cursor.getLong(albumIdCol)
                    )
                )
            }
        }
        return songs
    }

    @Suppress("DEPRECATION")
    private fun musicDirectoryPath(): String =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC).absolutePath
}
