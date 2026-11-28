# Downloads

Files the app fetches on demand, served straight from this folder of the repository
(`https://raw.githubusercontent.com/MMF/AlMushaf/main/downloads/...`).

- `mushaf/hafs_madinah_1422/p1.ttf` … `p604.ttf`: page fonts of the Madinah Mushaf (Hafs),
  King Fahd Glorious Quran Printing Complex, unmodified. Pages 1 to 21 are also bundled in the
  APK. `SHA256SUMS` lists the checksums; the app verifies every file against the checksum
  compiled into it before use.

Do not rename or replace these files: installed apps look for them at these paths and reject
any file whose checksum differs. See `content/SOURCES.md` and `docs/content-status.md` for
sources and licence status.
