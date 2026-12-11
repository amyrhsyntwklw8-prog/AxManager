package frb.axeron.manager.root

import android.content.Context
import java.io.File

object DirtyFragActivator {

    /**
     * استخراج موتور اکسپلویت و ماژول کرنل، اجرای زنجیره، تأیید root.
     * همه‌چیز در cacheDir/axfrag می‌ماند و با ریبوت پاک می‌شود (ephemeral).
     */
    fun activate(ctx: Context, onLog: (String) -> Unit): Boolean {
        val dir = File(ctx.cacheDir, "axfrag").apply { mkdirs() }
        val modsDir = File(dir, "modules").apply { mkdirs() }

        val uname = unameRelease()
        onLog("کرنل دستگاه: $uname")

        // ۱) استخراج همه فایل‌های .ko از assets/modules به cacheDir/axfrag/modules
        val koNames = try {
            ctx.assets.list("modules").orEmpty().filter { it.endsWith(".ko") }
        } catch (_: Exception) {
            emptyList()
        }
        if (koNames.isEmpty()) {
            onLog("assets/modules هیچ فایل .ko ندارد — فایل dfr_lkm-<kmi>.ko را در assets/modules بگذار")
            return false
        }
        koNames.forEach { name ->
            copyAsset(ctx, "modules/$name", File(modsDir, name))
            onLog("استخراج شد: $name")
        }

        val engine = copyAsset(ctx, "modules/libdfroot.so", File(dir, "libdfroot.so"))
        val ksud = copyAsset(ctx, "ksud", File(dir, "ksud"))
        if (!engine.exists() || engine.length() == 0L) { onLog("libdfroot.so در assets نیست"); return false }
        if (!ksud.exists() || ksud.length() == 0L) { onLog("ksud در assets نیست"); return false }

        val ko = pickKernelModule(modsDir, uname)
        if (ko == null) {
            onLog("هیچ .ko مطابق کرنل یافت نشد — موجود: ${modsDir.list()?.joinToString() ?: "خالی"}")
            return false
        }
        onLog("ماژول انتخاب‌شده: ${ko.name}")

        // ۲) اکسپلویت page-cache و late-load ماژول
        onLog("[1/3] اجرای اکسپلویت page-cache (CVE-2026-43284)...")
        val p1 = run(dir) { gnu("chmod 700 ${q(engine)}"); gnu("${q(engine)} load ${q(ko)}") }
        p1.lines().forEach { onLog("  $it") }
        if (p1.contains("FAILED") || p1.contains("error:")) {
            onLog("اکسپلویت شکست خورد")
            return false
        }

        onLog("[2/3] late-load ماژول و استقرار su/ksud...")
        val p2 = run(dir) { gnu("chmod 755 ${q(ksud)}"); gnu("${q(ksud)} late-load") }
        p2.lines().forEach { onLog("  $it") }

        onLog("[3/3] بررسی root...")
        val id = run(dir) { gnu("su -c id") }.trim()
        val ok = id.contains("uid=0")
        onLog(if (ok) "ROOT فعال شد (ephemeral): $id" else "root تأیید نشد — خروجی: $id")
        return ok
    }

    /** انتخاب .ko بر اساس KMI کرنل (android12-5.10 و مانند آن). */
    private fun pickKernelModule(modsDir: File, uname: String): File? {
        val mods = modsDir.listFiles { f -> f.isFile && f.name.endsWith(".ko") } ?: return null
        if (mods.isEmpty()) return null
        return mods.firstOrNull { kernelMatches(uname, it.name) } ?: mods.firstOrNull()
    }

    private fun kernelMatches(uname: String, name: String): Boolean {
        val rel = uname.substringBefore("-g").substringBefore("-android12-9").trim()
        if (name.contains(uname)) return true
        // android12-5.10 / android13-5.10 / android14-6.1 ... را از نام فایل بیرون بکش
        val kmi = Regex("android\\d+-(\\d+\\.\\d+)").find(name)?.value ?: return false
        val majorMinor = kmi.substringAfter('-')
        val androidNum = Regex("android(\\d+)").find(modsSafe(uname))?.groupValues?.getOrNull(1)
        return uname.contains(majorMinor) && (androidNum == null || kmi.startsWith("android$androidNum"))
    }

    private fun unameRelease(): String = try {
        File("/proc/version").readText().split(" ").getOrNull(2)?.trim().orEmpty()
    } catch (_: Exception) {
        ""
    }

    private fun modsSafe(s: String): String = s

    /** اجرای دستورها در یک شل و گرفتن خروجی ترکیبی. */
    private fun run(dir: File, block: ShellBuilder.() -> Unit): String {
        val b = ShellBuilder().apply(block)
        val script = b.commands.joinToString("\n")
        val p = ProcessBuilder("/system/bin/sh", "-c", script)
            .directory(dir)
            .redirectErrorStream(true)
            .start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        return out
    }

    private fun q(f: File) = "'" + f.absolutePath.replace("'", "'\\''") + "'"
    private fun gnu(cmd: String) = cmd

    private class ShellBuilder {
        val commands = mutableListOf<String>()
        fun gnu(cmd: String) { commands += cmd }
    }

    private fun copyAsset(ctx: Context, assetName: String, out: File): File {
        runCatching {
            ctx.assets.open(assetName).use { i -> out.outputStream().use { i.copyTo(it) } }
        }.onFailure { out.createNewFile() }
        return out
    }
}
