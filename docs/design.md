# Design: warm sand and sage, with a dusk hour

A wellbeing app should feel warm, calm and reassuring, and never crowded. Warm sand (light) or cocoa (dark) surfaces,
one calm sage accent for actions, and a muted rose-clay "dusk" tone only at a few chosen moments.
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
| surface, background | `#1A1614` | `#F6EEE3` |
| surfaceContainer / surfaceContainerHigh | `#231E1B` / `#2D2723` | `#EFE5D7` / `#E7DCCB` |
| onSurface | `#EDE6DF` | `#2A2420` |
| onSurfaceVariant | `#B5AAA0` | `#5E554D` |
| primary (sage) / onPrimary | `#AFC4A6` / `#1B2A1C` | `#48634B` / `#FFFFFF` |
| secondary (warm taupe) | `#D4C4B5` | `#6B5E53` |
| tertiary (dusk rose-clay) | `#E0A99B` | `#91524A` |
| over plan (honey, extended) | `#E6BE84` | `#8A5A14` |
| success (extended) | `#B4D3A6` | `#3A6235` |
| error (real failures only) | `#F2B8B5` | `#B3261E` |

The light sage, rose-clay and success are a little deeper than first planned so they reach 4.5:1 on the sand containers.

Dusk gradient, decorative only, vertical, drawn at 35% over the surface: `#3A2A3A` → `#B9807F` → `#E6B585`.

Every text/background pair in the theme reaches at least 4.5:1 (WCAG relative luminance); `ContrastTest` checks them.

## Type

Headings (display, headline, titleLarge) use Nunito, a soft rounded face under the SIL Open Font License
(`res/font/nunito.ttf`, licence in `docs/fonts/Nunito-OFL.txt`). Body text stays the system font.
Sentence case everywhere: no all-caps labels, no middle-dot meta strings, no arrows on buttons.

## Rules

1. **Calm everyday.** Warm surfaces, sage for the one main action on each screen; other actions are tonal, outlined
   or text buttons.
2. **Uncrowded.** A 16/24 dp rhythm. Cards only where they group something (the streak, the task list); suggestions
   and settings are plain rows under a heading. No labels above obvious content and no counters that repeat the list.
3. **Colour has a meaning.** Sage = act or chosen. Rose-clay = dusk moment. Honey = over your plan. Success = done.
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
  `raster-opacity` 0.85, over a warm `#1A1614` background layer.
- Min zoom about 12.
- Pin: sage `#AFC4A6` circle about 22 dp inside a 48 dp touch target, dark `#1B2A1C` halo.
- Selected pin: 1.3× larger with an off-white `#F2EDE4` fill.
- Completed pin: a hollow sage ring (dark fill), so done and to-do differ by shape, not only colour.
- The values live in `ui/components/MapLook.kt`.
- No pulsing or other endless animation.
