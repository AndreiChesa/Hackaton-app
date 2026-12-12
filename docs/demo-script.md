# Demo script

For the presenter. About three minutes, on the debug build (application id `com.example.wellness_phone`).

The story follows the app's three core features, in this order:

1. **Your usual hours.** The app learns, on the phone, the hours when time on your chosen apps stretches out.
2. **The pause screen.** When you open a chosen app, it offers one of your own tasks. "Close app" is one tap.
3. **The gray screen.** The screen turns gray in your usual hours, and in the evening the wind-down adds Do Not Disturb.

Nothing blocks an app. Every pause, gray screen and wind-down says why it appeared and ends in one tap.

## Before you go on stage

Do this at least 30 minutes before. Two screens matter: the app, **Foreground**, and the debug screen, **A0 Spike**.
Both have a launcher icon. A0 Spike opens on top of Foreground: press Back on A0 Spike to get to Foreground.
On A0 Spike, scroll down to card 6, "6. Demo mode (#20)"; card 7, "7. Wind-down (#10)", is just below it.

1. Phone charged, USB debugging on, the laptop trusts the phone. Install the app you will open on stage
   (YouTube or Chrome) and open it once, so it is past its first-run screens. This script uses YouTube.
2. From the repo root, install with the setup script. `-f` uninstalls first, so the phone starts fresh:
   ```bash
   scripts/demo-setup.sh -f              # the only connected device
   scripts/demo-setup.sh -f -s SERIAL    # when more than one is connected
   ```
   It grants what adb can grant and opens Foreground. Read its "Warnings" part.
   Location is not granted on purpose: it is only for "I'm here" on the map, which the demo does not show.
3. Foreground starts with the setup. Make these choices:
   - "Welcome": tap **Continue**.
   - "Which apps take your time?": tick **YouTube** (or the app you will open). Keep at least one ticked. **Continue**.
   - "What do you enjoy doing?": type one interest, for example "Reading", and tap **Add** (at least one is needed). **Continue**.
   - "Your first activities": type a task, tap a duration, tap **Add**. Add two, for example
     "Water the plants" with **10 min** and "Practice guitar" with **20 min**. The pause screen offers these first. **Continue**.
   - "Your evening": tap **Pick a time**, then "23:30 (suggested)". The line under it says "Wind-down starts at 22:30". **Continue**.
   - "Permissions": each card says "Allowed", except "Location while using the app": scroll down and tap **Not now**
     under it. "No battery optimization" also says "Allowed". **Continue**.
   - "Ready to start": tap **Start**. The notification "Foreground is running" appears.
4. Open **A0 Spike**. Card 6, "6. Demo mode (#20)": tap **Load demo data (usage, tasks, streak)**.
   The status reads "Demo data loaded: true" and "Time travel: off (recording usage)".
5. Check:
   - Open Foreground. The Tasks tab starts with "Your phone time usually stretches around 21:00 on weekdays",
     right away, with no restart.
   - Profile, "Your usual hours": the grid has dark cells on weekday evenings and the line
     "Usually: Mon to Fri 21:00–23:00".
   - A0 Spike, card 3, "3. Grayscale": "WRITE_SECURE_SETTINGS: true, color correction on: false".
6. Do Not Disturb off, brightness up, other notifications silenced. Mirror the phone and test the projector.
7. Leave Foreground on the Tasks tab and YouTube closed.

## The run

Each step: what to tap, what the audience sees, one sentence to say.

### 1. Your usual hours (0:00)

- Tap: nothing yet. Foreground is on the Tasks tab.
- They see: "Your phone time usually stretches around 21:00 on weekdays", and the "Demo data" badge at the top.
- Say: "The history on this phone is four weeks of made-up evenings; everything you see next runs on the phone for real."
- Tap: the **Profile** tab.
- They see: "Your usual hours", "Minutes per hour on your chosen apps over the last 4 weeks. Your usual hours are outlined.",
  a 7 by 24 grid with darker cells on weekday evenings, and "Usually: Mon to Fri 21:00–23:00".
- Say: "From minutes per hour on my chosen apps, the phone learned that weekday evenings are when my time stretches out."

### 2. The pause screen (0:45)

- Tap: open **A0 Spike**, card 6, **Into the next usual hour**.
- They see: "Time travel: on (recording paused, pause screen still on)", a clock such as "Clock: 2026-12-14T21:01"
  (the next weekday at 21:01), and "Jumped" at the bottom of the card. Within a minute the screen may turn gray: that is step 3.
- Say: "Let's jump to the next of those hours."
- Tap: Home, then **YouTube**.
- They see, within about two seconds, the pause screen:
  - the tag "One of your usual hours";
  - a headline: "A short pause?", "A moment for you" or "What would you like to do now?";
  - "Around 21:00, time on your chosen apps usually stretches out.";
  - "Your plan: If it's Thursday at 21:00, then I read 10 pages." (from the demo check-in);
  - one of your own tasks, for example "Instead: Water the plants, 10 min" (the next pause offers the other one);
  - **Close app**, and below it "Open anyway (15 s)", counting down.
