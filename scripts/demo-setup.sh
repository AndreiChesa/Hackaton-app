#!/usr/bin/env bash
# Prepares a phone or emulator for the Foreground demo: install, the gray-screen grant over adb, a summary.
# Usage: scripts/demo-setup.sh [-s SERIAL] [-a APK] [-f] [-g] [-r] [-h]
#   -s SERIAL  device serial (default: the only connected device; ANDROID_SERIAL also works)
#   -a APK     install this APK instead of running ./gradlew installDebug
#   -f         fresh run: uninstall the app first, so all its data goes and onboarding starts again
#   -g         also grant every permission over adb, for fast rehearsals (default: you allow them in the app's setup)
#   -r         reset only: Do Not Disturb off, gray screen off, no install, no grants
# Location is never granted: it is only for "I'm here" on the map, which the demo does not show.
set -euo pipefail

PACKAGE="com.example.wellness_phone"
MAIN_SCREEN="$PACKAGE/.MainActivity"
MIN_SDK=35
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

serial="${ANDROID_SERIAL:-}"
apk=""
reset_only=0
fresh=0
grant_all=0
done_lines=""
warn_lines=""

usage() {
    sed -n '2,9p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
}

while getopts "s:a:fgrh" option; do
    case "$option" in
        s) serial="$OPTARG" ;;
        a) apk="$OPTARG" ;;
        f) fresh=1 ;;
        g) grant_all=1 ;;
        r) reset_only=1 ;;
        h) usage; exit 0 ;;
        *) usage >&2; exit 2 ;;
    esac
done

die() { echo "ERROR: $*" >&2; exit 1; }
note_done() { done_lines="${done_lines}  [ok]   $1"$'\n'; }
note_warn() { warn_lines="${warn_lines}  [warn] $1"$'\n'; }

command -v adb >/dev/null 2>&1 || die "adb not found. Install Android platform-tools and put adb on PATH."

pick_device() {
    local listed count
    if [ -n "$serial" ]; then
        listed="$(adb devices | awk -v s="$serial" '$1 == s && $2 == "device" { print $1 }')"
        [ -n "$listed" ] || die "Device '$serial' is not connected and authorised. Check 'adb devices'."
        return
    fi
    listed="$(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')"
    count="$(printf '%s' "$listed" | grep -c . || true)"
    [ "$count" -ge 1 ] || die "No device found. Plug in the phone, unlock it, accept the USB debugging prompt."
    [ "$count" -eq 1 ] || die "More than one device connected. Pass one: scripts/demo-setup.sh -s SERIAL"$'\n'"$listed"
    serial="$listed"
}

device() { adb -s "$serial" "$@"; }

# Runs a command that must work; stops the script otherwise.
required() {
    local label="$1"
    shift
    "$@" || die "$label failed."
    note_done "$label"
}

# Runs a command that may not work on every Android version; a failure only prints a warning.
best_effort() {
    local label="$1"
    shift
    if "$@" >/dev/null 2>&1; then
        note_done "$label"
    else
        note_warn "$label did not work (best-effort). Do it by hand, see the list below."
    fi
}

package_installed() { device shell pm list packages "$PACKAGE" | grep -q "^package:$PACKAGE\$"; }

appop_allowed() { device shell appops get "$PACKAGE" "$1" 2>/dev/null | grep -qi "allow"; }

permission_granted() { device shell dumpsys package "$PACKAGE" | grep -q "$1: granted=true"; }

check_sdk() {
    local sdk
    sdk="$(device shell getprop ro.build.version.sdk | tr -d '\r')"
    [ "$sdk" -ge "$MIN_SDK" ] || die "Device is API $sdk, the app needs API $MIN_SDK or higher."
    note_done "Device API level $sdk"
}

uninstall_app() {
    if ! package_installed; then
        note_done "Fresh run: the app was not installed"
        return
    fi
    required "Fresh run: uninstalled the app and its data" device uninstall "$PACKAGE"
}

install_app() {
    if [ -n "$apk" ]; then
        [ -f "$apk" ] || die "APK not found: $apk"
        required "Installed $apk" device install -r -t "$apk"
        return
    fi
    # Gradle installs on the device named by ANDROID_SERIAL.
    required "Built and installed the debug app (./gradlew installDebug)" \
        env ANDROID_SERIAL="$serial" bash "$REPO_ROOT/gradlew" -p "$REPO_ROOT" installDebug
}

