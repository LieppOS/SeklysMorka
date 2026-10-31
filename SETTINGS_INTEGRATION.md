# Settings Menu Integration

## How it works

AOSP/LineageOS Settings app scans all installed apps for `com.android.settings.action.EXTRA_SETTINGS` intent filter and dynamically adds matching entries to the Settings dashboard.

System priv-apps with this intent filter appear reliably without modifying the Settings app source.

## What to add to AndroidManifest.xml

On the main activity, add a second intent filter + meta-data (keep the LAUNCHER filter too):

```xml
<activity android:name=".ui.SettingsActivity"
    android:exported="true"
    android:label="@string/app_name">

    <!-- App drawer entry -->
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>

    <!-- Settings menu injection -->
    <intent-filter>
        <action android:name="com.android.settings.action.EXTRA_SETTINGS" />
    </intent-filter>
    <meta-data
        android:name="com.android.settings.category"
        android:value="com.android.settings.category.ia.homepage" />
    <meta-data
        android:name="com.android.settings.summary"
        android:resource="@string/settings_summary" />
    <meta-data
        android:name="com.android.settings.icon"
        android:resource="@drawable/ic_settings_icon" />
    <meta-data
        android:name="com.android.settings.order"
        android:value="ORDER_NUMBER" />
</activity>
```

## Meta-data keys

| Key | Value | Purpose |
|-----|-------|---------|
| `com.android.settings.category` | `com.android.settings.category.ia.homepage` | Places entry on the top-level Settings screen |
| `com.android.settings.summary` | `@string/...` resource | Subtitle text shown under the title |
| `com.android.settings.icon` | `@drawable/...` resource | Icon shown in Settings list (24dp vector, use `?android:attr/colorControlNormal` tint) |
| `com.android.settings.order` | integer string | Position in the list. Higher = further down. Built-in entries range from -120 to ~10 |

## Order values — current layout

Built-in AOSP entries (approximate):

| Entry | Order |
|-------|-------|
| Network & Internet | -120 |
| Connected devices | -110 |
| Apps | -90 |
| Notifications | -80 |
| Battery | -60 |
| Storage | -50 |
| Sound & vibration | -40 |
| Display | -30 |
| Accessibility | -10 to 10 |
| Safety & Emergency | ~15 |
| System | ~20 |
| About phone | ~30 |

Custom apps (injected, with gaps between each):

| Entry | Order |
|-------|-------|
| **SeklysMorka** | **40** |
| **TinyScreen** | **50** |

Injected entries from different packages automatically get visual separators (gaps).

## Checklist for adding a new app to Settings

1. Add the `EXTRA_SETTINGS` intent filter to the main activity in `AndroidManifest.xml`
2. Add all 4 meta-data entries (category, summary, icon, order)
3. Create a 24dp vector drawable icon in `res/drawable/`
4. Add a `settings_summary` string in `res/values/strings.xml`
5. Build as system priv-app and include in ROM

## Fallback: direct Settings XML modification

If injected gaps/positioning don't look right on the specific LineageOS build, add entries directly to `packages/apps/Settings/res/xml/top_level_settings.xml` in the ROM source tree.
