package frb.axeron.manager.ui.screen

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import frb.axeron.manager.ai.OfflineInference
import frb.axeron.manager.ai.OfflineModelFile
import frb.axeron.manager.ai.OfflineModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val modelLock = Mutex()

@Composable
internal fun OfflineAssistantDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val supported = Process.is64Bit() && Build.SUPPORTED_ABIS.firstOrNull() == "arm64-v8a"
    val directory = remember(context) { context.noBackupFilesDir }
    var selection by rememberSaveable { mutableStateOf(OfflineModel.preferredIn(directory).name) }
    val selected = OfflineModel.valueOf(selection)
    val model = selected.fileIn(directory)
    var installed by remember(selected, directory) { mutableStateOf(selected.isInstalledIn(directory)) }
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }

    val importModel = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val requested = picking
        picking = null
        if (uri != null && requested == selection && !working && supported) {
            working = true
            status = "در حال بررسی و وارد کردن مدل…"
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        modelLock.withLock {
                            if (directory.usableSpace < selected.bytes + 16L * 1024 * 1024)
                                throw java.io.IOException("فضای خالی کافی نیست.")
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                OfflineModelFile.install(model, stream, { ensureActive() }, selected.bytes, selected.sha256)
                            } ?: throw java.io.IOException("فایل انتخاب‌شده خوانده نشد.")
                        }
                    }
                    status = "مدل آماده است."
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    status = "وارد کردن ناموفق بود. فایل رسمی Qwen را کامل دانلود کن و فضای خالی را بررسی کن."
                } finally {
                    installed = selected.isInstalledIn(directory)
                    working = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!working) onClose() },
        title = { Text("دستیار آفلاین روی گوشی") },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!supported) {
                    Text("این موتور به دستگاه و نسخهٔ ARM64 برنامه نیاز دارد.")
                } else {
                    Text("مدل را انتخاب کن. مدل بزرگ‌تر حافظهٔ آزاد بیشتری می‌خواهد. پس از وارد کردن، سؤال و پاسخ روی گوشی می‌مانند.")
                    OfflineModel.entries.forEach { option ->
                        FilterChip(
                            selected = option == selected,
                            enabled = !working && picking == null,
                            onClick = {
                                selection = option.name
                                answer = ""
                                status = ""
                            },
                            label = { Text(option.title) },
                        )
                    }
                    if (!installed) {
                        TextButton(enabled = !working, onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selected.download)))
                            } catch (_: ActivityNotFoundException) {
                                status = "مرورگر در دسترس نیست."
                            }
                        }) { Text("دانلود فایل رسمی مدل") }
                        TextButton(enabled = !working && picking == null, onClick = {
                            picking = selected.name
                            try {
                                importModel.launch(arrayOf("*/*"))
                            } catch (_: ActivityNotFoundException) {
                                picking = null
                                status = "انتخابگر فایل در دسترس نیست."
                            }
                        }) { Text("انتخاب فایل مدل") }
                    } else {
                        OutlinedTextField(
                            value = question, onValueChange = { question = it.take(1000) },
                            modifier = Modifier.fillMaxWidth(), enabled = !working, maxLines = 5,
                            label = { Text("پرسش") },
                        )
                        TextButton(enabled = !working && question.isNotBlank(), onClick = {
                            val input = selected.formatQuestion(question.trim()).toByteArray(Charsets.UTF_8)
                            working = true
                            status = "در حال پاسخ‌گویی روی گوشی…"
                            answer = ""
                            scope.launch {
                                try {
                                    answer = withContext(Dispatchers.IO) {
                                        modelLock.withLock {
                                            val info = ActivityManager.MemoryInfo()
                                            context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(info)
                                                ?: throw java.io.IOException("وضعیت حافظه در دسترس نیست.")
                                            if (!selected.canRunWith(info.availMem, info.lowMemory))
                                                throw java.io.IOException("حافظهٔ آزاد برای این مدل کافی نیست. مدل کوچک‌تر را امتحان کن.")
                                            if (!selected.isInstalledIn(directory))
                                                throw java.io.IOException("مدل نصب نیست.")
                                            OfflineInference.generate(model.path.toByteArray(Charsets.UTF_8), input)
                                                .toString(Charsets.UTF_8)
                                                .let(selected::formatAnswer)
                                        }
                                    }
                                    status = ""
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: java.io.IOException) {
                                    status = e.message ?: "مدل نتوانست پاسخ دهد."
                                } catch (_: LinkageError) {
                                    status = "موتور آفلاین در این نسخه بارگذاری نشد."
                                } finally {
                                    working = false
                                }
                            }
                        }) { Text("پاسخ آفلاین") }
                        TextButton(enabled = !working, onClick = {
                            working = true
                            scope.launch {
                                try {
                                    val removed = withContext(Dispatchers.IO) {
                                        modelLock.withLock { model.delete() || !model.exists() }
                                    }
                                    if (removed) {
                                        installed = false
                                        answer = ""
                                        status = "مدل پاک شد."
                                    } else {
                                        status = "پاک کردن مدل ناموفق بود."
                                    }
                                } finally { working = false }
                            }
                        }) { Text("پاک کردن مدل") }
                    }
                    if (status.isNotEmpty()) Text(status)
                    if (answer.isNotEmpty()) Text(answer)
                }
            }
        },
        confirmButton = { TextButton(enabled = !working, onClick = onClose) { Text("بستن") } },
    )
}
