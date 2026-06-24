#!/bin/bash
# Build and deploy SeklysMorka APK to LieppOS source tree

set -e

APK_SRC="app/build/outputs/apk/debug/app-debug.apk"
APK_DEST="/mnt/Samsung-SSD/LieppOS/vendor/lieppos/apps/SeklysMorka/SeklysMorka.apk"
JAVA_17_HOME="${JAVA_17_HOME:-/usr/lib/jvm/java-17-openjdk}"

if [ ! -x "$JAVA_17_HOME/bin/java" ]; then
    echo "Error: JDK 17 not found at $JAVA_17_HOME"
    echo "Set JAVA_17_HOME to your JDK 17 path and rerun this script."
    exit 1
fi

export JAVA_HOME="$JAVA_17_HOME"
export PATH="$JAVA_HOME/bin:$PATH"

# Build
echo "Building APK with $($JAVA_HOME/bin/java -version 2>&1 | head -n 1)..."
./gradlew assembleDebug

# Check
if [ ! -f "$APK_SRC" ]; then
    echo "Error: APK not found at $APK_SRC"
    exit 1
fi

# Copy
cp "$APK_SRC" "$APK_DEST"
echo "Deployed to $APK_DEST"
