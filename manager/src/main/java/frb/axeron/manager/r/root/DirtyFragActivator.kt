package frb.axeron.manager.root

import android.content.Context
import java.io.File

object DirtyFragActivator {

    /** استخراج موتور اکسپلویت و ماژول کرنل، اجرای زنجیره، تأیید root */
    fun activate(ctx: Context, onLog: (String) -> Unit): Boolean {
        val dir = File(ctx.cacheDir, "axfrag").apply { mkdirs() }
        val engine = assetTo(ctx, "modules/libdfroot.so", File(dir, "libdfroot.so"))
        val ko = pickKernelModule(dir)
        if (ko == null) { onLog("هیچ .ko مطابق کرنل یافت نشد"); return false }

        onLog("[1/3] اجرای اکسپلویت page-cache (CVE-2026-43284)...")
        val p1 = ProcessBuilder("sh", "-c",
            "chmod 700 ${engine.absolutePath} && ${engine.absolutePath} load ${ko.absolutePath}")
            .redirectErrorStream(true).start()
        p1.inputStream.bufferedReader().forEachLine { onLog("  $it") }
        if (p1.waitFor() != 0) { onLog("اکسپلویت شکست خورد"); return false }

        onLog("[2/3] late-load ماژول و استقرار su/ksud...")
        val ksud = assetTo(ctx, "ksud", File(dir, "ksud"))
        val p2 = ProcessBuilder("sh", "-c",
            "chmod 755 ${ksud.absolutePath} && ${ksud.absolutePath} late-load --soft-reboot")
            .redirectErrorStream(true).start()
        p2.inputStream.bufferedReader().forEachLine { onLog("  $it") }

        onLog("[3/3] بررسی root...")
        val id = ProcessBuilder("sh", "-c", "su -c id").redirectErrorStream(true).start()
            .inputStream.bufferedReader().readText().trim()
        val ok = id.contains("uid=0")
        onLog(if (ok) "ROOT فعال شد (ephemeral): $id" else "root تأیید نشد")
        return ok
    }

    private fun pickKernelModule(dir: File): File? {
        val ver = runCatching { File("/proc/version").readText() }.getOrDefault("")
        val mods = File(dir, "modules").listFiles { f -> f.name.endsWith(".ko") } ?: return null
        return mods.firstOrNull { kernelMatches(ver, it.name) } ?: mods.firstOrNull()
    }

    private fun kernelMatches(ver: String, name: String): Boolean =
        name.contains(ver.substringBefore("-")) ||
        listOf("5.10", "6.1", "6.6", "6.12").any { ver.contains(it) && name.contains(it) }

    private fun assetTo(ctx: Context, name: String, out: File): File {
        ctx.assets.open(name).use { i -> out.outputStream().use { i.copyTo(it) } }
        return out
    }
}
