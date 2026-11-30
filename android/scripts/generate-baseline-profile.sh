#!/usr/bin/env bash
# Regenerate app/src/main/baseline-prof.txt from a real run of the app.
#
# A baseline profile lists the classes and methods the app uses at startup and on its main
# screens. It ships inside the APK and Android compiles those methods ahead of time at
# install, so the first launches don't run interpreted.
#
# Usage: scripts/generate-baseline-profile.sh [adb serial]
# Needs a device or emulator on Android 13+. Set JOURNEY to a command that drives the app
# through its screens, or leave it unset and use the app by hand when asked.
set -euo pipefail
cd "$(dirname "$0")/.."
pkg=me.kavishdevar.librepods
activity=$pkg/.presentation.activities.MainActivity
adb_cmd=(adb)
[ -n "${1:-}" ] && adb_cmd+=(-s "$1")

# Record from the debug build: its classes and methods have their source names, which is
# what profile rules need. R8 maps the rules to the minified names when it packages a
# release or benchmark APK. (A profile recorded from a minified build names merged and
# renamed classes and matches nothing in the next build.)
./gradlew :app:assembleFossDebug
"${adb_cmd[@]}" install -r -d app/build/outputs/apk/foss/debug/app-foss-debug.apk

"${adb_cmd[@]}" shell am force-stop "$pkg"
"${adb_cmd[@]}" shell cmd package compile --reset "$pkg" >/dev/null

save_profile() {
    "${adb_cmd[@]}" shell am broadcast -a androidx.profileinstaller.action.SAVE_PROFILE \
        "$pkg/androidx.profileinstaller.ProfileInstallReceiver" >/dev/null
    sleep 2
}

# Cold starts mark the startup methods.
for _ in 1 2 3 4 5; do
    "${adb_cmd[@]}" shell am force-stop "$pkg"
    "${adb_cmd[@]}" shell am start -W -n "$activity" >/dev/null
    sleep 4
    save_profile
done

if [ -n "${JOURNEY:-}" ]; then
    bash -c "$JOURNEY"
else
    echo "Use the app now: switch listening modes, open AirPods settings, scroll, open"
    echo "Settings and Appearance, go back. Press Enter when done."
    read -r
fi
save_profile

"${adb_cmd[@]}" shell pm dump-profiles --dump-classes-and-methods "$pkg" >/dev/null
out=app/src/main/baseline-prof.txt
"${adb_cmd[@]}" shell cat "/data/misc/profman/$pkg-primary.prof.txt" | tr -d '\r' |
    # Lambdas and other compiler-made classes get new names on every build.
    grep -v -e '\$\$ExternalSyntheticLambda' -e '\$\$Lambda' -e 'LiveLiterals' |
    LC_ALL=C sort -u > "$out"
echo "wrote $(wc -l < "$out") rules to $out"
