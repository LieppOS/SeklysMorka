#!/bin/bash
# Install SeklysMorka into LineageOS source tree for building as a system priv-app
#
# Usage:
#   ./install.sh /path/to/lineageos/source
#
# Then build LineageOS normally (mka bacon / brunch device)

LINEAGE_ROOT="$1"

if [ -z "$LINEAGE_ROOT" ]; then
    echo "Usage: ./install.sh /path/to/lineageos/source"
    exit 1
fi

if [ ! -d "$LINEAGE_ROOT/build/make" ] && [ ! -d "$LINEAGE_ROOT/build/core" ]; then
    echo "Error: doesn't look like a LineageOS/AOSP source tree"
    exit 1
fi

APK="app/build/outputs/apk/debug/app-debug.apk"
if [ ! -f "$APK" ]; then
    echo "APK not found. Run ./gradlew assembleDebug first."
    exit 1
fi

DEST="$LINEAGE_ROOT/packages/apps/SeklysMorka"
mkdir -p "$DEST"

echo "=== Copying APK ==="
cp "$APK" "$DEST/SeklysMorka.apk"

echo "=== Creating Android.bp ==="
cat > "$DEST/Android.bp" << 'EOF'
android_app_import {
    name: "SeklysMorka",
    apk: "SeklysMorka.apk",
    privileged: true,
    certificate: "platform",
    dex_preopt: {
        enabled: false,
    },
    required: ["privapp-permissions-seklysmorka.xml"],
}

prebuilt_etc {
    name: "privapp-permissions-seklysmorka.xml",
    src: "privapp-permissions-seklysmorka.xml",
    sub_dir: "permissions",
}
EOF

echo "=== Copying permissions XML ==="
cp privapp-permissions-seklysmorka.xml "$DEST/"

echo ""
echo "=== Done ==="
echo ""
echo "Files placed in: $DEST"
echo ""
echo "Now add SeklysMorka to your device makefile. Add this line to"
echo "your device .mk file (e.g. device/<vendor>/<device>/device.mk):"
echo ""
echo '  PRODUCT_PACKAGES += SeklysMorka'
echo ""
echo "Then rebuild: brunch <device> or mka bacon"
