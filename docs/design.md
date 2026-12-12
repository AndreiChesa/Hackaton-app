# Design: graphite with dusk hour

Neutral graphite UI with one dusty-teal accent. A muted rose "dusk" tone appears only at a few chosen moments.
The colours live in `ui/theme/Color.kt`; colours without a Material 3 role (over plan, success, dusk gradient)
are read through `ExtendedTheme.colors`. Dynamic (wallpaper) colour is off, so a loud wallpaper cannot make the app loud.
Typography and shapes are the Material 3 defaults.

The app is dark-only for now (dark is the primary theme and the map tiles are dark): `WellnessphoneTheme` defaults to the
dark scheme, the window themes use the graphite background and the system bars keep light icons. The light column below
is kept for previews and `ContrastTest`.

## Palette

| Role | Dark | Light |
|---|---|---|
| surface, background | `#131417` | `#F7F7F8` |
| surfaceContainer / surfaceContainerHigh | `#1C1D21` / `#26272C` | `#EEEEF1` / `#E4E4E8` |
| onSurface | `#E5E4E8` | `#1B1B1E` |
| onSurfaceVariant | `#ABAAB3` | `#4D4D55` |
| primary (dusty teal) / onPrimary | `#8FB7B8` / `#14181A` | `#2F6566` / `#FFFFFF` |
| secondary (neutral blue-grey) | `#B4BCC8` | `#525B68` |
| tertiary (dusk rose) | `#E2A0AC` | `#93485A` |
| over plan (amber, extended) | `#EBBC83` | `#87561A` |
| success (sage, extended) | `#ADD3A4` | `#3A6A33` |
| error (real failures only) | `#F2B8B5` | `#B3261E` |

Dusk gradient, decorative only, vertical, drawn at 35% over the surface:
`#2B2350` → `#6E4A7E` → `#C98088` → `#E9B07C`.

Every text/background pair in the theme reaches at least 4.5:1 (WCAG relative luminance); `ContrastTest` checks them.

## Three rules

1. **Neutral everyday.** Everyday screens are graphite with teal for the main action and the selected answer.
2. **Colour has a meaning.** Teal = act or chosen. Rose = dusk moment. Amber = over your plan. Sage = done or allowed.
   Error red = something failed (a lost permission, a failed save), never "you did something wrong".
3. **State is never shown by colour alone.** Wind-down turns the screen grayscale and every accent becomes the same
   grey, so each state also has an icon, a label, or filled-versus-outlined.

## Where dusk may appear

- The pause screen when its reason is a risky hour (dusk header with a clock icon and a label).
- The top of the Tasks tab (home) in the hour before wind-down starts (`DuskHourHeader`, `isDuskHour`,
  lead in `DetectionThresholds.DUSK_HOUR_LEAD`).
- The weekly milestone: the header of the weekly review result.

Nowhere else. The dusk tone is a mood for the evening, not a health claim.

## Map recipe (for the map screen)

Starting points to tune on a device:

- Tiles: keep `microsoft.base.darkgrey` raster tiles.
- Raster layer: `raster-saturation` -1, `raster-contrast` about -0.25, `raster-brightness-max` about 0.75,
  `raster-opacity` 0.85, over a `#121318` background layer.
- Min zoom about 12.
- Pin: teal `#8FB7B8` circle about 22 dp inside a 48 dp touch target, dark `#14181A` halo and dark glyph.
- Selected pin: 1.3× larger with an off-white `#F2EDE4` fill.
- Completed pin: a hollow teal ring (dark fill), so done and to-do differ by shape, not only colour.
- The values live in `ui/components/MapLook.kt`.
- No pulsing or other endless animation.
