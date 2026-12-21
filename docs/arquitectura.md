# Arquitectura

Resumen: monorepo con **dos frontends independientes** (Android nativo en
Kotlin/Compose y web vanilla empaquetable con Capacitor) que comparten datos,
audios e ilustraciones mediante un pipeline de assets en base64. No hay backend
ni red; todo el estado vive en el dispositivo.

## Visión general

```mermaid
flowchart LR
    subgraph Repo["Monorepo (Git)"]
        T[tools/letters_data.py] --> LJ[app/src/main/assets/letters.json]
        T --> SH[shared/letters.json]
        G[shared/glyphs.json] --- GK[Glyphs.kt]
        A[app/audio-src/*.mp3.b64] --> NAT
        AR[app/art-src/*.webp.b64] --> NAT
        SART[shared/art/*.webp.b64] --> PREP
        SH --> PREP
        G --> PREP
        A -. fallback .-> PREP
    end
    subgraph Native["Android nativa (Kotlin + Compose)"]
        GR[Gradle :app:decodeAudio / DecodeAssets] --> NAT[assets/audio + assets/art]
        NAT --> APP[MainActivity.kt + Model.kt + Glyphs.kt]
        APP --> SP[(SharedPreferences 'kinestemas')]
    end
    subgraph Web["Web / Capacitor (HTML/CSS/JS)"]
        PREP[scripts/prepare.mjs] --> WWW[www/data · www/audio · www/img]
        WWW --> JS[www/app.js]
        JS --> LS[(localStorage 'kinestemas.*')]
    end
```

- **Nativa**: `MainActivity.onCreate` carga `LetterData.load(this)` (assets) y
  crea `Store`; `setContent { App(data, store) }`. La navegación y la mayoría
  de pantallas están en `MainActivity.kt`; «Sobre la app» está en `ui/about/`,
  el historial en `ui/history/`, la rejilla en `ui/missions/` y la recepción
  de perfiles en `ui/profiles/`.
  El modelo y la persistencia están en `Model.kt` y los trazos en `Glyphs.kt`.
- **Web**: `index.html` carga `styles.css` y `app.js`; `boot()` hace `fetch` de
  `data/letters.json` y `data/glyphs.json`, y renderiza en `#app`. No hay
  bundler, framework ni dependencias de runtime.
- **Capacitor** solo envuelve `www/` para Android/iOS (`appId`
  `com.kitsuneproject.lletresmagiques.web`, distinto del nativo
  `com.kitsuneproject.lletresmagiques`).

## Estructura de código

### Android nativa (`app/`)

| Archivo | Responsabilidad | Tamaño aprox. |
|---|---|---|
| `src/main/java/.../MainActivity.kt` | Activity, navegación, pantallas Compose, paleta, badges y audio (`MediaPlayer`) | — |
| `src/main/java/.../ui/components/` | `ShieldIcon` y `AssetTexture`, componentes visuales compartidos | — |
| `src/main/java/.../ui/theme/AppColors.kt` | Colores compartidos de la interfaz nativa | — |
| `src/main/java/.../ui/about/AboutScreen.kt` | Pantalla de información, niveles y licencias | — |
| `src/main/java/.../ui/history/HistoryScreen.kt` | Pantalla de progreso e historial | — |
| `src/main/java/.../ui/missions/` | Rejilla de misiones, tarjetas y dibujo de glifos | — |
| `src/main/java/.../ui/profiles/ProfilesScreen.kt` | Recepción, edición de perfiles y avatares | — |
| `src/main/java/.../ui/UiLabels.kt` | Nombre visible y etiquetas de dificultad compartidas | — |
| `src/main/java/.../TraceScoring.kt` | Cálculo de puntuación y estrellas del trazado | — |
| `src/main/java/.../Model.kt` | `Lang`, `Mission`, `Difficulty`, `LetterInfo`, `LetterData`, `Attempt`, `Player`, `Store` | ~330 líneas |
| `src/main/java/.../Glyphs.kt` | `Pt`, `Glyphs.strokes`, `strokesFor()`, `direction()`, `sample()`, longitudes | ~350 líneas |
| `src/main/assets/letters.json` | Datos de las 28 entradas de letras (27 ca + Ñ) + palabras + nombres de dígitos | 13,5 KB |
| `build.gradle.kts` | `DecodeAssets` (audio + arte), registro de assets generados, verificación del APK | — |

Configuración: `applicationId`/`namespace = com.kitsuneproject.lletresmagiques`,
`minSdk 26`, `compileSdk`/`targetSdk 35`, Kotlin 2.0.21, AGP 8.7.3, Compose BOM
2024.12.01, Material 3, Gradle Wrapper 8.9.

