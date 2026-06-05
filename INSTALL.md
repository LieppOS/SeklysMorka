# SeklysMorka — Installation Guide

## Prerequisites

- LineageOS source tree fully synced and ready to build
- Android SDK installed on your machine (for building the APK)
- Java 17

## Quick Deploy

From the `SeklysMorka` project directory:

```bash
./deploy.sh
```

This builds the APK and copies it to `vendor/lieppos/apps/SeklysMorka/SeklysMorka.apk` in the LieppOS source tree.

## Step 1: Build the APK

From the `SeklysMorka` project directory:

```bash
./gradlew assembleDebug
```

The APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## Step 2: Create the app directory in the LineageOS source tree

Inside your LineageOS source root, create a directory for the app:

```bash
mkdir -p packages/apps/SeklysMorka
```

## Step 3: Copy files into the LineageOS tree

Copy these three files into `packages/apps/SeklysMorka/`:

1. **The APK** — rename it to `SeklysMorka.apk`:
   ```bash
   cp /path/to/SeklysMorka/app/build/outputs/apk/debug/app-debug.apk packages/apps/SeklysMorka/SeklysMorka.apk
   ```

2. **The privileged permissions whitelist** — this tells the system which privileged permissions the app is allowed to use:
   ```bash
   cp /path/to/SeklysMorka/privapp-permissions-seklysmorka.xml packages/apps/SeklysMorka/
   ```

3. **The build system module file** — create `packages/apps/SeklysMorka/Android.bp` with this content:

   ```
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
   ```

   What this does:
   - `android_app_import` — tells the build system to include a prebuilt APK
   - `privileged: true` — installs to `/system/priv-app/` instead of `/system/app/`
   - `certificate: "platform"` — re-signs the APK with the platform key, giving it system-level trust
   - `required` — ensures the permissions XML is always installed alongside the APK
   - `prebuilt_etc` — installs the permissions XML to `/system/etc/permissions/`

## Step 4: Add the app to your device build

Open your device makefile. This is usually located at:

```
device/<vendor>/<codename>/device.mk
```

For example, `device/google/sunfish/device.mk` or `device/xiaomi/vayu/device.mk`.

Add this line anywhere in the file (near other `PRODUCT_PACKAGES` lines is fine):

```makefile
PRODUCT_PACKAGES += SeklysMorka
```

This tells the build system to include SeklysMorka in the final ROM image.

## Step 5: Build LineageOS

```bash
source build/envsetup.sh
brunch <device>
```

Replace `<device>` with your device codename (e.g. `sunfish`, `vayu`, etc.).

## Where things end up after flashing

On the device, the build system places the files at:

| File | Location on device |
|---|---|
| APK | `/system/priv-app/SeklysMorka/SeklysMorka.apk` |
| Permissions whitelist | `/system/etc/permissions/privapp-permissions-seklysmorka.xml` |

Because the app is platform-signed and in `priv-app`, it automatically gets all declared permissions — no runtime permission dialogs.

## First launch

1. Open **SeklysMorka** from the app drawer
2. Set a **Master PIN** — this is required for reboot and wipe commands
3. Add **Authorized Contacts** — use E.164 phone number format (e.g. `+37061234567`)
4. Toggle the **Service** on
5. Optionally enable **Test Mode** — commands will be parsed and logged but not actually executed, useful for verifying trigger phrases work correctly

## Updating the app

1. Make changes to the SeklysMorka source code
2. Rebuild: `./gradlew assembleDebug`
3. Copy the new APK over the old one in `packages/apps/SeklysMorka/SeklysMorka.apk`
4. Rebuild LineageOS and flash
