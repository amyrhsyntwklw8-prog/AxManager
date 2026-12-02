package frb.axeron.manager.ui.screen

import android.util.AtomicFile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import frb.axeron.manager.ai.ChatClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** A configured online model or a separately running local model server. */
@Composable
fun AiAssistantPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val memoryFile = remember { File(context.noBackupFilesDir, "assistant_instructions.txt") }
    var instructions by remember {
        mutableStateOf(runCatching { AtomicFile(memoryFile).openRead().bufferedReader(Charsets.UTF_8).use { it.readText() } }.getOrDefault(""))
    }
    var offline by remember { mutableStateOf(true) }
    var localEndpoint by remember { mutableStateOf("http://127.0.0.1:8080/v1/chat/completions") }
    var onlineEndpoint by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<ChatClient.Turn>() }

    Card {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("دستیار هوش مصنوعی")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Switch(checked = offline, enabled = !busy, onCheckedChange = {
                    offline = it
                    history.clear()
                    result = ""
                })
                Text(if (offline) "مدل محلی روی گوشی" else "سرویس آنلاین")
            }
            Text(if (offline) "یک سرور مدل سازگار باید روی گوشی در حال اجرا باشد."
                 else "نشانی HTTPS سرویس سازگار و در صورت نیاز کلید آن را وارد کنید.")
            OutlinedTextField(
                value = if (offline) localEndpoint else onlineEndpoint,
                onValueChange = {
                    if (offline) localEndpoint = it else onlineEndpoint = it
                    history.clear()
                    result = ""
                }, enabled = !busy,
                modifier = Modifier.fillMaxWidth(), label = { Text("نشانی کامل chat completions") }, singleLine = true
            )
            OutlinedTextField(value = model, onValueChange = {
                model = it
                history.clear()
                result = ""
            }, enabled = !busy, modifier = Modifier.fillMaxWidth(),
                label = { Text("نام مدل") }, singleLine = true)
            if (!offline) {
                OutlinedTextField(value = apiKey, onValueChange = {
                    apiKey = it
                    history.clear()
                    result = ""
                }, enabled = !busy, modifier = Modifier.fillMaxWidth(),
                    label = { Text("کلید API (ذخیره نمی‌شود)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
            }
            OutlinedTextField(value = instructions, onValueChange = { instructions = it.take(8000) },
                modifier = Modifier.fillMaxWidth(), label = { Text("دستورهایی که دستیار به خاطر می‌سپارد") })
            Text("دستورهای بالا همراه پرسش به مدل انتخابی ارسال می‌شوند؛ این کار مدل را آموزش نمی‌دهد.")
            Text("تا شش پرسش و پاسخ اخیر همان نشست همراه پرسش بعدی ارسال می‌شوند. با تغییر مدل، نشانی یا کلید، یا بستن صفحه، تاریخچه پاک می‌شود؛ پاسخ‌های طولانی ممکن است در تاریخچه نمانند.")
            Button(enabled = !busy, onClick = {
                val text = instructions
                scope.launch {
                    busy = true
                    try {
                        withContext(Dispatchers.IO) {
                            val file = AtomicFile(memoryFile)
                            val stream = file.startWrite()
                            try { stream.write(text.toByteArray(Charsets.UTF_8)); file.finishWrite(stream) }
                            catch (e: Exception) { file.failWrite(stream); throw e }
                        }
                        result = "دستورها روی گوشی ذخیره شدند."
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { result = "ذخیره دستورها ناموفق بود." }
                    finally { busy = false }
                }
            }) { Text("ذخیره دستورها") }
            OutlinedTextField(value = question, onValueChange = { question = it.take(12000) },
                modifier = Modifier.fillMaxWidth(), label = { Text("پرسش") })
            Button(enabled = !busy, onClick = {
                val endpoint = if (offline) localEndpoint.trim() else onlineEndpoint.trim()
                val local = offline
                val selectedModel = model
                val key = if (local) "" else apiKey.trim()
                val savedInstructions = instructions
                val prompt = question
                val previous = history.toList()
                scope.launch {
                    busy = true
                    try {
                        val answer = withContext(Dispatchers.IO) {
                            ChatClient.ask(endpoint, local, selectedModel, key, savedInstructions, prompt, previous)
                        }
                        history.add(ChatClient.Turn("user", prompt))
                        history.add(ChatClient.Turn("assistant", answer))
                        while (history.size > ChatClient.MAX_HISTORY_MESSAGES ||
                            history.sumOf { it.content.length } > ChatClient.MAX_HISTORY_CHARS) {
                            history.removeAt(0)
                            history.removeAt(0)
                        }
                        result = answer
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { result = "خطا: ${e.message ?: "اتصال ناموفق"}" }
                    finally { busy = false }
                }
            }) { Text(if (busy) "در حال انجام..." else "ارسال") }
            Button(enabled = !busy && history.isNotEmpty(), onClick = {
                history.clear()
                result = "تاریخچه این گفت‌وگو پاک شد."
            }) { Text("پاک کردن تاریخچه گفت‌وگو") }
            if (result.isNotEmpty()) Text(result)
        }
    }
}
