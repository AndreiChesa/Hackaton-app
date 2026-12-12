# A0 spike (issue #2)

Debug-only screen "A0 Spike" (second launcher icon). It never ships in release builds.

## Install

```bash
bash gradlew installDebug
```

Open **A0 Spike** on the phone. Each card shows a status line that refreshes when you come back to the screen.

## Test procedure

### 1. Usage access
1. Card 1, "Open usage access settings", turn on the app.
2. If the toggle is blocked: Settings, Apps, Foreground (debug), three-dot menu, **Allow restricted settings**, then retry.
3. Back in the app the status must say `granted: true`.
4. Switch to another app, lock and unlock the phone, return, tap "Query last 60 s". Pass: you see a latest foreground package, and SCREEN_INTERACTIVE / KEYGUARD events (API 28+).

### 2. Overlay launch
1. "Open overlay permission", allow "Display over other apps".
2. Tap "Launch overlay in 10 s", press Home and open another app (e.g. a browser).
3. Pass: "A0 spike overlay" appears full screen over that app. Check `OVERLAY_SHOWN` in the log.
4. Repeat with the screen locked if you want. If step 3 fails, try "Fallback: full-screen notification in 10 s" (needs notifications allowed in card 4) and note the result.

### 3. Grayscale
1. "Open Do Not Disturb access", allow the app.
2. API 35+: "Zen rule grayscale ON". Pass: the whole screen turns gray. "OFF" restores it.
3. If it does not (or API below 35), use the fallback:
   ```bash
   adb shell pm grant com.example.wellness_phone android.permission.WRITE_SECURE_SETTINGS
   ```
   Then "Fallback: color correction ON / OFF". Record which path worked.

### 4. Service survival (30 min, screen off)
1. Card 4: "Allow notifications" (API 33+), then "Request battery optimisation exemption" and allow. Status must say `ignored: true`.
2. "Clear log", then "Start service". Do not use card 2 buttons during this test (they also start the service).
3. Note the time, lock the phone, leave it 30 minutes.
4. Unlock, open the app, tap "Refresh". Pass: heartbeats about every 30 s (gaps while asleep are worth noting), `pid changes: 0`, no `DESTROY` line.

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

- [ ] Usage access grantable: yes/no. Restricted settings needed: yes/no. Screen/keyguard events seen: yes/no
- [ ] Overlay launch over another app: yes/no. Over lock screen: yes/no/untested. Full-screen notification fallback: yes/no/untested
- [ ] Grayscale: zen rule works yes/no. Fallback (WRITE_SECURE_SETTINGS) works yes/no. Chosen path: <...>
- [ ] Service 30 min screen off: heartbeats <n>, pid changes <n>, DESTROY seen yes/no, battery optimisation disabled yes/no
      Process exits: <paste>

Notes / surprises:
```