- Say: "Before the app opens, I get a pause with one of my own tasks; closing is one tap, and opening anyway only waits 15 seconds in a usual hour, 5 at other times."
- Tap: **Close app**. They see the home screen. Open YouTube again: a new pause screen, with a full countdown.
- Tap: **Close app**.

### 3. The gray screen and the wind-down (1:45)

- Tap: nothing. The screen is gray by now: it turns gray within a minute of the jump.
  If not, A0 Spike, card 7, **Check now (after time travel)**.
- Tap: pull down the notification shade.
- They see: the whole screen is gray. The notification "Gray screen for a little while":
  "This is one of your usual hours, so the screen is gray until 23:00. Notifications work as usual."
- Say: "In my usual hours the screen turns gray, so the colourful feed looks plain; notifications still come through."
- Tap: **Turn off now** in the notification. Colour comes back.
- Tap: A0 Spike, card 6, **+1 hour** twice. The clock reads 23:01. Wait up to a minute
  (or card 7, **Check now (after time travel)**). Pull down the notification shade.
- They see: gray again, the Do Not Disturb icon in the status bar, and the notification "Wind-down has started":
  "You chose 22:30 to start winding down: the screen is gray and notifications are quiet until 04:00. Calls still come through."
- Say: "From the evening time I chose, the screen is gray and the phone is quiet until 04:00, and calls still ring."
- Tap: **Turn off for tonight**. Colour and sound come back.
- Say: "One tap, and the phone is as it was."

### 4. Close (2:40)

- Tap: A0 Spike, card 6, **Back to real time**. The card says "Time travel: off (recording usage)".
- Say: "Detection runs on the phone. Raw usage and location never leave it, and every feature has a switch in Profile."

## How it detects your usual hours

If someone asks, these are the facts:

- While the app runs, the phone keeps minutes per app per hour. They stay on the phone. The grid uses your chosen apps only.
- Each weekday-and-hour cell is a weighted average of the last 28 days. Recent weeks weigh more: the weight halves per week.
- A cell of 15 minutes or more is a usual hour. Neighbouring usual hours on one day form a run, and the five strongest runs are kept.
- A new user sees a first usual hour the day after 15 or more minutes in one hour. It first turns the screen gray on the same
  weekday a week later.
- The screen turns gray within a minute of the hour starting.
- At most one heads-up a day, shortly before a usual hour. It is off by default (Profile, "Heads-up").

## Reset between runs

1. A0 Spike, card 6: **Back to real time**, then **Clear demo data**. Both also remove what was saved while the clock was
   moved ahead (check-ins and their plans, task completions, pause screen records, heads-up records, and the
   "Turn off now" and "Turn off for tonight" taps), so the next run starts as the first one did.
2. If the screen is still gray or Do Not Disturb is on: `scripts/demo-setup.sh -r`.
3. Card 6: **Load demo data (usage, tasks, streak)** again.
4. Press Home and leave YouTube closed.

For a completely fresh run, `scripts/demo-setup.sh -f` and the setup in "Before you go on stage" again.

## If something fails

Keep talking. Switch to the backup recording if two fixes in a row fail.

| Problem | What to do |
|---|---|
| The pause screen does not show | A0 Spike, card 6 must say "Time travel: on" and a clock between 21:00 and 23:00 on a weekday; if not, **Into the next usual hour** again. A second open only counts after a minute away from the app: wait 60 s. Is "Foreground is running" in the notifications? If not, card 5, **Start monitor**. Last resort: card 6, **Pause screen in 10 s**, then open YouTube within 10 s. |
| A notification shows instead of the pause screen | "Display over other apps" is off. Tap the notification: it opens the same screen. |
| The screen is not gray | Card 7, **Check now (after time travel)**. Still in colour after a second run on the same day: you skipped the reset, so do **Back to real time** and jump again. Card 3 must say "WRITE_SECURE_SETTINGS: true"; if not, run `adb shell pm grant com.example.wellness_phone android.permission.WRITE_SECURE_SETTINGS` and try again. Last resort: card 3, **Fallback: color correction ON**, and **OFF** afterwards. |
| No grid on Profile, only "Your usual hours show up here after a few days." (the Tasks line says the same) | Demo data is not loaded. Card 6, **Load demo data (usage, tasks, streak)**. The grid and the line update at once. |
| "No usual hour yet" after the jump | Same: load the demo data. |
| The backend is slow or offline | The run above needs no network. The weekly review then says "Your detailed review will appear here when your phone is online." |
| The clock is stuck in a moved state | Card 6, **Back to real time**. |
| The app crashed | Open Foreground again. Demo data stays. Check that "Foreground is running" is back. |

## Known limits, to say honestly if asked

- The gray screen needs a one-time adb grant on this build (`WRITE_SECURE_SETTINGS`). The setup script does it.
- In a usual hour the status bar shows a mode icon, although notifications are not silenced there.
- While the app's clock is moved, the phone's own clock in the status bar still shows the real time.
- The history is made up. Live tracking is real, but while the clock is moved the app does not record usage.
