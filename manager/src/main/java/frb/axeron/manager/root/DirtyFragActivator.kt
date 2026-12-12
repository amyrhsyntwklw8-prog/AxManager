package frb.axeron.manager.root

import android.content.Context
import android.net.IpSecAlgorithm
import android.net.IpSecManager
import android.net.IpSecTransform
import java.io.File
import java.net.DatagramSocket
import java.net.InetAddress
import java.security.SecureRandom

object DirtyFragActivator {

    /**
     * زنجیره DirtyFrag: موتور libdfroot.so با پارامترهای ESP واقعی از IpSecManager اجرا می‌شود؛
     * خودش ماژول کرنل را انتخاب/پچ می‌کند، late-load می‌کند و bootstrap روت را کامل می‌کند.
     * پنجره اجرا حدود ۷۰ ثانیه است — دوباره اجرا نکن.
     */
    fun activate(ctx: Context, onLog: (String) -> Unit): Boolean {
        val engine = File(ctx.applicationInfo.nativeLibraryDir, "libdfroot.so")
        if (!engine.exists() || engine.length() == 0L) {
            onLog("libdfroot.so در jniLibs/arm64-v8a نیست (نام باید دقیقاً libdfroot.so باشد)")
            return false
        }

        val uname = detectKernel(onLog)
        onLog("کرنل دستگاه: $uname")

        val esp = openEsp(ctx, onLog)
        if (esp == null) { onLog("ساخت IpSec transform ناموفق بود"); return false }

        val cmd = "'${engine.absolutePath}'" +
                " --encap-port ${esp.encapPort}" +
                " --sender-port ${esp.senderPort}" +
                " --spi ${esp.spi}" +
                " --aes-key ${esp.aesKeyHex}"
        onLog("[1/2] اجرای زنجیره DirtyFrag (تا ~۷۰ ثانیه صبر کن، دوباره اجرا نکن)...")
        val out = shell(cmd, timeoutMs = 80_000)
        out.lines().forEach { if (it.isNotBlank()) onLog("  $it") }

        val okNow = probeRoot().contains("uid=0")
        onLog("[2/2] بررسی root...")
        if (okNow) {
            onLog("ROOT فعال شد (ephemeral) — اپ KernelSU را باز کن")
            esp.close()
            return true
        }
        // پنجره اجرا ممکن است هنوز باز باشد؛ یک تایم کوتاه دوباره چک کن
        try { Thread.sleep(10_000) } catch (_: InterruptedException) {}
        val okRetry = probeRoot().contains("uid=0")
        esp.close()
        onLog(if (okRetry) "ROOT فعال شد (ephemeral) — اپ KernelSU را باز کن"
              else "root تأیید نشد — اگر لاگ بالا SUCCESS داشت، Auto reboot را خاموش و دوباره reroot کن")
        return okRetry
    }

    /** ساخت UdpEncapsulationSocket + SPI + transform AES-CBC/HMAC-SHA256 و اتصال آن‌ها. */
    private class Esp(val encapPort: Int, val senderPort: Int, val spi: Int, val aesKeyHex: String, val close: () -> Unit)

    private fun openEsp(ctx: Context, onLog: (String) -> Unit): Esp? = try {
        val ipsec = ctx.getSystemService(Context.IPSEC_SERVICE) as IpSecManager
        val encap = ipsec.obtainUdpEncapsulationSocket(0)
        val sender = DatagramSocket(0, InetAddress.getByName("127.0.0.1"))
        val spi = ipsec.allocateSecurityParameterIndex(InetAddress.getByName("127.0.0.1"))
        val rnd = SecureRandom()
        val encKey = ByteArray(32).also { rnd.nextBytes(it) }
        val authKey = ByteArray(32).also { rnd.nextBytes(it) }
        val transform = ipsec.createIpSecTransformBuilder()
            .setEncryption(IpSecAlgorithm(IpSecAlgorithm.CRYPT_AES_CBC, encKey))
            .setAuthentication(IpSecAlgorithm(IpSecAlgorithm.AUTH_HMAC_SHA256, authKey, authKey.size * 4))
            .build()
        transform.applyUdpEncapsulation(encap)
        ipsec.applyTransportModeTransform(sender, IpSecTransform.DIRECTION_IN, transform)
        ipsec.applyTransportModeTransform(sender, IpSecTransform.DIRECTION_OUT, transform)
        onLog("ESP آماده شد: encap=${encap.port} sender=${sender.localPort} spi=${spi.spiId}")
        Esp(
            encap.port, sender.localPort, spi.spiId,
            encKey.joinToString("") { "%02x".format(it) }
        ) {
            runCatching {
                ipsec.removeTransportModeTransforms(sender)
                transform.close(); spi.close(); encap.close(); sender.close()
            }
        }
    } catch (e: Exception) {
        onLog("IpSec error: ${e.message}")
        null
    }

    private fun probeRoot(): String {
        for (p in listOf("su", "/system/bin/su", "/system/xbin/su", "/data/adb/ksu/bin/su", "/data/local/tmp/su")) {
            val out = shell("$p -c 'PATH=/system/bin:/system/xbin:/data/adb/ksu/bin id'", 10_000).trim()
            if (out.contains("uid=0")) return out
            if (out.isNotBlank() && !out.contains("not found") && !out.contains("inaccessible")) return out
        }
        return ""
    }

    private fun detectKernel(onLog: (String) -> Unit): String {
        val osVersion = System.getProperty("os.version").orEmpty()
        val procVersion = runCatching { File("/proc/version").readText().trim() }.getOrDefault("")
        if (procVersion.isNotEmpty()) onLog("/proc/version: $procVersion")
        return osVersion.ifBlank { procVersion.split(" ").getOrNull(2).orEmpty() }
    }

    private fun shell(cmd: String, timeoutMs: Long): String = try {
        val p = ProcessBuilder("/system/bin/sh", "-c", cmd).redirectErrorStream(true).start()
        val sb = StringBuilder()
        val buf = CharArray(4096)
        val reader = p.inputStream.reader()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (reader.ready() || System.currentTimeMillis() < deadline) {
            if (!reader.ready()) { Thread.sleep(200); continue }
            val n = reader.read(buf)
            if (n < 0) break
            sb.append(buf, 0, n)
        }
        p.waitFor()
        sb.toString()
    } catch (e: Exception) { "shell error: ${e.message}" }
}
