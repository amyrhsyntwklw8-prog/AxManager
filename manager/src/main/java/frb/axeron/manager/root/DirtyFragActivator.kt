package frb.axeron.manager.root

import android.content.Context
import java.io.File

object DirtyFragActivator {

    fun activate(ctx: Context, onLog: (String) -> Unit): Boolean {
        val dir = File(ctx.cacheDir, "axfrag").apply { mkdirs() }
        val modsDir = File(dir, "modules").apply { mkdirs() }

        val uname = detectKernel(onLog)
        onLog("کرنل دستگاه: $uname")

        val koNames = try {
            ctx.assets.list("modules").orEmpty().filter { it.endsWith(".ko", true) }
        } catch (_: Exception) { emptyList() }
        if (koNames.isEmpty()) { onLog("assets/modules هیچ .ko ندارد"); return false }
        onLog("فایل‌های .ko: ${koNames.joinToString()}")
        koNames.forEach { copyAsset(ctx, "modules/$it", File(modsDir, it)) }

        val engine = copyAsset(ctx, "modules/libdfroot.so", File(dir, "libdfroot.so"))
        if (engine.length() == 0L) { onLog("libdfroot.so در assets نیست"); return false }
        onLog("استخراج شد: libdfroot.so")

        val ko = pickKernelModule(modsDir, uname)
        if (ko == null) { onLog("ماژول منطبق پیدا نشد"); return false }
        onLog("ماژول انتخاب‌شده: ${ko.name}")

        onLog("[1/3] اجرای اکسپلویت page-cache (CVE-2026-43284)...")
        shell(dir, "chmod 700 '${engine.absolutePath}'").lines().forEach { if (it.isNotBlank()) onLog("  $it") }
        val out1 = shell(dir, "'${engine.absolutePath}' load '${ko.absolutePath}'")
        out1.lines().forEach { if (it.isNotBlank()) onLog("  $it") }

        onLog("[2/3] late-load ماژول و استقرار su/ksud...")
        val ksud = resolveKsud(ctx, dir, onLog)
        if (ksud != null) {
            val out2 = shell(dir, "chmod 755 '${ksud.absolutePath}' && '${ksud.absolutePath}' late-load")
            out2.lines().forEach { if (it.isNotBlank()) onLog("  $it") }
        } else {
            onLog("  ksud موجود نیست — ادامه با su موتور اکسپلویت")
        }

        onLog("[3/3] بررسی root...")
        val id = shell(dir, "su -c id").trim()
        val ok = id.contains("uid=0")
        onLog(if (ok) "ROOT فعال شد (ephemeral): $id" else "root تأیید نشد — خروجی: ${id.ifBlank { "خالی" }}")
        return ok
    }

    private fun detectKernel(onLog: (String) -> Unit): String {
        val osVersion = System.getProperty("os.version").orEmpty()
        val procVersion = runCatching { File("/proc/version").readText().trim() }.getOrDefault("")
        if (procVersion.isNotEmpty()) onLog("/proc/version: $procVersion")
        return osVersion.ifBlank { procVersion.split(" ").getOrNull(2).orEmpty() }.ifBlank { "android12-5.10" }
    }

    private fun pickKernelModule(modsDir: File, uname: String): File? {
        val mods = modsDir.listFiles { f -> f.isFile && f.name.endsWith(".ko", true) } ?: return null
        if (mods.isEmpty()) return null
        fun kmiOf(s: String): String? = Regex("android\\d+-\\d+\\.\\d+").find(s)?.value
        val deviceKmi = kmiOf(uname)
        val matching = mods.filter { deviceKmi != null && kmiOf(it.name) == deviceKmi }
        return matching.firstOrNull { it.name.contains("dfr_lkm", true) }
            ?: matching.firstOrNull()
            ?: mods.firstOrNull { it.name.contains("dfr_lkm", true) }
            ?: mods.first()
    }

    private fun resolveKsud(ctx: Context, dir: File, onLog: (String) -> Unit): File? {
        val asset = copyAsset(ctx, "ksud", File(dir, "ksud"))
        if (asset.length() > 0L) { onLog("ksud از assets استخراج شد"); return asset }
        onLog("ksud در assets نیست — مسیرهای دستگاه چک می‌شود")
        return listOf("/data/adb/ksu/bin/ksud", "/data/adb/ksud", "/system/bin/ksud")
            .map { File(it) }.firstOrNull { it.exists() }
    }

    private fun shell(dir: File, cmd: String): String = try {
        val p = ProcessBuilder("/system/bin/sh", "-c", cmd)
            .directory(dir).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out
    } catch (e: Exception) { "shell error: ${e.message}" }

    private fun copyAsset(ctx: Context, assetName: String, out: File): File {
        runCatching { ctx.assets.open(assetName).use { i -> out.outputStream().use { i.copyTo(it) } } }
        return out
    }
}