### Web / Capacitor (`apps/capacitor/`)

| Archivo | Responsabilidad | Tamaño aprox. |
|---|---|---|
| `www/app.js` | Estado, lógica pura exportada para tests, render de las 6 pantallas, canvas de trazado, audio (`new Audio`) | ~970 líneas |
| `www/styles.css` | Skin visual completa (pergamino, madera, escenarios, responsive, safe areas) | ~450 líneas |
| `www/index.html` | Contenedor `#app` + `<noscript>` | — |
| `scripts/prepare.mjs` | Copia `letters.json`/`glyphs.json` y decodifica `shared/art` + audios a `www/` | — |
| `scripts/check.mjs` | Tests de lógica con `node:assert` (sin navegador) | — |
| `scripts/serve.mjs` | Servidor estático sin dependencias en `127.0.0.1:8080` | — |

`www/data/`, `www/audio/*.mp3` y `www/img/*.webp` son generados e ignorados por
git (ver `.gitignore`): `prepare.mjs` **borra** antes `www/img/*.webp` y `*.svg`
obsoletos y regenera todo desde `shared/art`.

## Pantallas y navegación

Ambos frontends implementan las mismas 6 pantallas:

| Pantalla | Nativa (`Screen`) | Web (`screen.name`) | Contenido |
|---|---|---|---|
| Recepción / perfiles | `Profiles` | `profiles` | Escena de gremio a pantalla completa, logo validado, carrusel de perfiles (2 visibles, flechas si hay >2), crear/editar/borrar jugador con nombre (máx. 24) y avatar entre 23 |
| Menú / inicio | `Home` | `home` | Saludo, tarjeta de gremio con `guild-hero`, escudos/niveles, 4 misiones ilustradas, estrellas por idioma, acceso a «La meva història» y «Sobre l'app» |
| Rejilla de misión | `Grid(mission)` | `grid` | Ítems de la misión agrupados (orden de kinestemas, números, palabras), estrellas por nivel, candado si el ítem aún no está disponible en ese nivel |
| Trazado | `Trace(mission, item, difficulty)` | `trace` | Panel de gesto/ejemplo/altavoz, selector de 3 escudos, canvas de tinta libre, botones ilustrados (demo, borrar, listo), leyenda de colores, celebración |
| Historial | `History` | `history` | Totales por idioma y nivel, progreso por misión y nivel, últimos intentos con nivel, estrellas y fecha |
| Acerca de | `About` | `about` | Descripción, reglas de niveles, aviso LEK, atribución de audios Matxa, licencia MIT |

Estado en memoria:

- Nativa: `sealed interface Screen` + `mutableStateOf` en `App()`, lista
  `mutableStateListOf<Player>`, idioma y `currentId`.
- Web: objeto global `screen = { name, ...extra }`; `go(name, extra)` cambia de
  pantalla y vuelve arriba; `render()` despacha al `render*` correspondiente.
- El idioma (`ca`/`es`) se guarda en persistencia (`Store.lang` /
  `kinestemas.lang`). Al abrir la app, si no hay jugador actual válido se entra
  por `Profiles`.

### Ciclo de una partida de trazado

```mermaid
sequenceDiagram
    participant U as Usuario
    participant UI as TraceScreen / renderTrace
    participant G as Glyphs
    participant S as Store / localStorage
    U->>UI: Elige ítem en la rejilla
    UI->>UI: Nivel inicial = highestUnlocked o nivel pedido
    UI->>U: Muestra panel, escudos, canvas y ayudas según nivel
    U->>UI: Traza libremente (pointer/drag)
    U->>UI: Pulsa Listo/Check
    UI->>G: scoreGlyph(trazos objetivo, trazos usuario)
    G-->>UI: score 0..1 → starsForScore → 0..3 ★
    UI->>S: recordStars (mejor marca por nivel) + añade Attempt
    UI->>U: Celebración (último intento; mejor marca en pequeño si es mayor)
```

En misiones de varias letras (`WORDS`), el canvas se repite por cada carácter:
`glyphIndex` avanza al completar cada glifo y las estrellas del reto se derivan
de la puntuación agregada (ver `TraceScreen` / `renderTrace` y
`juego-y-reglas.md`).

## Persistencia

