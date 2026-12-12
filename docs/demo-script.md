# Demo script

For the presenter. Everything here matches `main` today (debug build, application id `com.example.wellness_phone`). Features that are still in an open PR are in [Coming, not on main yet](#coming-not-on-main-yet), not in the story.

Rules of the story (issue #1): nothing blocks an app, every nudge says why it appeared, the heads-up is off by default.

## What is real and what is simulated

Say this out loud near the start. The history is simulated: four weeks of made-up usage, tasks and a check-in that the debug screen loads. The live tracking is real: the monitor reads the phone's actual app use, and the pause screen on a real app open is the real thing. The clock jumps are demo controls. While the clock is moved, the app still notices which app is open and shows the pause screen, but it does not record that time; it records it on real time once you go back.

## Before the demo

Do this at least 30 minutes before. The device-prep script does the adb part.

- [ ] Phone charged above 80%, charger and cable in the bag. USB debugging on, laptop trusts the phone.
- [ ] Phone is Android 17 (API 37) or an emulator image of API 35 or higher. The emulator is a rehearsal tool only: CLAUDE.md requires the demo phone for permissions, overlays and Do Not Disturb.
- [ ] Network: phone on the venue Wi-Fi, hotspot from a second phone ready as the fallback. The demo steps below work offline (see "If something fails").
- [ ] Run the setup script from the repo root with the phone plugged in:
  ```bash
  scripts/demo-setup.sh              # the only connected device
  scripts/demo-setup.sh -s SERIAL    # when more than one is connected
  scripts/demo-setup.sh -a app-debug.apk   # install a ready APK instead of building
  ```
  It installs the debug app, grants what adb can grant, and prints what is left to do by hand. Read the "Warnings" part. It was syntax-checked but has not been run on a device yet, so do a full dry run.
- [ ] On the phone, open **A0 Spike** (the debug launcher icon). Read the status lines:
  - Card 1: `Usage access granted: true`
  - Card 2: `Draw over other apps granted: true`, `Notifications allowed: true`
  - Card 3: `Do Not Disturb access: true`, `WRITE_SECURE_SETTINGS: true`, `color correction on: false`
  - Card 4: `Battery optimisation ignored: true`
  Anything `false`: tap the "Open ... settings" button on that card and allow it. If a toggle is blocked: App info, three-dot menu, "Allow restricted settings".
- [ ] Card 5: tap **Start monitor**. The ongoing notification "Foreground is running" must show. Then `Can start: true`.
- [ ] Install YouTube and open it once, so it is not on a first-run screen. YouTube is one of the five apps the app treats as tagged by default (TikTok, Instagram, YouTube, Facebook, Reddit); there is no screen to pick apps on `main`.
- [ ] Card 6: tap **Load demo data (usage, tasks, streak)**. The status line must read `Demo data loaded: true` and `Time travel: false`.
- [ ] Do Not Disturb off. Gray screen off (the script does both; check the quick settings). Brightness high, auto-rotate off, other notifications silenced so only ours show.
- [ ] Leave YouTube closed.
- [ ] Put **A0 Spike** on screen, scrolled to the top. Mirror the phone to the projector and test it.
- [ ] A backup screen recording of the whole story exists on the laptop (issue #21).
- [ ] Rehearsal check: run the story twice without a failure, with a reset in between.

## The 3-minute story

Each step: what you do, what the audience sees, one sentence to say.

### 1. The honest start (0:00)

- Do: show card 6 on the debug screen. Point at `Demo data loaded: true`.
- See: the status line.
- Say: "The history on this phone is simulated, four weeks of made-up evenings. The tracking you will see next is real."

### 2. The next risky hour, then opening a draining app (0:20)

- Do: card 6, tap **Into the next risky window**.
- See: card 6 shows `Time travel: true` and a `Clock:` around 21:01. The tabs show the badge **Demo data · time travel** at the top.
- Say: "From the four weeks, the app learned that weekday evenings from 21:00 to 23:00 are when my time on these apps stretches. Let's jump into that hour."
- Do: press Home, open **YouTube**.
- See: within about two seconds the full-screen pause. A short headline ("A short break?", "A moment for you" or "What would you like to do now?"), a line that says why ("Around 21:00, time on your chosen apps usually stretches out."), the plan from the demo check-in ("Your plan: If it's Thursday at 21:00, then I read 10 pages."), a task button from the demo tasks (for example "Read 10 pages (15 min)"), a big **Close app** button, **6-minute break**, and a grayed **Open anyway (15 s)** that counts down.
- Say: "It appears every time I open a tagged app, and it says why. A message alone did nothing in the research. A pause with a way out and a short delay cut openings by about 57 percent (Grüning, PNAS 2023)."
- Do: let the countdown run to 0 and point at "Open anyway" turning active. Then tap **Close app**.
- See: back on the home screen.
- Say: "Nothing is blocked. Close is one tap, and I can still open anyway. In a risky hour or after wind-down the wait is 15 seconds; at other times it is 5."
- Then: open **A0 Spike** again.

### 3. The gray screen in the risky hour (1:00)

- Do: card 7, tap **Check now (after time travel)**.
- See: the whole screen turns gray. A silent notification "Gray screen for a little while" says why and until when.
- Say: "In that hour the screen goes gray. Gray screens cut 38 to 50 minutes a day in the studies (Holte and Ferraro 2020; Zimmermann and Sobolev 2023). Notifications still come through."
- Do: tap **Turn off now** in the notification (or **Stop** on card 7). Color returns.
- Say: "One tap and it is off, and it told me why it came on."

### 4. The wind-down (1:50)

- Do: card 7, tap **Start wind-down now**.
- See: gray screen, the Do Not Disturb icon, and a notification "Your quiet evening has started" with **Turn off for tonight**.
- Say: "At the evening time I set, the screen goes gray and notifications go quiet. Calls and alarms still come through."
- Optional, if someone has a second phone: call the demo phone. It rings.
- Do: tap **Turn off for tonight** in the notification.
- See: color and sound come back.
- Say: "Again one tap. Whatever the phone had before is put back."

### 5. The heads-up, as an opt-in (2:30)

- Do: card 6, tap **Back to real time** (`Time travel: false`). Then tap **Heads-up now** and pull down the notification shade.
- See: "A small heads-up": "You usually spend about N min on your apps between 21:00 and 23:00." Expanded, it adds "We're telling you so you have time to choose" and three task ideas, plus a **Not now** button.
- Say: "This is the one extra, and it is off by default, at most one a day. In the research, warning notifications alone had no effect. The pause screen is what works, so this is only a nudge for people who ask for it. The button here simulates someone who opted in."
- Do: tap **Not now**. Do not tap the task buttons (they open the placeholder home screen, see below).

### 6. Close (2:50)

- Say: "Detection and every nudge run on the phone. Raw usage and location never leave it."
- Do: card 6, **Clear demo data** (only the made-up data goes away).

## If something fails on stage

Keep talking and switch to the backup recording if two fixes in a row fail.

| Step | Problem | Fix |
|---|---|---|
| 2 | The pause screen does not appear when YouTube opens | Card 6 must show `Time travel: true` and a clock between 21:00 and 23:00; if not, tap **Into the next risky window** again. If YouTube was already opened in this moved hour, it only counts as a new open after a minute away: wait 60 s and open it again. If still nothing: card 5 shows `Can start: false` or the monitor notification is gone, so tap **Start monitor**, wait 5 s, try again. Last resort: in A0 Spike tap **Pause screen in 10 s**, switch to YouTube inside 10 s. That shows "You've spent 24 minutes on YouTube without a break" with a 15 s countdown. Say that this one is a shortcut. |
| 2 | A notification shows instead of the full screen | "Draw over other apps" is off. Open the notification, same screen. Fix after the demo with card 2. |
| 2 | The pause screen shows "wellness-phone" instead of YouTube | The shortcut button ran while A0 Spike was in front. Use the real open, or start from YouTube. |
| 3, 4 | The screen does not turn gray | Check card 3 and card 7 status lines. `WRITE_SECURE_SETTINGS: false`: run `adb shell pm grant com.example.wellness_phone android.permission.WRITE_SECURE_SETTINGS` and tap the button again. Do Not Disturb access false: card 3, **Open Do Not Disturb access**. Still nothing: card 3, **Fallback: color correction ON**, say "this is the same effect", and **OFF** afterwards. |
| 2 | `No risky window` after the jump | Demo data is not loaded. Card 6, **Load demo data (usage, tasks, streak)**, then try again. |
| any | The clock is stuck in a moved state | Card 6, **Back to real time**. |
| 2 | The jump lands on the wrong hour | Card 6, **Set clock to a day and time**: pick a weekday, then 21:01. |
| 5 | No heads-up appears | Card 2 or 4 shows `Notifications allowed: false`: tap **Allow notifications**. If it says "No risky window", load the demo data. |
| any | No network | The steps above need no network. Switch on the hotspot only for features coming later. |
| any | Screen locked or phone slept | Wake it, unlock, A0 Spike is still there. The monitor keeps running. |
| any | The app crashed | `adb shell am start -n com.example.wellness_phone/.spike.SpikeActivity`. Demo data stays in the database. Tap **Start monitor** again. |

## Reset between runs

1. A0 Spike, card 6: **Back to real time**, then **Clear demo data**, then **Load demo data (usage, tasks, streak)** again (loading twice in a row does nothing).
2. Card 7: if it shows **Stop**, tap it.
3. Swipe away any heads-up or gray-screen notification.
4. Do Not Disturb and gray screen off: `scripts/demo-setup.sh -r` does both, or switch them off by hand.
5. Press Home and leave YouTube closed.
6. Card 5: the monitor notification must still be there. If not, **Start monitor**.

The full reinstall (`scripts/demo-setup.sh`) is safe to run again at any time.

## Coming, not on main yet

Do not show these until the PR is merged, then update this script and re-run the rehearsal.

- **Onboarding wizard (PR #51, issue #5).** On a fresh install the phone will start in a wizard (tag apps, tasks, wind-down time, permissions) instead of the debug screen. The permission steps will replace most of the manual part of the setup script, and the monitor will start from the last wizard step, not from card 5.
- **Three tabs with Tasks as home, map and preferences (PR #37, issue #3).** A real home screen, and the "I'm here" check on the map. Needed for the venue pin in issue #21. Today `MainActivity` shows a placeholder, so tapping a task button in the heads-up opens that placeholder.
- **Weekly streak (PR #52, issue #16).** The logic only, so far. Weekly review and the streak header need the tabs.
- **Profile switches (PR #57, issue #18).** No screen sets the switches (heads-up, wind-down, risky-hour gray screen) yet, so they keep their defaults: heads-up off, the others on. The weekly check-in and review are on `main` (card 8, **Weekly review**) but are not part of the story.
