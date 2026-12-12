# Design: oat and brick, with a dusk hour

A wellbeing app should feel warm, calm and reassuring, and never crowded. Quiet oat (light) or cocoa (dark) surfaces,
one muted brick accent for actions, and a soft violet "dusk" tone only at a few chosen moments. Minimal and
professional: serif headings, hairlines over tinted boxes, and plenty of empty space.
The colours live in `ui/theme/Color.kt`; colours without a Material 3 role (over plan, success, dusk gradient)
are read through `ExtendedTheme.colors`. Dynamic (wallpaper) colour is off, so a loud wallpaper cannot make the app loud.

The app follows the system setting: light is the warm sand look, dark the cocoa look. `MainActivity`, the pause screen
and the window themes (`res/values*/themes.xml`, `app_background` in `values` and `values-night`) all follow it.

## What the app is about

The app is built around three features, and they are what people should see first:

1. **Your usual hours.** The app learns the hours when time on the chosen apps usually stretches out
   (`LearnedRiskyWindows`). The Tasks tab opens with one line naming them; Profile shows the grid.
2. **Your own tasks, at the moment of opening.** The pause screen offers one of the user's tasks instead.
3. **The gray evening.** The wind-down turns the screen gray and quiet in the evening.

Every screen should serve one of these. Everything else (map, streak, interests, suggestions) stays quieter.

## Palette

| Role | Dark | Light |
|---|---|---|
| surface, background | `#1A1715` | `#F6F2EC` |
| surfaceContainer / surfaceContainerHigh | `#24201D` / `#2E2925` | `#EFE9E0` / `#EAE3D8` |
| onSurface | `#EEE7DE` | `#27211C` |
| onSurfaceVariant | `#B8ADA1` | `#63594F` |
| primary (brick) / onPrimary | `#E9A78E` / `#4A1F10` | `#964B32` / `#FFFFFF` |
| secondary (warm brown) | `#D6C6B7` | `#6A5D52` |
| tertiary (dusk violet) | `#C9BCEB` | `#62538C` |
| over plan (honey, extended) | `#E6BE84` | `#7A5410` |
| success (extended) | `#B4D3A6` | `#3F6340` |
| error (real failures only) | `#F2B8B5` | `#B3261E` |

The light brick, violet and success are deep enough to reach 4.5:1 on the sand containers; `ContrastTest` checks every pair.

Dusk gradient, decorative only, vertical, drawn at 35% over the surface: `#3A2A3A` → `#B9807F` → `#E6B585`.

Every text/background pair in the theme reaches at least 4.5:1 (WCAG relative luminance); `ContrastTest` checks them.

## Type

Headings (display, headline, titleLarge) use the phone's serif face (`FontFamily.Serif`) at medium weight; body text
stays the system sans-serif. No font file is bundled.
Sentence case everywhere: no all-caps labels, no middle-dot meta strings, no arrows on buttons.

## Rules

1. **Calm everyday.** Warm surfaces, brick for the one main action on each screen; other actions are tonal, outlined
   or text buttons.
2. **Uncrowded.** A 16/24 dp rhythm. Cards only where they group something (the streak, the task list); suggestions
   and settings are plain rows under a heading. No labels above obvious content and no counters that repeat the list.
3. **Colour has a meaning.** Brick = act or chosen. Violet = dusk moment. Honey = over your plan. Success = done.
   Error red = something failed (a lost permission, a failed save), never "you did something wrong".
4. **State is never shown by colour alone.** Wind-down turns the screen grayscale and every accent becomes the same
   grey, so each state also has an icon, a label, or filled-versus-outlined.

## Where dusk may appear

- The pause screen when its reason is a risky hour (dusk header with a clock icon and a label).
- The top of the Tasks tab (home) in the hour before wind-down starts (`DuskHourHeader`, `isDuskHour`,
  lead in `DetectionThresholds.DUSK_HOUR_LEAD`).
- The weekly milestone: the header of the weekly review result.
- The outline of the usual hours in the Profile grid.

Nowhere else. The dusk tone is a mood for the evening, not a health claim.

## Map recipe (for the map screen)

The map is the quiet tab. Its tiles stay dark in both themes; the sheet, chips and a strip behind the status bar
follow the theme. Starting points to tune on a device:

- Tiles: keep `microsoft.base.darkgrey` raster tiles.
- Raster layer: `raster-saturation` -1, `raster-contrast` about -0.25, `raster-brightness-max` about 0.75,
  `raster-opacity` 0.85, over a warm `#1A1715` background layer.
- Min zoom about 12.
- Pin: soft brick `#E9A78E` circle about 22 dp inside a 48 dp touch target, dark `#4A1F10` halo.
- Selected pin: 1.3× larger with an off-white `#F6F2EC` fill.
- Completed pin: a hollow ring (dark fill), so done and to-do differ by shape, not only colour.
- Pictogram: a 14 dp monochrome glyph inside each pin for its kind of place (gym, park, library, café, own pin,
  hackathon, plain dot otherwise), dark on the pin; a done place shows a check instead. The same glyph sits next to
  the title in the place sheet.
- The values live in `ui/components/MapLook.kt`.
- No pulsing or other endless animation.
