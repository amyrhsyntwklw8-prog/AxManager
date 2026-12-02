package frb.axeron.manager.ai

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

internal object OfflineModelFile {
    fun install(
        target: File,
        input: InputStream,
        checkCancelled: () -> Unit,
        size: Long,
        sha256: String,
    ) {
        val directory = checkNotNull(target.parentFile)
        val pending = File.createTempFile("model-", ".partial", directory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileOutputStream(pending).use { output ->
                val buffer = ByteArray(128 * 1024)
                var total = 0L
                while (true) {
                    checkCancelled()
                    val count = input.read(buffer, 0, minOf(buffer.size.toLong(), size - total + 1).toInt())
                    if (count < 0) break
                    if (count == 0 || count > size - total) throw IOException("Unexpected model size")
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                    total += count
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (total != size || actual != sha256) throw IOException("Unexpected model checksum")
                output.fd.sync()
            }
            checkCancelled()
            Files.move(pending.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            pending.delete()
        }
    }
}
