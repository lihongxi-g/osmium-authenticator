#!/usr/bin/env bash
# Use a fresh app process for each fixture and copy its frames immediately.
set -euo pipefail

out=render-frames
package=com.safekey.authenticator
fixture="$package.ui.components.TopBarRenderingTest"
runner="$package.test/androidx.test.runner.AndroidJUnitRunner"
mkdir -p "$out"
timeout 90 adb install -t app/build/outputs/apk/debug/app-debug.apk
timeout 90 adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

pull_frames() {
    timeout 60 adb pull "/sdcard/Android/data/$package/files/top-bar/." "$out"
}

methods=(
    arabicLanguageChoiceAndBackButtonWorkAt320dpWithLargeText
    pinKeypadKeepsNumericOrderInArabicLayout
    backdropFadesAcrossTheBarEdgeIntoThePage
    scrollingRendersASoftEdgeOnlyWhenBlurIsEnabled
    settingsPreviewUpdatesAsItsRadiusChanges
    fixedPaletteMatchesReferenceAndWallpaperColorsStillUseAndroid
)

for method in "${methods[@]}"; do
    printf '\n== %s ==\n' "$method"
    timeout 30 adb shell am force-stop "$package"
    if ! timeout 150 adb shell am instrument -w -r -e class "$fixture#$method" "$runner" | tee "$out/$method.txt"; then
        timeout 30 adb logcat -b crash -d > "$out/android-crash.txt" 2>&1 || true
        pull_frames || true
        exit 1
    fi
    pull_frames
    grep -Eq '^OK \(1 test\)[[:space:]]*$' "$out/$method.txt"
done
