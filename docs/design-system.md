# Design system

Defined in `core/designsystem`. Screens use Material roles and the tokens below; raw colours
live only in `Color.kt` and `PagePalette.kt`.

## Principles

- The page is the hero. Chrome fades away while reading; nothing decorative competes with the text.
- Calm surfaces: tonal fills and hairlines instead of shadows.
- One palette, taken from the Madinah Mushaf: the deep green of its cover, the gold of its
  ornaments, the warm tone of its paper.

## Colour

App themes (`ThemeMode`): light, sepia, dark, or follow system.

| Role | Light | Dark |
|---|---|---|
| primary | `#0F4C3A` deep green | `#8FD3B5` |
| secondary | `#8A6A2F` gold | `#E0C38A` |
| background / surface | `#FBF8F1` paper | `#101411` |
| surfaceContainerLow..Highest | `#F6F2E8` .. `#E5E0D2` | `#181D19` .. `#313632` |
| onSurface | `#1C1B17` | `#E2E3DD` |
| extra.gold (ornament, progress) | `#B8935A` | `#E0C38A` |
| extra.hairline | 12% ink | 14% white |

Sepia swaps the surfaces for `#F3E7CF` and the ink for `#3B2F1E`.

Page backgrounds (`PagePalette`) are a separate axis from the app theme, so the page can stay
cream inside a dark app: white, cream (default), sepia, green tint, dark, true black, and auto.
Each palette defines `background`, `ink`, `accent` (ayah markers, surah banner), `muted` (page
furniture) and `selection`.

Markers: five bookmark colours, four translucent highlight colours (`MarkerColors`).

## Type

IBM Plex Sans Arabic (regular, medium, semibold) for the whole interface: it covers Arabic and
Latin, so both languages share one voice. Line heights are about 1.6x: Arabic needs room for
its marks, and the same values read well in Latin.

| Style | Size / line height | Weight |
|---|---|---|
| headlineMedium | 24 / 36 | semibold |
| titleLarge | 20 / 30 | semibold |
| titleMedium | 16 / 26 | medium |
| bodyLarge | 16 / 26 | regular |
| bodyMedium | 14 / 22 | regular |
| labelLarge | 14 / 20 | medium |

Quran text is only ever set in KFGQPC fonts: the page fonts on mushaf pages, Uthmanic Hafs
elsewhere, and the surah-name font for surah titles.

Numbers use the digits of the UI language (`localizedNumber`); Arabic always gets
Arabic-Indic digits.

## Space and shape

4dp grid: 2, 4, 8, 12, 16, 24, 32, 48. Screen gutter 20dp. Touch targets at least 48dp.
Corners: 6, 10, 14, 20, 28dp (sheets and the continue card use 28).

## Components

`AppCard`, `SectionTitle`, `NumberBadge`, `ProgressRing`, `Hairline`; in features: the continue
card, index rows, quarter mark, ayah action buttons, colour swatches, the reader bars.

## Motion

Three durations: 150ms (quick), 240ms (standard), 320ms (emphasised). Reader chrome slides and
fades; the selected ayah gets a rounded fill; long-press gives haptic feedback. Screen
changes cross-fade.

## Accessibility

- Every icon button has a label; decorative calligraphy is hidden from TalkBack.
- A mushaf page exposes its text to TalkBack as the page's content description.
- Section titles are marked as headings; switches and choices carry roles and selected state.
- UI text scales with the system font size; only the fixed-layout page does not.
