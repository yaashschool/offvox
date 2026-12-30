package com.yaash.offvox.models

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

/**
 * Supports zero-internet sideloading of TinyASR packs (`.tzf`, `.tzf.gz`),
 * Silero VAD (`.onnx`, `.onnx.gz`), and paragraph models (`.tpar`, `.tpar.gz`)
 * via Android's Storage Access Framework document picker.
 */
object ModelImporter {
    private const val MAX_RAW_BYTES = 150L * 1024L * 1024L
    private const val MAX_EXTRACTED_BYTES = 250L * 1024L * 1024L

    private val ALLOWED_EXTENSIONS = listOf(
        ".tzf.gz", ".tzf",
        ".onnx.gz", ".onnx",
        ".tpar.gz", ".tpar"
    )

    data class ImportResult(
        val installedFile: File,
        val kind: Kind
    )

    enum class Kind {
        ASR_PACK,
        VAD,
        PARA
    }

    fun importFromUri(context: Context, uri: Uri, targetDir: File): ImportResult {
        if (!targetDir.exists()) targetDir.mkdirs()

        val displayName = queryDisplayName(context, uri)
            ?.let { File(it).name }
            ?: throw IllegalArgumentException("Could not determine selected file name")

        val lower = displayName.lowercase()
        val matchedExt = ALLOWED_EXTENSIONS.firstOrNull { lower.endsWith(it) }
            ?: throw IllegalArgumentException(
                "Unsupported file '$displayName'. Expected .tzf, .tzf.gz, .onnx, .onnx.gz, .tpar, or .tpar.gz"
            )

        val isGzipped = matchedExt.endsWith(".gz")
        val targetName = when {
            lower.contains("silero_vad") || matchedExt.startsWith(".onnx") -> "silero_vad.onnx"
            lower.contains("tinypar") || matchedExt.startsWith(".tpar") -> "tinypar.tpar"
            isGzipped -> displayName.dropLast(3)
            else -> displayName
        }
        val safeTargetName = File(targetName).name
        val kind = when {
            safeTargetName.endsWith(".onnx", ignoreCase = true) -> Kind.VAD
            safeTargetName.endsWith(".tpar", ignoreCase = true) -> Kind.PARA
            else -> Kind.ASR_PACK
        }

        val baseDir = targetDir.canonicalFile
        val tempRaw = File(baseDir, "$safeTargetName.import.tmp").canonicalFile
        val tempOut = File(baseDir, "$safeTargetName.ready.tmp").canonicalFile
        val destination = File(baseDir, safeTargetName).canonicalFile
        require(destination.path.startsWith(baseDir.path + File.separator)) {
            "Invalid target file name"
        }

        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to open selected file")
            stream.use { input ->
                BufferedOutputStream(FileOutputStream(tempRaw), 32 * 1024).use { output ->
                    ModelDownloader.copyBounded(input, output, MAX_RAW_BYTES)
                }
            }

            require(tempRaw.length() > 1024L) { "Selected file is too small or empty" }

            if (isGzipped || hasGzipMagic(tempRaw)) {
                GZIPInputStream(BufferedInputStream(FileInputStream(tempRaw), 32 * 1024)).use { gzIn ->
                    BufferedOutputStream(FileOutputStream(tempOut), 32 * 1024).use { out ->
                        ModelDownloader.copyBounded(gzIn, out, MAX_EXTRACTED_BYTES)
                    }
                }
            } else {
                check(tempRaw.renameTo(tempOut)) { "Failed to stage imported file" }
            }

            require(tempOut.length() > 16 * 1024L) { "Imported model appears empty or corrupt" }

            if (destination.exists()) destination.delete()
            check(tempOut.renameTo(destination)) { "Failed to install $safeTargetName" }

            return ImportResult(destination, kind)
        } finally {
            tempRaw.delete()
            tempOut.delete()
        }
    }

    private fun hasGzipMagic(file: File): Boolean {
        return runCatching {
            FileInputStream(file).use { input ->
                val b0 = input.read()
                val b1 = input.read()
                b0 == 0x1f && b1 == 0x8b
            }
        }.getOrDefault(false)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
