# ⚡ ULTRON — Sovereign AI Android Assistant

> Complete, production-ready, dark sci-fi voice assistant application built natively with **Kotlin**, **Jetpack Compose**, and **Gradle**.

---

## 🌟 Core Features

1. **Continuous Wake-Word & Multilingual STT:**
   - Speech-to-Text supporting **English (`en-US`)** and **Bengali (`bn-BD` / বাংলা)**.
   - Continuous listening loop with auto-restart on speech timeouts.
   - Real-time RMS dB sound level capture for audio-reactive UI animations.
   - Spots wake phrases: `"Ultron"`, `"Hey Ultron"`, `"আলট্রন"`, `"এই আলট্রন"`.

2. **Modular AI Brain & API Integration:**
   - **Google Gemini API** (`gemini-2.5-flash`, configurable in Settings) integration.
   - **Groq API** (`llama-3.1-8b-instant`, configurable in Settings) high-speed inference integration.
   - API keys loaded securely from `local.properties` via `BuildConfig` with optional runtime overrides saved in Jetpack DataStore.

3. **Vocal Output (TTS Engine):**
   - Native Android `TextToSpeech` with pitch and speech rate tuned to Ultron's sci-fi persona.
   - Multilingual synthesis supporting English and Bengali.
   - High-fidelity custom voice API support (**ElevenLabs** streaming & playback).

4. **Device Automation & Action Engine:**
   - Launch Apps: YouTube, WhatsApp, Facebook, Chrome, Camera, Settings.
   - Make Direct Phone Calls (`Intent.ACTION_CALL` / `ACTION_DIAL`).
   - Send SMS & WhatsApp text messages.
   - Toggle Hardware & Settings: Flashlight/Torch (`CameraManager`), WiFi, Bluetooth, Volume Up/Down.
   - Web Search queries dispatched automatically.

5. **Modern Dark Sci-Fi UI (Ultron Theme):**
   - Edge-to-edge pitch-black and crimson-neon theme.
   - Interactive **Glowing Energy Core (Orb)**: audio reactive with RMS amplitude pulse, rotating tech dial rings, and status transitions.
   - Real-time HUD telemetry, live STT streaming transcript, and monospace command logs.
   - Background **Foreground Service** (`UltronVoiceService`) with notification channel controls.

6. **CI/CD Ready:**
   - Comprehensive **GitHub Actions** workflow (`.github/workflows/android.yml`) for linting, testing, and assembling debug APKs.

---

## 📂 Project Structure

```
Ultron/
├── .github/workflows/
│   └── android.yml                   # GitHub Actions CI/CD workflow
├── gradle/
│   ├── libs.versions.toml             # Version Catalog (Gradle 8+, Compose, OkHttp)
│   └── wrapper/gradle-wrapper.properties
├── app/
│   ├── build.gradle.kts               # App build script with BuildConfig key injection
│   ├── proguard-rules.pro             # Proguard obfuscation & keep rules
│   └── src/main/
│       ├── AndroidManifest.xml        # Audio, Phone, SMS, Camera & Service permissions
│       ├── java/com/ultron/assistant/
│       │   ├── UltronApplication.kt   # Application entry & notification channel setup
│       │   ├── di/
│       │   │   └── AppContainer.kt    # Dependency injection container
│       │   ├── data/
│       │   │   ├── model/
│       │   │   │   ├── ActionCommand.kt # Structured actions (App, Call, SMS, Settings)
│       │   │   │   └── UltronState.kt   # UI state, languages, and statuses
│       │   │   ├── remote/
│       │   │   │   ├── LLMClient.kt     # Common interface for AI providers
│       │   │   │   ├── GeminiClient.kt  # Google Gemini 2.5 Flash client
│       │   │   │   ├── GroqClient.kt    # Groq Llama 3.1 API client
│       │   │   │   └── ElevenLabsClient.kt # ElevenLabs custom voice TTS
│       │   │   └── repository/
│       │   │       ├── PreferencesRepository.kt # DataStore settings, models & keys
│       │   │       └── UltronRepository.kt      # Assistant coordinator
│       │   ├── domain/
│       │   │   ├── audio/
│       │   │   │   ├── SpeechRecognitionManager.kt # Multilingual STT & RMS pulse
│       │   │   │   └── TextToSpeechManager.kt      # Android & ElevenLabs TTS
│       │   │   ├── action/
│       │   │   │   └── DeviceActionHandler.kt      # Device intent dispatcher
│       │   │   └── parser/
│       │   │       └── CommandParser.kt            # Fast regex & LLM action JSON parser
│       │   ├── service/
│       │   │   └── UltronVoiceService.kt           # Foreground continuous mic service
│       │   └── ui/
│       │       ├── MainActivity.kt                 # Compose UI & permissions
│       │       ├── theme/
│       │       │   ├── Color.kt, Theme.kt, Type.kt # Sci-fi styling
│       │       ├── viewmodel/
│       │       │   └── UltronViewModel.kt          # MVI-style ViewModel
│       │       └── components/
│       │           ├── GlowingOrb.kt               # Animated audio-reactive energy orb
│       │           ├── SciFiHud.kt                 # Telemetry HUD header
│       │           ├── CommandLogList.kt           # Command history & actions
│       │           └── SettingsDialog.kt           # In-app settings & API key overrides
│       └── res/
│           ├── values/{strings,colors,themes}.xml
│           └── drawable/ & mipmap-anydpi-v26/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── local.properties.example
└── README.md
```

---

## 🔑 API Key Configuration

Create a `local.properties` file in the project root:

```properties
sdk.dir=/path/to/Android/sdk

# API Keys
GEMINI_API_KEY=AIzaSy...
GROQ_API_KEY=gsk_...
ELEVENLABS_API_KEY=...
```

> **Note:** You can also dynamically enter or change API keys directly within the app using the in-app **Settings Dialog** (gear icon in the top right).

---

## 🛠️ Building & Running

### Using Gradle Wrapper:
```bash
# Build Debug APK
./gradlew assembleDebug

# Output APK path:
# app/build/outputs/apk/debug/app-debug.apk
```

### GitHub Actions CI/CD:
Push your code to `main` or `develop`. The workflow in `.github/workflows/build.yml` will automatically build the project and upload the compiled APK as an artifact.
