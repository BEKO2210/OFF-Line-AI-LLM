# Local LLM - Android App

A fully-featured Android application that runs large language models (LLMs) locally on your device using GGUF models and llama.cpp.

## Features

- ✅ **Run LLMs locally** - No internet required for inference
- ✅ **GGUF model support** - Compatible with modern quantized models
- ✅ **Download from HuggingFace** - Direct model downloads
- ✅ **Multiple models** - Support for various model sizes and quantizations
- ✅ **Chat interface** - Modern Material3 UI with message history
- ✅ **Room database** - Persistent chat history and model management
- ✅ **Native performance** - Built with llama.cpp for optimal speed

## Technical Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose (Material3)
- **Architecture**: MVVM with Repository pattern
- **Database**: Room
- **Native**: llama.cpp via JNI
- **Build**: CMake, NDK
- **Minimum SDK**: 26 (Android 8.0)
- **Target SDK**: 34

## Project Structure

```
LocalLLM/
├── app/
│   ├── src/main/
│   │   ├── cpp/                      # Native C++ code
│   │   │   ├── CMakeLists.txt        # CMake build configuration
│   │   │   ├── llm_inference.cpp     # LLM inference implementation
│   │   │   ├── jni_bridge.cpp        # JNI bridge functions
│   │   │   └── llama.cpp/            # llama.cpp submodule
│   │   ├── java/com/localllm/app/
│   │   │   ├── MainActivity.kt       # Main entry point
│   │   │   ├── ui/                   # Compose UI
│   │   │   │   ├── screens/          # Screen composables
│   │   │   │   ├── components/       # Reusable components
│   │   │   │   └── theme/            # Material3 theme
│   │   │   ├── data/                 # Data layer
│   │   │   │   ├── database/         # Room database
│   │   │   │   └── repository/       # Repositories
│   │   │   ├── llm/                  # LLM wrapper classes
│   │   │   └── viewmodel/            # ViewModels
│   │   └── res/                      # Resources
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Prerequisites

1. **Android Studio** - Arctic Fox or later
2. **NDK** - Version 26.x or higher
3. **CMake** - Version 3.22.1 or higher
4. **JDK** - Version 17
5. **Git** - For cloning submodules

## Setup Instructions

### 1. Clone the Repository

```bash
git clone <repository-url>
cd OFF-Line-AI-LLM
```

### 2. Initialize Submodules

The project uses llama.cpp as a git submodule. Initialize it:

```bash
git submodule update --init --recursive
```

### 3. Open in Android Studio

1. Launch Android Studio
2. Click "Open an Existing Project"
3. Navigate to the cloned repository
4. Wait for Gradle sync to complete

### 4. Configure NDK

Ensure you have the NDK installed:
1. Go to `Tools > SDK Manager`
2. Select the `SDK Tools` tab
3. Check `NDK (Side by side)`
4. Install if not already installed

### 5. Build the Project

```bash
./gradlew build
```

Or in Android Studio:
- `Build > Rebuild Project`

## Running the App

### On a Physical Device (Recommended)

1. Enable Developer Options on your Android device
2. Enable USB Debugging
3. Connect device via USB
4. Click `Run` in Android Studio

**Note**: LLM inference is very slow on emulators. Use a physical device with at least:
- 4GB RAM
- ARM64 processor (arm64-v8a)
- 5GB free storage

### Recommended Test Models

Start with these smaller models for testing:

1. **TinyLlama 1.1B Chat (Q4_K_M)** - ~700 MB
   - Repo: `TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF`
   - File: `tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf`
   - Good for initial testing

2. **Qwen2 0.5B Instruct (Q4)** - ~350 MB
   - Repo: `Qwen/Qwen2-0.5B-Instruct-GGUF`
   - File: `qwen2-0_5b-instruct-q4_0.gguf`
   - Very fast on mobile

3. **Phi-3 Mini (Q4)** - ~2.3 GB
   - Repo: `microsoft/Phi-3-mini-4k-instruct-gguf`
   - File: `Phi-3-mini-4k-instruct-q4.gguf`
   - High quality responses

## Usage

1. **Download a Model**
   - Open the app
   - Tap the `+` button
   - Select a recommended model
   - Wait for download to complete

2. **Start a Chat**
   - Tap on a downloaded model
   - Type your message
   - Wait for the AI response

3. **Settings**
   - Adjust thread count (CPU cores to use)
   - Modify context size (memory window)
   - Change temperature (creativity)

## Configuration

### Inference Parameters

Edit settings in the app or modify defaults in `LlamaInference.kt`:

```kotlin
val threads = 4          // Number of CPU threads
val contextSize = 2048   // Context window size
val temperature = 0.7f   // Sampling temperature
val maxTokens = 256      // Max tokens to generate
```

### Memory Requirements

- **TinyLlama 1.1B (Q4)**: ~1.5 GB RAM
- **Phi-3 Mini (Q4)**: ~3 GB RAM
- **Llama 2 7B (Q4)**: ~5 GB RAM

## Troubleshooting

### Build Fails with CMake Error

```bash
# Clean and rebuild
./gradlew clean
./gradlew build --refresh-dependencies
```

### llama.cpp Submodule Not Found

```bash
git submodule update --init --recursive
```

### Native Library Not Found

Check that:
1. NDK is properly installed
2. CMakeLists.txt path is correct in `app/build.gradle.kts`
3. ABI filters include your device architecture

### App Crashes on Model Load

- Ensure you have enough free RAM
- Try a smaller quantization (Q4 instead of Q8)
- Reduce context size in settings

## Development

### Adding a New Model Format

1. Update `ModelDownloader.kt` to support the format
2. Add model metadata in `LLMModel.kt`
3. Update UI in `ModelDownloadScreen.kt`

### Modifying Inference Parameters

Edit `LlamaInference.kt` and adjust the llama.cpp parameters in the native code.

### Custom UI Theme

Modify files in `app/src/main/java/com/localllm/app/ui/theme/`

## Performance Tips

1. **Use Quantized Models**: Q4 models are 3-4x smaller than FP16
2. **Adjust Threads**: More threads = faster, but uses more battery
3. **Reduce Context**: Smaller context = less memory
4. **Close Other Apps**: Free up RAM for inference

## Architecture Details

### Native Layer

- **CMakeLists.txt**: Configures llama.cpp build
- **llm_inference.cpp**: Implements model loading and inference
- **jni_bridge.cpp**: Exposes native functions to Kotlin

### Kotlin Layer

- **LlamaModel.kt**: JNI wrapper with native method declarations
- **LlamaInference.kt**: High-level inference API with coroutines

### Data Layer

- **Room Database**: Stores chats, messages, and model metadata
- **Repositories**: Abstract data access
- **ViewModels**: Manage UI state

### UI Layer

- **Jetpack Compose**: Modern declarative UI
- **Material3**: Latest Material Design
- **Navigation**: Type-safe navigation between screens

## Contributing

Contributions are welcome! Please ensure:
- Code follows Kotlin style guide
- Native code is memory-safe
- UI follows Material3 guidelines
- All features are tested on physical devices

## License

This project uses llama.cpp which is licensed under the MIT License.

## Acknowledgments

- [llama.cpp](https://github.com/ggerganov/llama.cpp) - Fast LLM inference
- [SmolChat-Android](https://github.com/shubham0204/SmolChat-Android) - Reference implementation
- HuggingFace - Model hosting

## Support

For issues and questions:
- Open an issue on GitHub
- Check existing issues for solutions
- Refer to llama.cpp documentation

## Roadmap

- [ ] Streaming token generation
- [ ] Model quantization on device
- [ ] Voice input/output
- [ ] Multi-modal models (vision)
- [ ] Model fine-tuning
- [ ] Export conversations

---

**Note**: This app requires significant device resources. Performance varies based on model size and device specifications.