| Aspecto | Nativa (`Model.kt` → `Store`) | Web (`app.js`) |
|---|---|---|
| Almacén | `SharedPreferences("kinestemas")`, `MODE_PRIVATE` | `localStorage` (con fallback en memoria para tests) |
| Clave jugadores | `players` (JSON array) | `kinestemas.players` |
| Jugador actual | `currentPlayer` (Long, `-1` si ninguno) | `kinestemas.current` (string numérico) |
| Idioma | `lang` (`"ca"`/`"es"`) | `kinestemas.lang` |
| Clave de progreso fácil | `ca:UPPER:A:EASY` | `ca:UPPER:A` |
| Clave medio / difícil | `ca:UPPER:A:MEDIUM` / `:HARD` | `ca:UPPER:A:medium` / `:hard` |
| Migración legacy | `Player.migrateProgressKey`: claves de 3 partes → `:EASY`; descarta malformadas | `keyLevel`/`normalizePlayer`: claves sin sufijo → `easy`; `level` por defecto `easy` |
| Intentos | `attempts` con `lang`, `mission`, `item`, `stars`, `epochMs`, `difficulty` (`EASY`…) | `attempts` con `lang`, `mission`, `item`, `stars`, `epochMs`, `level` (minúsculas) |
| Límite | Guarda los últimos 300 intentos por jugador (`takeLast(300)`) | Guarda los últimos 300 (`attempts.slice(-300)`); la vista de historial muestra los últimos 100 en ambos |
| Datos corruptos | `runCatching`/`opt*` toleran JSON dañado y omiten entradas inválidas | `try/catch` al parsear; `normalizePlayer` filtra entradas inválidas |

**Importante**: los formatos de clave de progreso **no son intercambiables**
entre nativa y web (mayúsculas/minúsculas y sufijo del nivel fácil). No existe
exportación/importación entre plataformas.

## Pipeline de assets (resumen)

```mermaid
flowchart LR
    subgraph Fuentes["Fuentes commiteadas (texto base64)"]
        AS[app/audio-src/*.mp3.b64] --> DEC
        ARS[app/art-src/*.webp.b64] --> DEC
        SART[shared/art/*.webp.b64] --> PREP
    end
    DEC["Gradle DecodeAssets<br/>(excluye 9 nombres retirados)"] --> GEN[build/generated/decodedAssets/<br/>audio/*.mp3 · art/*.webp]
    GEN --> APK[APK/AAB → assets/audio, assets/art]
    PREP["prepare.mjs<br/>(excluye los mismos retirados)"] --> WWWG[www/audio/*.mp3 · www/img/*.webp]
```

- **Audio**: 54 `.mp3.b64` (27 `ca_*`, 27 `es_*`), decodificados con
  `Base64.getMimeDecoder()` en Gradle y `Buffer.from(b64, "base64")` en Node.
- **Arte**: 56 `.webp.b64` por carpeta (47 activos + 9 retirados), misma
  decodificación; las copias `app/art-src/` y `shared/art/` son idénticas hoy.
- **Datos**: `letter_data.py` → `app/src/main/assets/letters.json`; copia manual
  a `shared/letters.json`; `shared/glyphs.json` y `Glyphs.kt` son gemelos.
- Recetas detalladas y esquemas: [`datos-y-assets.md`](datos-y-assets.md).

## Duplicaciones conocidas (mapa de sincronización)

| Dato | Nativa | Web | Generador |
|---|---|---|---|
| Letras, gestos, palabras, dígitos | `app/src/main/assets/letters.json` | `shared/letters.json` | `tools/letters_data.py` (solo escribe la nativa) |
| Trazos de glifos | `Glyphs.kt` | `shared/glyphs.json` | Manual (sin generador) |
| Audios | `app/audio-src/*.mp3.b64` | fallback al mismo directorio si no hay `shared/audio-src/` | `tools/generate_audio.py` |
| Ilustraciones | `app/art-src/*.webp.b64` | `shared/art/*.webp.b64` | Manual / externo |
| Lista de arte retirado | `app/build.gradle.kts` (`retiredArt`) | `apps/capacitor/scripts/prepare.mjs` (`retiredArt`) | Manual en ambos |
| Textos UI | `MainActivity.kt` (`t(lang, ca, es)`) | `app.js` (`t(ca, es)`) | Manual en ambos |
| Pantallas/reglas | `MainActivity.kt` + `Model.kt` | `www/app.js` | Manual en ambos |

Al cambiar una columna, revisa el impacto en la otra y procura mantener la web
al día. Valida automáticamente los cambios aplicables con `npm run check` y
Gradle cuando corresponda, y documenta cualquier divergencia. La comprobación
manual de la experiencia se prioriza en Android; los tests no garantizan la
paridad completa.
