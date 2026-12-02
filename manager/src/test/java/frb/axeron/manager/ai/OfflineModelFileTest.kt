package frb.axeron.manager.ai

import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.CancellationException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineModelFileTest {
    @get:Rule val temp = TemporaryFolder()

    private val expected = "GGUF test fixture".toByteArray()
    private val digest = MessageDigest.getInstance("SHA-256").digest(expected).joinToString("") { "%02x".format(it) }

    @Test fun onlyVerifiedModelReplacesInstalledFile() {
        val target = temp.newFile("model.gguf")
        val original = "previous".toByteArray()
        target.writeBytes(original)
        val corrupt = expected.clone().also { it[0] = 0 }
        for (invalid in listOf(corrupt, expected.copyOf(4), expected + byteArrayOf(0))) {
            assertThrows(IOException::class.java) {
                OfflineModelFile.install(target, invalid.inputStream(), {}, expected.size.toLong(), digest)
            }
            assertArrayEquals(original, target.readBytes())
        }
        OfflineModelFile.install(target, expected.inputStream(), {}, expected.size.toLong(), digest)
        assertArrayEquals(expected, target.readBytes())
        assertEquals(listOf("model.gguf"), temp.root.list()?.toList())
    }

    @Test fun cancellationLeavesNoPartialFile() {
        val target = temp.newFile("model.gguf")
        val original = "previous".toByteArray()
        target.writeBytes(original)
        var calls = 0
        assertThrows(CancellationException::class.java) {
            OfflineModelFile.install(target, expected.inputStream(), {
                if (++calls == 2) throw CancellationException()
            }, expected.size.toLong(), digest)
        }
        assertArrayEquals(original, target.readBytes())
        assertEquals(listOf("model.gguf"), temp.root.list()?.toList())
    }
}
