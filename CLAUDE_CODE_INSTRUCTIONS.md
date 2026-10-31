Build the Android app described in SEKLYSMORKA_SPEC.md in this directory.

Read SEKLYSMORKA_SPEC.md fully before writing any code.

Requirements:
- Native Android, Kotlin, compile SDK 36, min SDK 26, target SDK 34
- Package: com.seklysmorka.remote
- Gradle Kotlin DSL (build.gradle.kts)
- Room database, Coroutines, ViewBinding, Material 3
- Must compile with `./gradlew assembleDebug`
- Include install.sh and privapp-permissions-seklysmorka.xml in project root
- All 16 commands from the spec must be implemented
- System privileged app — use direct API calls, no permission workarounds, no reflection hacks
- Every command must send an SMS reply back to the sender

Do not skip or stub any command implementation. Every command must have real working logic.

After building, run `./gradlew assembleDebug` and fix any compilation errors until it builds cleanly.
