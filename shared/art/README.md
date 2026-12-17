# Artwork

`guild-hero.webp` is the current APK cover (dragon and elf receptionist
greeting), kept at Jaume's request. The other artwork files are byte-for-byte
copies of the original Muse app (Space `writing-wizard`) assets:
`hero-knight/elf/owl/dragon.webp`, `wood-board.webp`, `quest-sheet.webp`,
`quest-sheet-wide.webp` and `icon.webp`, with the original `theme.css`
treatment (parchment wash over the board, quest-sheet backgrounds, brass pin,
`saturate(.86)`).

The `.webp.b64` files are the committed text form (same convention as the
letter audios): Gradle decodes the copies in `app/art-src/` into the APK assets
and the Capacitor prepare script decodes them into `www/img/`. The plain
`.webp` files are working copies and are git-ignored.
