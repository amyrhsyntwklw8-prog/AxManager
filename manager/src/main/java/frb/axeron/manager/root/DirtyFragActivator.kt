package frb.axeron.manager.root

import android.content.Context
import java.io.File

object DirtyFragActivator {

    fun activate(ctx: Context, onLog: (String) -> Unit): Boolean {
        val dir = File(ctx.cacheDir, "axfrag").apply { mkdirs() }
        val modsDir = File(dir, "modules").apply { mkdirs() }
        val nativeDir = ctx.applicationInfo.nativeLibraryDir
        onLog("nativeLibraryDir: $nativeDir")

        val uname = detectKernel(onLog)
        onLog("کرنل دستگاه: $uname")

        val engine = File(nativeDir, "libdfroot.so")
        val ksud = File(nativeDir, "libksud.so")
        if (!engine.exists() || engine.length() == 0L) {
            onLog("libdfroot.so در jniLibs نیست — به jniLibs/arm64-v8a منتقل کن")
            return false
        }

        val koNames = try {
            ctx.assets.list("modules").orEmpty().filter { it.endsWith(".ko", true) }
        } catch (_: Exception) { emptyList() }
        if (koNames.isEmpty()) { onLog("assets/modules هیچ .ko ندارد"); return false }
        koNames.forEach { copyAsset(ctx, "modules/$it", File(modsDir, it)) }

        val ko = pickKernelModule(modsDir, uname)
        if (ko == null) { onLog("ماژول منطبق پیدا نشد"); return false }
        onLog("ماژول انتخاب‌شده: ${ko.name}")

        onLog("[1/3] اجرای اکسپلویت page-cache (CVE-2026-43284)...")
        shell("chmod 700 '${engine.absolutePath}'")
        val out1 = shell("'${engine.absolutePath}' load '${ko.absolutePath}'")
        out1.lines().forEach { if (it.isNotBlank()) onLog("  $it") }
        if (out1.contains("Permission denied")) {
            onLog("exec از nativeLibraryDir هم رد شد — لاگ را بفرست")
            return false
        }

        onLog("[2/3] late-load ماژول و استقرار su/ksud...")
        if (ksud.exists() && ksud.length() > 0L) {
            shell("chmod 755 '${ksud.absolutePath}'")
            val out2 = shell("'${ksud.absolutePath}' late-load")
            out2.lines().forEach { if (it.isNotBlank()) onLog("  $it") }
        } else {
            onLog("  libksud.so در jniLibs نیست — ادامه با su موتور")
        }

        onLog("[3/3] بررسی root...")
        val id = probeRoot(dir)
        val ok = id.contains("uid=0")
        onLog(if (ok) "ROOT فعال شد (ephemeral): $id" else "root تأیید نشد — خروجی: ${id.ifBlank { "خالی" }}")
        return ok
    }

    /** چند مسیر su را امتحان کن؛ su سامسونگ/موتور ممکن است جاهای مختلف باشد. */
    private fun probeRoot(dir: File): String {
        val paths = listOf("su", "/system/bin/su", "/system/xbin/su",
            "/data/adb/ksu/bin/su", "/data/local/tmp/su")
        for (p in paths) {
            val out = shell("$p -c 'PATH=/system/bin:/system/xbin:/data/adb/ksu/bin id'").trim()
            if (out.contains("uid=0")) return out
            if (out.isNotBlank() && !out.contains("not found") && !out.contains("inaccessible"))
                return out
        }
        return ""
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

    private fun shell(cmd: String): String = try {
        val p = ProcessBuilder("/system/bin/sh", "-c", cmd)
            .redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out
    } catch (e: Exception) { "shell error: ${e.message}" }

    private fun copyAsset(ctx: Context, assetName: String, out: File): File {
        runCatching { ctx.assets.open(assetName).use { i -> out.outputStream().use { i.copyTo(it) } } }
        return out
    }
}
