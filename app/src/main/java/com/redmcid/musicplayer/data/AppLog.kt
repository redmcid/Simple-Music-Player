package com.redmcid.musicplayer.data

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Log di file privat aplikasi. Sesi sekarang dan sesi sebelumnya disimpan terpisah.
// Stack trace dicatat lengkap, bukan hanya beberapa baris teratas.
object AppLog {
    private const val CURRENT = "debug.log"
    private const val PREVIOUS = "debug_prev.log"
    private const val MAX_BYTES = 300_000L

    @Volatile var enabled: Boolean = true
    private var folder: File? = null
    private val format = SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT)

    fun init(context: Context) {
        if (folder == null) folder = context.filesDir
    }

    // Dipanggil saat service dibuat: sesi lama digeser ke debug_prev.log
    fun startSession() {
        val dir = folder ?: return
        synchronized(this) {
            val cur = File(dir, CURRENT)
            if (cur.exists()) {
                File(dir, PREVIOUS).delete()
                cur.renameTo(File(dir, PREVIOUS))
            }
        }
        d("AppLog", "=== sesi baru ===")
        d("AppLog", "device=${Build.MANUFACTURER} ${Build.MODEL} android=${Build.VERSION.RELEASE} sdk=${Build.VERSION.SDK_INT}")
    }

    fun d(tag: String, message: String) {
        Log.d(tag, message)
        write("D", tag, message)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        val detail = throwable?.let { "\n" + stackOf(it) } ?: ""
        write("E", tag, message + detail)
    }

    // Stack trace lengkap, termasuk penyebab (cause) di dalamnya
    private fun stackOf(t: Throwable): String {
        val sw = StringWriter()
        PrintWriter(sw).use { t.printStackTrace(it) }
        return sw.toString().trimEnd()
    }

    private fun write(level: String, tag: String, message: String) {
        if (!enabled) return
        val dir = folder ?: return
        synchronized(this) {
            val cur = File(dir, CURRENT)
            // Kalau sesi sudah terlalu besar, geser ke sesi sebelumnya dan mulai file baru
            if (cur.exists() && cur.length() > MAX_BYTES) {
                File(dir, PREVIOUS).delete()
                cur.renameTo(File(dir, PREVIOUS))
            }
            cur.appendText("${format.format(Date())} $level/$tag: $message\n")
        }
    }

    fun read(): String {
        val dir = folder ?: return "(log kosong)"
        val prev = File(dir, PREVIOUS).takeIf { it.exists() }?.readText().orEmpty()
        val cur = File(dir, CURRENT).takeIf { it.exists() }?.readText().orEmpty()
        val separator = if (prev.isNotEmpty()) "--- sesi sekarang ---\n" else ""
        return (prev + separator + cur).ifBlank { "(log kosong)" }
    }

    fun clear() {
        val dir = folder ?: return
        File(dir, CURRENT).delete()
        File(dir, PREVIOUS).delete()
    }
}
