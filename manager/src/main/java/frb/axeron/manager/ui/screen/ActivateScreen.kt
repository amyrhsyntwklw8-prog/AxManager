// AxFrag — temp root, one button
var log by remember { mutableStateOf("") }
var busy by remember { mutableStateOf(false) }
Card {
    Column(Modifier.padding(16.dp)) {
        Text("AxFrag — روت موقت (دکمه KernelSU)")
        Button(enabled = !busy, onClick = {
            busy = true
            thread {
                DirtyFragActivator.activate(context) { log += it + "\n" }
                busy = false
            }
        }) { Text(if (busy) "در حال اجرا..." else "Run exploit") }
        Text(log, style = MaterialTheme.typography.bodySmall)
    }
}
