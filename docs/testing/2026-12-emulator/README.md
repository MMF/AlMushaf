# Emulator run, 15-16 December 2026

Pixel 8 emulator, Android 15 (API 35), minified release build 7 / "7.0".
Files are `screen_setting.png`. `baseline` = gesture, punch hole, light, Arabic, portrait.
`baseline` shots show the first build; `fixed` shots are the same screens after the fixes.
The keyboard's suggestion strip is blanked in most search shots (it showed the Mac's clipboard).

| Screens | Setting | Result | Files |
|---|---|---|---|
| Onboarding, home, reader (p. 1, 300, 604, curl, immersive), index, search, word sheet, tafsir, share, settings | baseline | pass | `*_baseline` |
| Full player, stats, tajweed: cut off above the gesture bar | baseline | failed, fixed | `*_fixed` |
| Listening: ayah label cut | baseline | failed, fixed | `listening-loop_fixed` |
| Car mode: arrows reversed in Arabic | baseline | failed, fixed | `car-mode_fixed` |
| Notification: no picture on first play | baseline | failed, fixed | `notification-controls_fixed` |
| Home, search, reader, player, stats | 3-button | failed (buttons over cards), fixed | `*_3button` |
| Home (Settings missing from rail), search (no results visible) | landscape | failed, fixed | `*_landscape`, `*_landscape-3button` |
| Home, reader | reverse landscape | pass | `*_landscape-reverse` |
| Home, reader, player (search: tall only) | tall / own / no cutout | pass | `*_cutout-*` |
| Home, search, reader, player | dark | pass | `*_dark` |
| Reader, sheets | sepia page | pass | `*_page-sepia` |
| Reader, sheets | dark / black page | failed (status icons), fixed | `*_page-dark`, `*_page-black` |
| Home, search, reader, player, tools, index | English | pass | `*_english` |
| Player, stats, sheet, reader, home | predictive back | pass | `back-*_predictive` |
| Home scrolled: text ran under the clock | baseline | failed, fixed | `home-scrolled_before`, `home-scrolled_fixed` |
| Plan, khatmah, Listening, downloads (in progress and done) | baseline | pass | `*_final` |
| Home, reader, word sheet, search, mini and full player, 3-button, landscape | Android 17 | pass | `*_android17` |

## Memory (Pixel 8, `dumpsys meminfo`, total PSS)
Reader open 74 MB; 600 fast swipes later 183 MB, still rising by about 7 MB per 100 at the end.
The growth is native (Android's glyph cache and the page fonts it holds); the Java heap stays near
12 MB of the 192 MB allowed. A full trim from the system (`send-trim-memory COMPLETE`) brings the
same process to 81 MB. Five image shares peaked at 139 MB, six rotations at 129 MB; the highest
figure in any run was 227 MB.

Not run: Android 16, Android 10 with 2 GB.
