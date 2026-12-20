# 📱 BCS Guru

A comprehensive offline BCS (Bangladesh Civil Service) exam preparation app for Android. Features practice tests, smart study routines, OMR sheet generation/scanning, question paper PDF generation, and AI-powered explanations — all offline.

![Android](https://img.shields.io/badge/Android-24%2B-brightgreen)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-blue)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM_2024-purple)
![License](https://img.shields.io/badge/License-MIT-yellow)

## ✨ Features

- **16,000+ MCQ questions** across all BCS subjects
- **Offline TTS** — Bengali text-to-speech for explanations
- **Smart Study** — adaptive learning with spaced repetition
- **OMR Sheet Generator & Scanner** — single/multi-page, 200+ questions, QR-authenticated
- **Question Paper PDF Generator** — customizable exam papers
- **Smart Notifications** — calendar-aware study reminders
- **Dynamic Home Screen** — widgets, stories, and daily dose
- **Dark Mode & AMOLED** themes
- **Multi-language** — Bangla & English

## 🏗️ Architecture

```
bcsguru/
├── app/src/main/java/isr/offlineproject/bcsguru/
│   ├── model/          # Data models (Question, UserSettings, etc.)
│   ├── repository/     # Data repositories
│   ├── viewmodel/      # ViewModels (QuestionViewModel)
│   ├── ui/screens/     # Compose screens
│   ├── ui/components/  # Reusable Compose components
│   ├── ui/theme/       # Theme, fonts, colors
│   ├── service/        # TTS, notifications, smart routine
│   ├── omr/            # OMR sheet detection engine
│   └── utils/          # Utilities (PDF, TTS helpers, etc.)
├── tools/              # Python development tools
├── scripts/            # Build & generation scripts
├── topics/             # Question topic processing
└── app/build.gradle.kts
```

## 🚀 Quick Start

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or later
- JDK 11+
- Android SDK 37

### Build
```bash
# Debug build
./gradlew :app:assembleDebug

# Release build
./gradlew :app:assembleRelease
```

### Run Development Tools
```bash
# Interactive menu
./run.sh

# Quick commands
./run.sh version      # Version manager GUI
./run.sh build-debug  # Build debug APK
./run.sh quality      # Quality check
./run.sh help         # Show all tools
```

## 🛠️ Development Tools

| Tool | Command | Description |
|------|---------|-------------|
| Version Manager | `./run.sh version` | Bump versions, build APKs, scan ProGuard rules |
| Quality Check | `./run.sh quality` | Validate question data |
| DB Generator | `./run.sh db` | Generate seeded database |
| Image Converter | `./run.sh webp` | Convert images to WebP |
| Grammar Builder | `./run.sh grammar` | Generate grammar questions |
| MCQ Generator | `./run.sh quiz` | Web-based MCQ generator |
| Database Analyzer | `./run.sh dbgui` | Inspect database contents |

See `tools/README.md` for full documentation.

## 📦 APK Size

After removing bundled voice models, the APK is ~127MB:
- Question database: ~66MB
- Dictionary: ~4.5MB
- App code + resources: ~56MB

## 🔧 ProGuard / R8

ProGuard rules are in `app/proguard-rules.pro`. Use the Version Manager's auto-scan feature to detect new rules needed:

```bash
./run.sh version
# → ProGuard tab → "Scan Sources" button
```

## 📄 License

MIT License — see [LICENSE](LICENSE) for details.

---

Built with ❤️ for Bangladesh Civil Service aspirants.
