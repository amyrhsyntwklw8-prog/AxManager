package frb.axeron.manager.root

import android.content.Context
import android.net.IpSecAlgorithm
import android.net.IpSecManager
import android.net.IpSecTransform
import java.io.File
import java.net.DatagramSocket
import java.net.InetAddress
import java.security.SecureRandom

@Suppress("NewApi")
object DirtyFragActivator {

    /**
     * زنجیره DirtyFrag: موتور libdfroot.so با پارامترهای ESP واقعی از IpSecManager اجرا می‌شود.
     * موتور خودش ماژول کرنل را بر اساس KMI انتخاب/پچ می‌کند و bootstrap روت را کامل می‌کند.
     * پنجره اجرا حدود ۷۰ ثانیه است — در این مدت دوباره اجرا نکن.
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
        if (esp == null) {
            onLog("ساخت IpSec transform ناموفق بود")
            return false
        }

        val cmd = "'" + engine.absolutePath + "'" +
                " --encap-port " + esp.encapPort +
                " --sender-port " + esp.senderPort +
                " --spi " + esp.spi +
                " --aes-key " + esp.aesKeyHex
        onLog("[1/2] اجرای زنجیره DirtyFrag (تا ~۷۰ ثانیه صبر کن، دوباره اجرا نکن)...")
        val out = shell(cmd, 80_000L)
        out.lines().forEach { if (it.isNotBlank()) onLog("  $it") }

        onLog("[2/2] بررسی root...")
        var ok = probeRoot().contains("uid=0")
        if (!ok) {
            try { Thread.sleep(10_000L) } catch (_: InterruptedException) {}
            ok = probeRoot().contains("uid=0")
        }
        runCatching { esp.close() }
        if (ok) {
            onLog("ROOT فعال شد (ephemeral) — اپ KernelSU را باز کن")
        } else {
            onLog("root تأیید نشد — اگر لاگ بالا SUCCESS داشت، Auto reboot را خاموش و دوباره reroot کن")
        }
        return ok
    }

    private class EspSession(
        val encapPort: Int,
        val senderPort: Int,
        val spi: Int,
        val aesKeyHex: String,
        val close: () -> Unit,
    )

    /**
     * ساخت ESP واقعی با APIهای تأییدشده مستندات رسمی Android:
     *  - IpSecManager.openUdpEncapsulationSocket()
     *  - IpSecManager.allocateSecurityParameterIndex(InetAddress)
     *  - SecurityParameterIndex.getSpi()
     *  - IpSecTransform.Builder:
     *      .setEncryption(..).setAuthentication(..).setIpv4Encapsulation(socket, remotePort)
     *      .buildTransportModeTransform(destinationAddress, spi)
     *  - applyTransportModeTransform(socket, direction, transform)
     */
    private fun openEsp(ctx: Context, onLog: (String) -> Unit): EspSession? {
        var transform: IpSecTransform? = null
        var senderSocket: DatagramSocket? = null
        var spiIndex: IpSecManager.SecurityParameterIndex? = null
        var encapSocket: IpSecManager.UdpEncapsulationSocket? = null
        return try {
            val ipsec = ctx.getSystemService(Context.IPSEC_SERVICE) as IpSecManager

            // سوکت encapsulation از خود IpSecManager (نه سوکت دستی)
            val encap = ipsec.openUdpEncapsulationSocket()
            encapSocket = encap
            val encapPort = encap.port

            // SPI و سوکت فرستنده به 127.0.0.1
            val dest = InetAddress.getByName("127.0.0.1")
            val sender = DatagramSocket(0, dest)
            senderSocket = sender

            val spi = ipsec.allocateSecurityParameterIndex(dest)
            spiIndex = spi
            val spiId = spi.spi

            val rnd = SecureRandom()
            val encKey = ByteArray(32)
            rnd.nextBytes(encKey)
            val authKey = ByteArray(32)
            rnd.nextBytes(authKey)

            val t = IpSecTransform.Builder(ctx)
                .setEncryption(IpSecAlgorithm(IpSecAlgorithm.CRYPT_AES_CBC, encKey))
                .setAuthentication(
                    IpSecAlgorithm(IpSecAlgorithm.AUTH_HMAC_SHA256, authKey, authKey.size * 4)
                )
                // UDP encapsulation روی سوکت encap، پورت مقصد همان پورت encap
                .setIpv4Encapsulation(encap, encapPort)
                .buildTransportModeTransform(dest, spi)
            transform = t

            ipsec.applyTransportModeTransform(sender, IpSecTransform.DIRECTION_IN, t)
            ipsec.applyTransportModeTransform(sender, IpSecTransform.DIRECTION_OUT, t)

            val keyHex = StringBuilder()
            for (b in encKey) {
                keyHex.append(String.format("%02x", b))
            }

            val senderPort = sender.localPort
            onLog("ESP آماده شد: encap=$encapPort sender=$senderPort spi=$spiId")

            EspSession(
                encapPort,
                senderPort,
                spiId,
                keyHex.toString(),
            ) {
                runCatching { ipsec.removeTransportModeTransforms(sender) }
                runCatching { t.close() }
                runCatching { spi.close() }
                runCatching { encap.close() }
                runCatching { sender.close() }
            }
        } catch (e: Exception) {
            onLog("IpSec error: " + e.message)
            runCatching { transform?.close() }
            runCatching { senderSocket?.close() }
            runCatching { spiIndex?.close() }
            runCatching { encapSocket?.close() }
            null
        }
    }

    private fun probeRoot(): String {
        for (p in listOf(
            "su", "/system/bin/su", "/system/xbin/su",
            "/data/adb/ksu/bin/su", "/data/local/tmp/su"
        )) {
            val out = shell(
                p + " -c 'PATH=/system/bin:/system/xbin:/data/adb/ksu/bin id'", 10_000L
            ).trim()
            if (out.contains("uid=0")) return out
            if (out.isNotBlank() && !out.contains("not found") && !out.contains("inaccessible")) {
                return out
            }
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
        val reader = p.inputStream.reader()
        val buf = CharArray(4096)
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (reader.ready()) {
                val n = reader.read(buf)
                if (n < 0) break
                sb.append(buf, 0, n)
            } else {
                Thread.sleep(200L)
            }
        }
        p.waitFor()
        sb.toString()
    } catch (e: Exception) {
        "shell error: " + e.message
    }
}
