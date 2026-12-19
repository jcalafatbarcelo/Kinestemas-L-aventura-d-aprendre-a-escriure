# Datos y assets

Resumen: los datos de letras viven en JSON, los trazos en dos fuentes gemelas
(`shared/glyphs.json` y `Glyphs.kt`) y los audios/ilustraciones se commitean como
**texto base64** (`.mp3.b64`, `.webp.b64`) que se decodifica al preparar la web o
al compilar el APK. Esta página explica esquemas, pipelines y recetas.

## `letters.json`

Dos copias idénticas (estado 17-dic-2026):

- `app/src/main/assets/letters.json` — la usa la app nativa.
- `shared/letters.json` — la usa `prepare.mjs` para la web.

Lo genera `tools/letters_data.py` (solo escribe la ruta nativa; la copia a
`shared/` es manual). Esquema:

```jsonc
{
  "order_ca": ["O","I","A","U","E","M","S","F","L","N","Ç", ...], // 27
  "order_es": ["O","I","A","U","E","M","S","F","L","N","Ñ", ...], // 27
  "letters": [
    {
      "letter": "O",
      "group": "vocales",           // vocales | continuos | forzados | breves | especiales
      "sound": "ooo",
      "emoji": "🐻",
      "name_ca": "o", "name_es": "o",
      "gesture_ca": "fes una rodona gran amb la mà esquerra...",
      "gesture_es": "haz un círculo grande con la mano izquierda...",
      "example_ca": "os", "example_es": "oso",
      "audio_ca": "ca_o",           // null si no existe (p. ej. Ñ no tiene ca)
      "audio_es": "es_o"            // null si no existe (p. ej. Ç no tiene es)
    }
  ],
  "words": { "ca": ["sol", ...], "es": ["sol", ...] },   // 15 cada uno
  "digits": { "ca": ["zero", ...], "es": ["cero", ...] } // 10 cada uno
}
```

Notas:

- Hay 28 entradas en `letters`: las 27 de `order_ca` más la `Ñ` (presente solo
  en `order_es`). La `Ç` está en `order_ca` y no en `order_es`.
- La app web resuelve acentos gráficos en palabras (`mà`, `piña`…) mediante
  `letterInfo`/`glyphStrokes`: quita el acento, busca la letra base y añade un
  trazo de acento; `shared/glyphs.json` no necesita una clave por cada acento.
- `audio_ca`/`audio_es` son nombres base sin extensión; el archivo esperado es
  `app/audio-src/<nombre>.mp3.b64` y en runtime `audio/<nombre>.mp3`.

## `glyphs.json` y `Glyphs.kt`

- **Formato de `shared/glyphs.json`**: objeto `{ "A": [ [[x,y],...], ... ], ... }`.
  Cada glifo es una lista de trazos en orden de escritura; cada trazo es una
  polilínea de puntos `[x, y]` con coordenadas 0..100 (tablero cuadrado).
  Ejemplo: `"A": [[[20,85],[50,15],[80,85]], [[33,62],[67,62]]]`.
- Claves actuales (66): `0-9`, `A-Z` (incluidas `Ç`, `Ñ`), `a-z` (incluidas `ç`,
  `ñ`). `Glyphs.kt` define el mismo mapa con `Pt(x, y)` y resuelve acentos y
  minúsculas en `strokesFor()`.
- **Deben coincidir**: la web usa `shared/glyphs.json`; la nativa usa
  `Glyphs.kt`. No hay generador que derive uno del otro. `npm run check` valida
  el JSON (cobertura, badges sin solape, scoring) pero **no** compara contra
  Kotlin.

## Pipeline de audio

- **Fuente commiteada**: `app/audio-src/*.mp3.b64` — 54 archivos (27 `ca_*`,
  27 `es_*`), base64 con saltos de línea cada 76 columnas (decodificable con
  decodificador MIME). No hay `shared/audio-src/` en el repo actual (la web cae
  al fallback de `app/audio-src/`).
- **Generación** (`tools/generate_audio.py`):
  - Catalán: **Matxa-TTS v2** ONNX
    (`BSC-LT/matxa-tts-v2-ca-multiaccent-graphemes`), voz balear femenina
    aprobada = **speaker id 1**, escalas `temperature=0.667`, `length_scale=1.05`.
    Requiere Python con `onnxruntime` + `numpy` y el modelo ONNX.
  - Español: TTS de Muse (`/opt/hatch/bin/tts speak --language es ...`), voz por
    defecto.
  - Textos hablados: `audio_text()` en `tools/letters_data.py` (coinciden con el
    panel de la letra).
  - Salida: MP3 de trabajo en `app/src/main/assets/audio/` (ignorado por git) y
    `.b64` en `app/audio-src/` (commiteado). `--encode-only --verify` refresca
    `.b64` desde los MP3, comprueba duración (2–30 s), volumen (no silencio) y
    round-trip base64.
- **Decodificación**:
  - Web: `prepare.mjs` borra `www/audio/*.mp3`, busca en este orden
    `shared/audio-src` (b64) → `shared/audio` (mp3) → `app/audio-src` (b64) →
    `app/src/main/assets/audio` (mp3); el primero que tenga cada nombre gana.
    Avisa si falta algún audio referenciado por `letters.json`.
  - Nativa: tarea Gradle `decodeAudio` (clase `DecodeAssets`) decodifica
    `app/audio-src/*.mp3.b64` a `build/generated/decodedAssets/audio/*.mp3`,
    registrado como assets generados → dentro del APK en `assets/audio/`.