# The app has no screen for this one and the gray screen needs it on this build, so it is always granted here.
grant_gray_screen() {
    package_installed || die "$PACKAGE is not installed."
    best_effort "Gray-screen fallback (WRITE_SECURE_SETTINGS)" device shell pm grant "$PACKAGE" android.permission.WRITE_SECURE_SETTINGS
    best_effort "Screen stays on while charging (svc power stayon usb)" device shell svc power stayon usb
}

# Only with -g: what the user otherwise allows on the setup's "Permissions" step.
grant_setup_permissions() {
    best_effort "Usage access (appops GET_USAGE_STATS)" device shell appops set "$PACKAGE" GET_USAGE_STATS allow
    best_effort "Draw over other apps (appops SYSTEM_ALERT_WINDOW)" device shell appops set "$PACKAGE" SYSTEM_ALERT_WINDOW allow
    best_effort "Notifications (POST_NOTIFICATIONS)" device shell pm grant "$PACKAGE" android.permission.POST_NOTIFICATIONS
    best_effort "Do Not Disturb access (cmd notification allow_dnd)" device shell cmd notification allow_dnd "$PACKAGE"
    best_effort "Full-screen notifications (appops USE_FULL_SCREEN_INTENT)" device shell appops set "$PACKAGE" USE_FULL_SCREEN_INTENT allow
    best_effort "Battery optimisation off (deviceidle whitelist)" device shell dumpsys deviceidle whitelist "+$PACKAGE"
}

# The commands above can exit 0 without changing anything, so read the state back where adb can.
verify_gray_screen_grant() {
    permission_granted android.permission.WRITE_SECURE_SETTINGS || note_warn "WRITE_SECURE_SETTINGS is not granted."
}

verify_setup_grants() {
    appop_allowed GET_USAGE_STATS || note_warn "Usage access is not allowed after the grant."
    appop_allowed SYSTEM_ALERT_WINDOW || note_warn "Draw over other apps is not allowed after the grant."
    permission_granted android.permission.POST_NOTIFICATIONS || note_warn "Notifications permission is not granted."
}

reset_display() {
    best_effort "Do Not Disturb off (cmd notification set_dnd off)" device shell cmd notification set_dnd off
    best_effort "Gray screen off (color correction disabled)" \
        device shell settings put secure accessibility_display_daltonizer_enabled 0
}

open_app() {
    device shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1 || true
    best_effort "Opened Foreground" device shell am start -n "$MAIN_SCREEN"
}

print_summary() {
    echo
    echo "=== Done on $serial ==="
    printf '%s' "$done_lines"
    if [ -n "$warn_lines" ]; then
        echo
        echo "Warnings:"
        printf '%s' "$warn_lines"
    fi
}

print_manual_steps() {
    cat <<'MANUAL'

Do by hand on the phone (adb cannot do these):
  1. Install the app you will open on stage (YouTube or Chrome) and open it once, so it is past its first-run screens.
  2. Foreground is open. After a fresh install it starts with the setup: tick that app under
     "Which apps take your time?", add one or two tasks of your own under "Your first activities",
     and pick a time for the bedtime.
  3. On "Permissions", top to bottom, tap "Allow" and come back to the app each time: usage access,
     notifications, display over other apps, Do Not Disturb access; for "Location while using the app"
     tap "Not now"; then battery. Each card then says "Allowed". "Continue", then "Start".
     (With -g these are already allowed.) If a switch is grayed out: App info, three-dot menu,
     "Allow restricted settings".
  4. Open the demo controls: Profile, "About and privacy", press and hold the "Version" line. Tap
     "Load demo data (usage, tasks, streak)" (after an earlier run: "Back to real time",
     then "Clear demo data" first).
  5. Turn Do Not Disturb off, set brightness, switch on the hotspot as the network fallback.
Then follow docs/demo-script.md.
MANUAL
}

pick_device
echo "Using device: $serial"
check_sdk

if [ "$reset_only" -eq 1 ]; then
    reset_display
    print_summary
    exit 0
fi

if [ "$fresh" -eq 1 ]; then uninstall_app; fi
install_app
grant_gray_screen
verify_gray_screen_grant
if [ "$grant_all" -eq 1 ]; then
    grant_setup_permissions
    verify_setup_grants
fi
reset_display
open_app
print_summary
print_manual_steps
