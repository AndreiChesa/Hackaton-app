# A0 spike (issue #2)

Debug-only screen "A0 Spike" (second launcher icon). It never ships in release builds.

## Install

```bash
bash gradlew installDebug
```

`installDebug` goes over adb, which usually does NOT trigger "restricted settings". To test criterion 1 the way the demo phone will get the real build, also do a file-based install: build with `bash gradlew assembleDebug`, copy `app/build/outputs/apk/debug/app-debug.apk` to the phone (cable, cloud drive or chat), open it from the file manager and install. Uninstall the adb copy first. (`assembleRelease` only produces an unsigned APK, so use the debug one.)

Open **A0 Spike** on the phone. Each card shows a status line that refreshes when you come back to the screen.

## Test procedure

### 1. Usage access
1. Card 1, "Open usage access settings", turn on the app.
2. If the toggle is blocked: Settings, Apps, Foreground (debug), three-dot menu, **Allow restricted settings**, then retry.
3. Back in the app the status must say `granted: true`.
4. Open another app first, then lock and unlock the phone, return and tap "Query last 60 s". The whole sequence must fit inside 60 s. Pass: the card says `PASS` and lists a package other than this app, plus SCREEN_INTERACTIVE / KEYGUARD events (API 28+). A list with only this app is a fail.

### 2. Overlay launch
1. "Open overlay permission", allow "Display over other apps".
2. Tap "Launch overlay in 10 s", press Home and open another app (e.g. a browser).
3. Pass: "A0 spike overlay" appears full screen over that app. Check `OVERLAY_SHOWN` in the log; `OVERLAY_START_CALLED` without `OVERLAY_SHOWN` or with `OVERLAY_START_FAILED` means blocked.
4. Variant: "Variant: small overlay window, then launch" does the same but first shows a small red window (needs the overlay permission) and then starts the activity. On Android 15+ record both results separately; the variant is the one the real app can rely on if only it works.
5. Control run: turn "Display over other apps" OFF and repeat steps 2 and 4. It should be blocked. If it still launches, the pass is not caused by the permission and the result says nothing about it. Turn it back on afterwards.
6. Fallback: allow notifications ("Allow notifications" in this card; the card shows the state) and check `canUseFullScreenIntent` is true (API 34+; it can be revoked for apps not installed from a store, use "Full-screen intent permission"). Tap the fallback button and LOCK the phone within 10 s. A full-screen intent only launches the activity when the screen is off or locked; with the screen on in another app Android shows a heads-up notification instead, which is expected and not a failure of the fallback.

### 3. Grayscale
1. "Open Do Not Disturb access", allow the app.
2. API 35+: "Zen rule grayscale ON". Pass: the whole screen turns gray. "OFF" restores it. The card prints the rule read back (enabled, state, grayscale effect); `grayscale effect=false` or a missing rule means the platform ignored it even if the screen call succeeded. The activity declares the `AUTOMATIC_ZEN_RULE` intent filter, so a rejection is not caused by the manifest.
3. If it does not (or API below 35), use the fallback:
   ```bash
   adb shell pm grant com.example.wellness_phone android.permission.WRITE_SECURE_SETTINGS
   ```
   Then "Fallback: color correction ON / OFF". Record which path worked.

### 4. Service survival (30 min, screen off)
1. Card 4: "Allow notifications" (API 33+), then "Request battery optimisation exemption" and allow. Status must say `ignored: true`. Also open the phone's own battery settings for this app (Settings, Apps, Foreground, Battery; names differ per maker, look for "Unrestricted", "Allow background activity", "Autostart", "Sleeping apps", "Protected apps", "Optimise battery usage") and set it to the least restrictive option. The standard exemption alone does not cover Samsung, Xiaomi, Oppo and similar skins.
2. "Clear log", then "Start service". Do not use card 2 buttons during this test (they also start the service).
3. UNPLUG the USB cable (Doze does not start while charging). Use adb over Wi-Fi or read the file afterwards. Note the time, lock the phone, leave it 30 minutes.
4. Unlock, open the app, tap "Refresh". Heartbeats run on the main looper, which stalls in deep sleep, so gaps (even several minutes) while the screen was off are EXPECTED and not a failure. Pass = the VERDICT line says `OK` (service running now, same pid as the last heartbeat, no `DESTROY`) and heartbeats resume within seconds of unlocking. If the verdict says SUSPECT, wait 35 s and Refresh again. FAIL (not running, pid changed, or DESTROY) means the service was killed; the exit reasons list below usually says why.

## Reading the heartbeat log

```bash
adb logcat -s A0Spike
adb shell run-as com.example.wellness_phone cat files/a0spike.log
```

Lines look like `14:02:30 HB seq=12 pid=4321 elapsed=... interactive=false`. Other events: CREATE, DESTROY, TASK_REMOVED, OVERLAY_START_CALLED, OVERLAY_SHOWN, FULL_SCREEN_NOTIFICATION_POSTED.

Process exit reasons in the card: 3 low memory, 4 crash, 10 user requested, 11 user stopped, 13 other, 14 freezer.

## Results template (paste into issue #2)

```
Phone: <model>, Android <version>, API <n>

- [ ] Usage access grantable: yes/no. Restricted settings needed (file-based install): yes/no. Screen/keyguard events seen: yes/no
- [ ] Overlay launch over another app: yes/no. Variant with overlay window: yes/no. Blocked with permission off (control): yes/no. Over lock screen: yes/no/untested. Full-screen notification fallback: yes/no/untested
- [ ] Grayscale: zen rule works yes/no. Fallback (WRITE_SECURE_SETTINGS) works yes/no. Chosen path: <...>
- [ ] Service 30 min screen off: heartbeats <n>, pid same as last heartbeat yes/no, service running at end yes/no, DESTROY seen yes/no, battery optimisation disabled yes/no
      Process exits: <paste>

Notes / surprises:
```
