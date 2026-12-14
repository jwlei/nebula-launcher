package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.supernova.launcher.runLogged
import java.io.File
import java.io.InputStream

// Nebula: a font file of the user's own for labels (LabelFont.OWN). It is
// copied into the app's storage, so it stays when the picked file goes. It is
// not in backups: fonts run to megabytes, and most can't be passed on. A
// setup restored without it has the default font until one is picked.
object OwnFont {

    private const val FILE = "label_font"
    private const val NAME_FILE = "label_font_name"
    private const val MAX_BYTES = 30L * 1024 * 1024
    private const val BUFFER = 8192

    private var folder: File? = null
    @Volatile private var kept: Typeface? = null

    // As the app starts: labels ask for their font with no context at hand.
    fun install(context: Context) {
        folder = context.filesDir
    }

    private val file: File? get() = folder?.let { File(it, FILE) }?.takeIf(File::exists)

    val isSet: Boolean get() = file != null

    // The picked file's name, null with none.
    val name: String? get() = folder?.takeIf { isSet }?.let { File(it, NAME_FILE) }?.takeIf(File::exists)?.readText()

    // Null with no file, or one that can't be read any more. Every label asks.
    fun typeface(): Typeface? = kept ?: file?.let(::read).also { kept = it }

    // The fonts to pick from: this one once there is a file.
    fun offered(isSet: Boolean = this.isSet): List<LabelFont> =
        LabelFont.entries.filter { it != LabelFont.OWN || isSet }

    // False for a file that isn't a font, which leaves the one before in place.
    // Off the main thread.
    fun save(context: Context, uri: Uri): Boolean = runLogged("read font file") {
        val copied = File(context.filesDir, "$FILE.new")
        val input = context.contentResolver.openInputStream(uri) ?: return@runLogged false
        val usable = input.use { copy(it, copied, MAX_BYTES) } && read(copied) != null
        if (usable) {
            File(context.filesDir, NAME_FILE).writeText(displayName(context, uri))
            copied.renameTo(File(context.filesDir, FILE)).also { kept = null }
        } else {
            copied.delete()
            false
        }
    }.getOrDefault(false)

    fun remove() {
        file?.delete()
        kept = null
    }

    // False past the limit, with what was read of it left in the file.
    fun copy(input: InputStream, to: File, limit: Long): Boolean = to.outputStream().use { output ->
        val buffer = ByteArray(BUFFER)
        var total = 0L
        var read = input.read(buffer)
        while (read >= 0 && total + read <= limit) {
            output.write(buffer, 0, read)
            total += read
            read = input.read(buffer)
        }
        read < 0
    }

    // With Android's own for letters it doesn't have.
    private fun read(font: File): Typeface? = runCatching {
        // Null for a file that is no font; with a fallback set, the fallback.
        Typeface.Builder(font).build()?.let { Typeface.Builder(font).setFallback("sans-serif").build() }
    }.getOrNull()

    private fun displayName(context: Context, uri: Uri): String {
        val columns = arrayOf(OpenableColumns.DISPLAY_NAME)
        return context.contentResolver.query(uri, columns, null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?: uri.lastPathSegment.orEmpty()
    }
}
