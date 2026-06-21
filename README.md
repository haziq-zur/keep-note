# keep-note

An Android notes application built with Gradle (Kotlin DSL), Java UI, and a C++ backend through JNI.

## Project Overview

- Module: `app`
- Package: `com.keep_note`
- Min SDK: 27
- Target/Compile SDK: 35
- Build system: Gradle Wrapper (9.2.1)
- NDK: 28.2.13676358
- CMake: 3.22.1

## Architecture

The app implements a clean three-layer architecture:

- **Frontend**: Android Activities, RecyclerView adapters, and view binding in Java
- **Backend**: Note CRUD operations and persistence implemented in C++ with JNI
- **Bridge**: JNI layer exposing 8 native methods to Java (`NoteManager`)

### Core Components

**Java Layer**:
- `MainActivity`: List view with search and delete UI
- `EditNoteActivity`: Create/edit note form
- `NoteAdapter`: RecyclerView adapter
- `NoteManager`: Thin JNI wrapper with Gson deserialization
- `Note`: Data model (Serializable for Intent extras)
- `DriveServiceHelper`: Google Drive API integration

**C++ Layer** (`native-lib.cpp`):
- `NativeNote` struct: id, title, content, timestamp
- Tab-delimited serialization for persistence
- JNI methods: `nativeLoadSerializedNotes`, `nativeSaveSerializedNotes`, `nativeCreateNote`, `nativeUpdateNote`, `nativeDeleteNote`, `nativeSearchNotes`, `nativeLoadNotesJson`, `nativeSearchNotesJson`
- File I/O with RAII safety, exception-safe deserialization
- UTF-8 string marshaling between Java and C++

## Features

- ✓ Create note with auto-generated UUID and timestamp
- ✓ Edit existing notes
- ✓ Delete notes with confirmation dialog
- ✓ List notes with latest updated first
- ✓ Full-text search by title and content (case-insensitive)
- ✓ Local persistence via C++ backend
- ✓ Google Drive integration for backup/upload
- ✓ Search UI with real-time filtering
- ✓ Long-press context menu for delete action

## Implementation Status

✓ **Complete**:
- JNI native library fully integrated with CMake
- C++ CRUD backend with 8 native methods
- Tab-delimited serialization with escape handling
- Java JNI wrapper (`NoteManager`) with Gson integration
- Full UI flow (create, edit, delete, search)
- Google Drive API integration
- Memory leak fixes (lifecycle-aware listeners, executor cleanup, binding nullification)
- Comprehensive test suite: 6 unit tests + 9 instrumentation tests (100% pass rate)
- Malformed input handling and exception safety

## Quality Assurance

### Tests

- **JUnit** (6 tests): Note model constructors, setters, initialization
- **AndroidTest** (9 tests): CRUD operations, persistence, search, special characters, malformed input
- **Test Coverage**: 100% pass rate

### Memory Leak Prevention

- Lifecycle-aware Google Play Services task listeners with `isFinishing()` / `isDestroyed()` guards
- ExecutorService properly shutdown in `onDestroy()`
- View binding nullification on activity destruction
- C++ RAII for file I/O and string management

## Prerequisites

- Windows, macOS, or Linux
- JDK 11+ (recommend Android Studio JBR)
- Android SDK API 27-35 installed
- NDK 28.2.13676358+ installed
- CMake 3.22.1+ installed
- Android Emulator (API 30+) or physical device
- `local.properties` configured with your Android SDK path

### Environment Setup

Set `JAVA_HOME` to your JDK installation:

**Windows**:
```powershell
setx JAVA_HOME "C:\Program Files\Android\Android Studio\jbr"
```

**macOS/Linux**:
```bash
export JAVA_HOME=/path/to/jdk
```

## Build

From the repository root:

### Windows

```powershell
.\gradlew.bat build
```

### macOS/Linux

```bash
./gradlew build
```

## Run Tests

### Unit Tests
```powershell
.\gradlew.bat testDebugUnitTest
```

### Instrumentation Tests (requires emulator/device)
```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## Build Debug APK

```powershell
.\gradlew.bat assembleDebug
```

Generated APK location:
- `app/build/outputs/apk/debug/app-debug.apk`

## Install and Run on Emulator

```powershell
.\gradlew.bat installDebug
adb shell am start -n com.keep_note/.MainActivity
```

Or in one command:
```powershell
.\gradlew.bat installDebug; adb shell am start -n com.keep_note/.MainActivity
```

## Clean Build

```powershell
.\gradlew.bat clean build
```

## Project Structure

```
app/
  src/
    main/
      cpp/
        native-lib.cpp          # C++ backend with JNI methods
      java/com/keep_note/
        MainActivity.java        # List view with search
        EditNoteActivity.java    # Create/edit form
        NoteAdapter.java         # RecyclerView adapter
        NoteManager.java         # JNI wrapper
        Note.java                # Data model
        DriveServiceHelper.java   # Google Drive API
    test/
      NoteTest.java             # JUnit tests
    androidTest/
      NoteManagerInstrumentedTest.java  # Instrumentation tests
    res/
      layout/
        activity_main.xml
        activity_edit_note.xml
      menu/
        activity_main_menu.xml
  build.gradle.kts
  CMakeLists.txt

## Troubleshooting

### CMake not found
Ensure NDK and CMake are installed via Android SDK Manager. Verify `cmake.version` in `app/build.gradle.kts`.

### JAVA_HOME not recognized
Set the user-level environment variable, not just shell-local. Verify with `java -version` after setting.

### Emulator not starting
Ensure virtualization is enabled in BIOS. Check Android Emulator SDK is installed and RAM allocation is adequate.

### APK installation fails
Ensure `adb` recognizes your device/emulator with `adb devices`. Uninstall previous build: `adb uninstall com.keep_note`.

### Tests fail with file not found
Tests use app internal storage. Ensure emulator/device has sufficient free space and permissions are granted.

## Notes for Developers

- C++ string operations use `std::string` RAII for safety; all JNI strings are released in `toUtf8String()`.
- Tab-delimited format allows embedded newlines and tabs via escape sequences (`\\t`, `\\n`).
- SearchView listener is not explicitly cleared; activity lifecycle guards prevent stale callbacks.
- DriveServiceHelper executor is shut down in MainActivity.onDestroy() to prevent thread leaks.

## License

This project is provided as-is. Modify and distribute freely.

