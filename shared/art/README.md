# Artwork

Assets en uso en la app nativa y en web/Capacitor (51 archivos `.webp.b64`):

- **Escena y logo:** `guild-hero.webp` (portada, dragón y secretaria saludándose, conservada a petición de Jaume), `guild-reception-full.webp` (recepción a pantalla completa) y `logo-lletres-magiques.webp` (logo infantil validado con subtítulo integrado).
- **Menú validado:** `menu-bg.webp` (fondo pergamino ornamental), `mission-board.webp` (tablón tallado, recortado a su contenido) y `mission-paper.webp` (papel de misión con chincheta y marco de foto). El tablón y el papel se usan a su proporción propia, sin estirar.
- **Misiones:** `hero-knight/elf/owl/dragon.webp`, fotos originales 1:1 (560×560) recortadas con `cover` al marco del papel, nunca deformadas; `hero-owl` es la versión limpia sin el trozo del caballero y `hero-dragon` también va en la celebración. Escudos sin completar a alfa 50%. Sprites de tipo de misión validados (484×484, borde naranja a ras sin crema por fuera, sin alfa ni sombra): `mission-type-upper` (A), `mission-type-lower` (a), `mission-type-numbers` (3) y `mission-type-words` (libro sin texto), en la esquina inferior derecha de la foto, 1:1 sin deformar.
- **Texturas:** `wood-board.webp`, `quest-sheet.webp` y `quest-sheet-wide.webp`, con el tratamiento original de `theme.css` (velo pergamino, chincheta de latón, `saturate(.86)`).
- **Avatares de jugador (23):** `avatar-*.webp`, versiones masculina/femenina donde encaja (incluidos perro/perra, gato malote/gata y águila).
- **Botones ilustrados (8):** `btn-grimori`, `btn-goma`, `btn-check` (sin texto), `btn-arrow-left/right` (mismo diseño en espejo), `btn-lock`, `btn-repeat` y `btn-next`.
- **Escudos de nivel (3):** `shield-easy` (madera con marco de metal negro), `shield-medium` (hierro con dos estrellas) y `shield-hard` (oro con tres rubíes estrella). Siempre que se menciona un nivel se usa su escudo.

Los `.webp.b64` son la forma de texto commiteada (misma convención que los audios de letras): Gradle decodifica las copias de `app/art-src/` en los assets del APK y el script de preparación de Capacitor los decodifica en `www/img/`. Los `.webp` sueltos son copias de trabajo y están ignorados por git.

Assets retirados el 2026-12-17 por no usarse: `guild-reception`, `dragon-celebration`, `mission-upper/lower/numbers/words`, `icon` y `shared/hero-dragon.svg`; el logo se renombró de `logo-kinestemas` a `logo-lletres-magiques`. Gradle y `prepare.mjs` excluyen esos nombres aunque quede una copia obsoleta en el repo pendiente de borrado manual.
