<!-- coderabbit-ai-generated:v1 -->

# On-device text assistant

The VSCode screen opens **مدل آفلاین روی گوشی** from the assistant card.
Download the [pinned Qwen2.5-0.5B-Instruct weights](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/9217f5db79a29953eb74d5343926648285ec7e67/qwen2.5-0.5b-instruct-q4_k_m.gguf) and select them from Android's file picker. The 491,400,032-byte file can also be copied to the device before opening the app. The app checks the publisher digest and keeps a verified copy in app private storage. Delete the original download afterward if you need the space.

Once imported, inference runs in the app process on ARM64 CPU and requires no connection or API key. Each request is independent. The offline panel accepts text prompts and returns text. Text and attachments sent through a configured online connection are a separate workflow.

## Building and verifying

Use the repository APK workflow. CMake fetches the pinned source archive at build time and verifies its SHA-256. The engine is bundled on ARM64; weights are imported separately.

To smoke test inference on a host with JDK 21 and CMake, download the verified model and run from the repository root:

```bash
cmake -S manager/src/main/cpp/offline -B /tmp/ax-offline-host -DCMAKE_BUILD_TYPE=Release
cmake --build /tmp/ax-offline-host --target ax_offline -j 2
javac -d /tmp/ax-offline-host manager/src/main/java/frb/axeron/manager/ai/OfflineInference.java tests/OfflineInferenceSmoke.java
java -Djava.library.path=/tmp/ax-offline-host -cp /tmp/ax-offline-host OfflineInferenceSmoke /path/to/qwen2.5-0.5b-instruct-q4_k_m.gguf
```

<!-- coderabbit-ai-generated:v1 -->

<!-- coderabbit-ai-generated-section:v1:1f79c22eee1bdfd527fc1ad3cc3ccabb140cf5f36ac617f5d4da30cbf6104322 -->

On an ARM64 phone, try importing an incomplete copy and check that it is rejected. Import the official file, enable airplane mode, then ask the assistant a short question. Host inference does not measure Android latency, memory pressure or battery use.

<!-- /coderabbit-ai-generated:v1 -->