## Pipeline de ilustraciones (arte)

- **Fuente commiteada**: `app/art-src/*.webp.b64` y `shared/art/*.webp.b64`,
  hoy **idénticas** (56 archivos en cada carpeta, mismo hash).
- **Activas (47)** — documentadas en [`shared/art/README.md`](../shared/art/README.md):
  - Escena y logo: `guild-hero`, `guild-reception-full`, `logo-lletres-magiques`.
  - Menú validado: `menu-bg`, `mission-board`, `mission-paper`.
  - Héroes de misión: `hero-knight`, `hero-elf`, `hero-owl`, `hero-dragon`.
  - Texturas: `wood-board`, `quest-sheet`, `quest-sheet-wide`.
  - 23 avatares `avatar-*`.
  - 8 botones: `btn-grimori`, `btn-goma`, `btn-check`, `btn-arrow-left`,
    `btn-arrow-right`, `btn-lock`, `btn-repeat`, `btn-next`.
  - 3 escudos: `shield-easy`, `shield-medium`, `shield-hard`.
- **Retiradas (9)** — siguen en las carpetas pero se excluyen por lista negra:
  `guild-reception`, `dragon-celebration`, `mission-upper`, `mission-lower`,
  `mission-numbers`, `mission-words`, `icon`, `logo-kinestemas`,
  `avatar-cat-f`.
  La lista está duplicada en `app/build.gradle.kts` (`retiredArt`) y
  `apps/capacitor/scripts/prepare.mjs` (`retiredArt`): **mantener ambas iguales**
  al retirar o rehabilitar arte.
- **Decodificación**:
  - Web: `prepare.mjs` limpia `www/img/*.webp` y `*.svg`, decodifica
    `shared/art/*.webp.b64` (saltando retirados) a `www/img/*.webp`.
  - Nativa: `DecodeAssets` decodifica `app/art-src/*.webp.b64` (saltando
    retirados) a `build/generated/decodedAssets/art/*.webp` → `assets/art/`.
    `check(artFiles.size >= 2)`.
- **Verificación en Android**: al final de `assembleDebug`/`bundleRelease` (si
  existe `app/build/outputs/apk/debug/app-debug.apk`) se abre el APK con
  `ZipFile` y se comprueba que están `assets/art/guild-hero.webp`, los héroes y
  texturas, `guild-reception-full`, el logo, botones, escudos, `wood-board` y
  ≥23 avatares. Si falta algo, falla el build. (Ojo: no inspecciona el AAB.)
- `.gitignore` ignora `shared/art/*.webp` y `apps/capacitor/www/img/*.webp`; los
  `.b64` sí se commitean.

## Recetas

### Añadir o editar una letra / gesto / palabra

1. Edita `tools/letters_data.py` (`L`, `ORDER_CA/ES`, `WORDS`, `DIGITS`).
2. Ejecuta `python3 tools/letters_data.py` → escribe
   `app/src/main/assets/letters.json`.
3. Copia el resultado a `shared/letters.json` (hoy el script no lo hace).
4. Si añades una letra, crea/actualiza sus trazos en `shared/glyphs.json` **y**
   `Glyphs.kt`, y su audio (`ca_*`/`es_*`) o deja el campo a `null`.
5. Ejecuta `cd apps/capacitor && npm run check` y añade aserciones si procede.

### Cambiar los trazos de un glifo

1. Edita `shared/glyphs.json` (web) y `Glyphs.kt` (nativa) con el mismo cambio.
2. `npm run check` valida: al menos un trazo, badges sin solaparse
   (distancia ≥ 13.9 en el test), trazo perfecto = 3★, orden/dirección
   penalizados y glifos de palabras existentes.
3. Compila Android si tocas `Glyphs.kt`.

### Regenerar o sustituir audios

1. Con modelo Matxa y dependencias: `python3 tools/generate_audio.py --matxa-model <ruta.onnx> --verify` (opcional `--only ca|es --force`).
2. Sin sintetizar (solo re-codificar y verificar): `python3 tools/generate_audio.py --encode-only --verify` con los MP3 de trabajo en `app/src/main/assets/audio/`.
3. Los `.b64` actualizados van a `app/audio-src/`; revisa el log de
   `npm run prepare` (`prepare: all 54 letter audios present`).
4. Para uso comercial: sustituir **todos** los audios (ver
   [`seguridad-privacidad-licencias.md`](seguridad-privacidad-licencias.md)).

### Añadir o sustituir una ilustración

1. Convierte la imagen a WebP y luego a base64 con saltos de línea (misma
   convención que los audios).
2. Añade `<nombre>.webp.b64` **en `app/art-src/` y en `shared/art/`** con el
   mismo contenido.
3. Si sustituye a un nombre retirado, quita el nombre de las dos listas
   `retiredArt` (Gradle y `prepare.mjs`); si retiras uno nuevo, añádelo a ambas.
4. Actualiza `shared/art/README.md`.
5. `cd apps/capacitor && npm run prepare` debe decodificarlo a `www/img/`;
   comprueba el APK/verificación si toca assets esperados por Gradle.

### Añadir un audio nuevo

1. Coloca el MP3 o `.mp3.b64` en la fuente que corresponda (hoy
   `app/audio-src/` para ambos frontends).
2. Referencia su nombre base en `letters.json` (`audio_ca`/`audio_es`).
3. `npm run check` / `npm run prepare` y compila Android.
