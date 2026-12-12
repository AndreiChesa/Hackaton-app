# Pitch script

For the presenter. Seven minutes: about five on the slides, two on the live demo.
The deck follows the jury training: problem, proof, who, solution, how, value, alternatives, team, where we are, one sentence to remember, then the demo.
The demo itself, tap by tap with fallbacks, is in [demo-script.md](demo-script.md). This file is what to say, and how to drive the emulator while saying it.

Rules for the whole pitch:

- One message per slide. Say it, do not read it.
- Problem before technology. No "Android", "AI" or "backend" before slide 6.
- Say "studies measured" for published numbers and "we tested" for our own. Never "we believe".
- If you do not know an answer: "We do not know yet. We would check it by ...".

## The slides

| # | Slide | Time | Say |
|---|---|---|---|
| 1 | Foreground | 0:10 | "We are Foreground. Your time, back in the foreground." |
| 2 | The problem | 0:35 | "It is nine in the evening. You open one app to check one thing. You look up and it is half past ten. It happens at the same hours, in the same few apps, and you never decided it." |
| 3 | How we know | 0:30 | "This is measured. In the largest study, about a third of social media use came from self-control problems: more than people themselves wanted. Warnings about heavy use changed nothing. What did work was a short pause at the moment the app opens: 57% fewer openings." |
| 4 | Who it is for | 0:15 | "It is for people who already set a screen-time limit and tapped ignore. They install it themselves. No account." |
| 5 | The solution | 0:25 | "Foreground helps people who lose their evenings to a few apps take that time back, by pausing at the moment the app opens and offering one of their own tasks." Point at the screenshot: the reason, your task, "Close app" first. |
| 6 | How it works | 0:35 | "Three steps, all on the phone. It counts minutes per hour on the apps you chose. From four weeks of that it learns your usual hours. In those hours you get the pause with your own task, and the screen turns gray." |
| 7 | Why it matters | 0:30 | Pick two rows, not four. "The pause gives you a way out: that is the part the study found works, and ours appears in one to two seconds. The gray screen pulls less: about 38 minutes less a day in a study, and ours turns gray within a minute." |
| 8 | What people do today | 0:35 | "People already try to fix this. Reminders get swiped away. A daily timer is the same all day, then blocks you or you tap ignore. A blocker is all or nothing. Foreground knows your hours, waits a few seconds, and never blocks." |
| 9 | The team | 0:40 | Each person, one line: "I built ...". |
| 10 | Where we are | 0:25 | "The full flow is built and working. We have not tested it with real users yet: that is the next level. The numbers we showed come from published studies, not from Foreground." |
| 11 | To remember | 0:10 | "The right moment, your own plan, your choice. Let us show you." |
| 12 | Demo | 2:00 | See below. |

Slides 13 to 15 (studies, privacy, limits) are for questions only.

## The demo: what to say

Say what they are about to see, show it, say what changed. One evening, not a tour.

1. Before tapping: "This phone has four weeks of made-up history and I can move its clock. Everything else you see runs for real."
2. Profile tab, the grid: "From minutes per hour, it learned that weekday evenings are when my time stretches out."
3. A0 Spike, **Into the next usual hour**, then open YouTube: "It is nine in the evening. I open YouTube." Wait for the pause screen. "It tells me why it appeared, and offers my own task. Closing is one tap. Opening anyway waits fifteen seconds."
4. **Close app**, open YouTube again: "And it is there again. Every time."
5. **Close app**. Pull down the notifications: "The screen is gray for this hour. Notifications still work. One tap turns it off."
6. Only if there is time: **+1 hour** twice: "Later the evening wind-down starts: gray and quiet until four, calls still ring."
7. "That is Foreground. The right moment, your own plan, your choice."

## Driving the emulator

The emulator is a phone in a window. The mouse is your finger.

| You want to | Do this |
|---|---|
| Tap | Click |
| Scroll | Click and drag up or down, slowly |
| Go Home | Drag up from the thin bar at the very bottom, or the circle button in the toolbar beside the emulator |
| Go Back | The triangle button in the toolbar beside the emulator |
| Open all apps (to find A0 Spike) | On the home screen, drag up from the middle of the screen |
| Open the notifications | Drag down from the very top edge. Drag down again on a notification to see its button |
| Close the notifications | Drag up, or Back |
| Type | Click the field and use the laptop keyboard, slowly |

Before you go on stage, on the emulator:

1. Start the emulator ten minutes early and leave it. It is slow in its first minute.
2. Check the laptop has internet: YouTube needs it. Foreground does not.
3. Open YouTube once and close it, so it is past its first screens.
4. A0 Spike, card 6: **Back to real time**, **Clear demo data**, then **Load demo data (usage, tasks, streak)**.
5. Open Foreground and check the Tasks tab starts with "Your phone time usually stretches around 21:00 on weekdays".
6. Put **A0 Spike** and **YouTube** on the home screen next to Foreground (drag them out of the app list), so each is one click away.
7. Do one full practice run, then repeat step 4.
8. Leave Foreground open on the Tasks tab. Make the emulator window as tall as the screen allows.
9. Check that the emulator window really looks gray in a usual hour. If it stays in colour on your laptop, show the gray step on the real phone, or show the notification "Gray screen for a little while" and say what it does.

While presenting:

- One person talks, one person clicks, if you can. If you are alone, stop talking while you click.
- Click once and wait. The pause screen takes up to two seconds; a second click can land on "Close app".
- After **Into the next usual hour**, the gray screen can take up to a minute. If you need it now: A0 Spike, card 7, **Check now (after time travel)**.
- Leave the pause screen with its buttons. Do not use the emulator's Home button on it.
- If a click does nothing, the window lost focus: click once on the phone screen and try again.
- If something fails twice, say "let me show you the recording" and play the backup.

If it goes wrong:

| Problem | Fix |
|---|---|
| No pause screen | A0 Spike, card 6: it must say "Time travel: on". Tap **Into the next usual hour** again. Then **Pause screen in 10 s** and open YouTube. |
| Not gray | Card 7, **Check now (after time travel)**. |
| No grid on Profile | Card 6, **Load demo data (usage, tasks, streak)**. |
| YouTube shows an error | The laptop is offline. The pause screen still appears first: show it and say so. |
| The emulator froze | Close its window and start it again; the data is kept. Use the backup recording meanwhile. |

## Backup recording

Record the demo once, tonight, on the real phone, filmed with a second phone so the gray screen is visible (a screen recording stays in colour). No voice-over: you narrate it live. Keep the file on the laptop, opened and paused before the pitch.

## Questions the jury is likely to ask

| Question | Answer |
|---|---|
| Why this problem? | People use these apps more than they themselves plan to (Allcott, Gentzkow and Song 2022), and the usual fix, reminders, does not work (Loid et al. 2020). |
| Why this approach? | A pause at the moment of opening is the best-supported idea we found (Grüning et al. 2023). We added what that study did not have: the hours you need it, and your own task. |
| How did you test it? | About 700 automated tests, and end-to-end runs of every feature on Android emulators, including learning an hour from real use. Not yet with real users. |
| What does not work yet? | No user test. The gray screen needs a one-time developer grant on this build. We do not notice when time moves to another app. |
| What did each of you do? | Slide 9, one line each. |
| What next? | A two-week test with real users, measuring minutes on the chosen apps and how in charge people feel. |
| What about privacy? | Usage and location stay on the phone. Only interests, weekly totals per hour, check-in answers, task titles and the plan are sent, and nothing is stored on the server. No account. |
| Is it a blocker? | No. You can always open the app after a few seconds. |
