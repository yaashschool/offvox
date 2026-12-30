package com.yaash.offvox.models

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

enum class DownloadStage {
    DOWNLOADING,
    VERIFYING,
    EXTRACTING,
    DONE
}

data class DownloadProgress(
    val stage: DownloadStage,
    val bytesRead: Long,
    val totalBytes: Long
) {
    val percent: Int
        get() = if (totalBytes > 0) ((bytesRead * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
}

/**
 * Downloads TinyASR model files over HTTPS only when initiated by the user,
 * verifies the SHA-256 checksum of the compressed archive, decompresses `.gz`,
 * and installs atomically into app-private storage.
 */
object ModelDownloader {
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_REDIRECTS = 6
    private const val MAX_COMPRESSED_BYTES = 150L * 1024L * 1024L
    private const val MAX_EXTRACTED_BYTES = 250L * 1024L * 1024L

    fun downloadAndInstall(
        url: String,
        expectedSha256: String,
        expectedSizeBytes: Long,
        targetDir: File,
        installedName: String,
        onProgress: (DownloadProgress) -> Unit
    ): File {
        require(expectedSha256.length == 64 && expectedSha256.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            "A valid pinned SHA-256 checksum is required"
        }
        requireHttps(url)
        if (!targetDir.exists()) targetDir.mkdirs()
        val safeName = File(installedName).name
        val gzTemp = safeChild(targetDir, "$safeName.download.tmp")
        val extractedTemp = safeChild(targetDir, "$safeName.extract.tmp")
        val destination = safeChild(targetDir, safeName)

        try {
            // 1. Download over HTTPS while hashing with SHA-256
            val digest = MessageDigest.getInstance("SHA-256")
            var currentUrl = url
            var connection: HttpURLConnection? = null
            var redirects = 0
            while (true) {
                requireHttps(currentUrl)
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "OffVox-Android/0.1")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    require(!location.isNullOrBlank() && redirects < MAX_REDIRECTS) {
                        "Too many redirects or missing Location header"
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    requireHttps(currentUrl)
                    redirects++
                    continue
                }
                require(code in 200..299) { "HTTP error $code while downloading $safeName" }
                connection = conn
                break
            }

            try {
                val total = connection!!.contentLengthLong.takeIf { it > 0 } ?: expectedSizeBytes
                require(total <= MAX_COMPRESSED_BYTES) { "Model archive exceeds maximum allowed size" }
                DigestInputStream(BufferedInputStream(connection.inputStream, 32 * 1024), digest).use { input ->
                    BufferedOutputStream(FileOutputStream(gzTemp), 32 * 1024).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        var bytesRead = 0L
                        var lastReported = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            bytesRead += read
                            check(bytesRead <= MAX_COMPRESSED_BYTES) { "Download exceeded size limit" }
                            output.write(buffer, 0, read)
                            if (bytesRead - lastReported >= 256 * 1024 || bytesRead == total) {
                                lastReported = bytesRead
                                onProgress(DownloadProgress(DownloadStage.DOWNLOADING, bytesRead, total))
                            }
                        }
                    }
                }
            } finally {
                connection?.disconnect()
            }

            // 2. Verify pinned SHA-256 strictly before decompressing
            onProgress(DownloadProgress(DownloadStage.VERIFYING, expectedSizeBytes, expectedSizeBytes))
            val actualSha = digest.digest().toHexString()
            check(actualSha.equals(expectedSha256, ignoreCase = true)) {
                "SHA-256 mismatch for $safeName (expected $expectedSha256, got $actualSha)"
            }

            // 3. Decompress GZIP with strict output byte cap
            onProgress(DownloadProgress(DownloadStage.EXTRACTING, 0, 1))
            GZIPInputStream(BufferedInputStream(FileInputStream(gzTemp), 32 * 1024)).use { gzIn ->
                BufferedOutputStream(FileOutputStream(extractedTemp), 32 * 1024).use { out ->
                    copyBounded(gzIn, out, MAX_EXTRACTED_BYTES)
                }
            }

            // 4. Atomic move into destination
            if (destination.exists()) destination.delete()
            check(extractedTemp.renameTo(destination)) {
                "Failed to finalize model file $safeName"
            }

            onProgress(DownloadProgress(DownloadStage.DONE, destination.length(), destination.length()))
            return destination
        } finally {
            gzTemp.delete()
            extractedTemp.delete()
        }
    }

    private fun requireHttps(url: String) {
        val protocol = URL(url).protocol
        require(protocol.equals("https", ignoreCase = true)) {
            "Insecure URL blocked (HTTPS required): $protocol"
        }
    }

    private fun safeChild(dir: File, name: String): File {
        val base = dir.canonicalFile
        val child = File(base, File(name).name).canonicalFile
        require(child.path.startsWith(base.path + File.separator)) {
            "Invalid target path"
        }
        return child
    }

    internal fun copyBounded(input: java.io.InputStream, output: java.io.OutputStream, maxBytes: Long): Long {
        val buffer = ByteArray(32 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            check(total <= maxBytes) { "Decompressed model exceeds maximum allowed size" }
            output.write(buffer, 0, read)
        }
        return total
    }

    internal fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        BufferedInputStream(FileInputStream(file), 32 * 1024).use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHexString()
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }
}
