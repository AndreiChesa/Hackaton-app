# Design: warm peach and clay, with a dusk hour

A wellbeing app should feel warm, calm and reassuring, and never crowded. Peach-tinted sand (light) or cocoa (dark) surfaces,
one baked-clay accent for actions, and a soft mauve "dusk" tone only at a few chosen moments. Every hue sits on the
warm side; the only green is the small "done" mark.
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
| surface, background | `#1C1512` | `#FBEDDF` |
| surfaceContainer / surfaceContainerHigh | `#271E19` / `#322721` | `#F5E1CF` / `#EFD8C3` |
| onSurface | `#F1E4D9` | `#2E1F17` |
| onSurfaceVariant | `#BCA899` | `#5F4B3E` |
| primary (clay) / onPrimary | `#F2B594` / `#4A2310` | `#8F4A2B` / `#FFFFFF` |
| secondary (warm brown) | `#DCC3AE` | `#6F5846` |
| tertiary (dusk mauve) | `#E5B3CA` | `#7A4763` |
| over plan (honey, extended) | `#E9BE7F` | `#7D5200` |
| success (extended) | `#B4D3A6` | `#35602F` |
| error (real failures only) | `#F2B8B5` | `#B3261E` |

The light clay, mauve and success are deep enough to reach 4.5:1 on the sand containers; `ContrastTest` checks every pair.

Dusk gradient, decorative only, vertical, drawn at 35% over the surface: `#3A2A3A` → `#B9807F` → `#E6B585`.

Every text/background pair in the theme reaches at least 4.5:1 (WCAG relative luminance); `ContrastTest` checks them.

## Type

Headings (display, headline, titleLarge) use Nunito, a soft rounded face under the SIL Open Font License
(`res/font/nunito.ttf`, licence in `docs/fonts/Nunito-OFL.txt`). Body text stays the system font.
Sentence case everywhere: no all-caps labels, no middle-dot meta strings, no arrows on buttons.

## Rules

1. **Calm everyday.** Warm surfaces, clay for the one main action on each screen; other actions are tonal, outlined
   or text buttons.
2. **Uncrowded.** A 16/24 dp rhythm. Cards only where they group something (the streak, the task list); suggestions
   and settings are plain rows under a heading. No labels above obvious content and no counters that repeat the list.
3. **Colour has a meaning.** Clay = act or chosen. Mauve = dusk moment. Honey = over your plan. Success = done.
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
  `raster-opacity` 0.85, over a warm `#1C1512` background layer.
- Min zoom about 12.
- Pin: apricot `#F2B594` circle about 22 dp inside a 48 dp touch target, dark `#4A2310` halo.
- Selected pin: 1.3× larger with an off-white `#FBEDDF` fill.
- Completed pin: a hollow apricot ring (dark fill), so done and to-do differ by shape, not only colour.
- The values live in `ui/components/MapLook.kt`.
- No pulsing or other endless animation.
