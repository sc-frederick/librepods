#!/usr/bin/env bash
# Turn the debug-only demo AirPods on or off in an installed debug build.
# Usage: scripts/demo-device.sh on|off [adb serial]
set -euo pipefail
state=${1:?usage: demo-device.sh on|off [serial]}
pkg=me.kavishdevar.librepods
adb_cmd=(adb)
[ -n "${2:-}" ] && adb_cmd+=(-s "$2")
case "$state" in on) value=true ;; off) value=false ;; *) echo "on or off" >&2; exit 2 ;; esac

prefs=shared_prefs/settings.xml
"${adb_cmd[@]}" shell am force-stop "$pkg"
current=$("${adb_cmd[@]}" shell run-as "$pkg" cat "$prefs" 2>/dev/null || true)
[ -z "$current" ] && current="<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map></map>"
updated=$(printf '%s' "$current" | sed -E 's#<boolean name="debug_demo_device" value="[a-z]+" />##; s#</map>#<boolean name="debug_demo_device" value="'"$value"'" /></map>#')
printf '%s' "$updated" | "${adb_cmd[@]}" shell run-as "$pkg" sh -c "'mkdir -p shared_prefs && cat > $prefs'"
echo "demo device $state"
