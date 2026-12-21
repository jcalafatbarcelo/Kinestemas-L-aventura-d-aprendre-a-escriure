# AGENTS.md — Guía para agentes de código

Este archivo orienta a agentes de IA (y a personas nuevas) que trabajen en este
repositorio. Antes de tocar código, lee las reglas de la sección
[Reglas que no se deben romper](#reglas-que-no-se-deben-romper) y la guía
completa en [`docs/`](docs/README.md).

## Qué es este proyecto

**Lletres màgiques: L'aventura d'aprendre a escriure** (antes «Kinestemas») es
una app infantil **offline** para aprender a escribir trazando con el dedo
letras, números y palabras en **catalán** y **español**, usando gestos de
**kinestemas** (inspirados en el método LEK, sin afiliación).

El monorepo contiene **dos implementaciones de la misma app**:

| Versión | Tecnología | Ruta |
|---|---|---|
| Nativa Android | Kotlin + Jetpack Compose (Material 3) | raíz + `app/` |
| Web / Capacitor | HTML/CSS/JS vanilla, sin build ni framework | `apps/capacitor/` |

No hay backend, ni cuentas, ni red, ni anuncios. Perfiles, estrellas e historial
se guardan solo en el dispositivo (`SharedPreferences` en nativa,
`localStorage` en web).

**Prioridad de producto:** Android nativa es la versión principal y se valida
manualmente en móvil o emulador cuando corresponda. La web/Capacitor se
mantiene en la medida de lo posible: valorar y aplicar cambios equivalentes
cuando afecten a reglas o datos comunes, y ejecutar sus comprobaciones
automáticas aplicables. No se exige una validación manual web rutinaria ni se
da por verificada su interfaz solo porque pasen los tests. Documentar cualquier
divergencia o limitación; no eliminar la versión web por esta decisión.

## Mapa del repositorio

```
app/
  build.gradle.kts          Tarea DecodeAssets (audio+arte base64 -> assets) y verificación del APK
  src/main/AndroidManifest.xml
  src/main/java/com/kitsuneproject/lletresmagiques/
    MainActivity.kt         UI y navegación Compose: menú y trazado
    ui/components/          Componentes compartidos: escudo y carga de imágenes de assets
    ui/theme/AppColors.kt   Paleta compartida de la interfaz nativa
    ui/about/AboutScreen.kt Pantalla «Sobre la app»
    ui/history/HistoryScreen.kt Pantalla de historial
    ui/missions/            Rejilla de misiones y tarjetas de glifos
    ui/profiles/            Recepción, edición de perfiles y avatares
    ui/UiLabels.kt          Nombre visible y etiquetas compartidas de idioma/dificultad
    Model.kt                LetterData, Player, Attempt, Difficulty, Store (SharedPreferences + JSON)
    Glyphs.kt               Trazos de glifos (fuente nativa; gemela de shared/glyphs.json)
  src/main/assets/letters.json   Datos de letras para nativa (generado por tools/letters_data.py)
  audio-src/*.mp3.b64       54 audios en base64 (27 ca + 27 es) — se commitean
  art-src/*.webp.b64        56 ilustraciones en base64 (47 activas + 9 retiradas) — se commitean
apps/capacitor/
  www/                      app.js (~970 líneas), styles.css, index.html (NO se generan)
  scripts/prepare.mjs       Sincroniza datos/audio/arte a www/ (data, audio, img)
  scripts/check.mjs         Tests de lógica sin navegador (npm run check)
  scripts/serve.mjs         Servidor estático local (127.0.0.1:8080)
shared/
  letters.json              Copia para web/Capacitor (hoy idéntica a app/src/main/assets/letters.json)
  glyphs.json               Trazos para web (gemelo de Glyphs.kt)
  art/*.webp.b64            Copia del arte para web (hoy idéntica a app/art-src/)
  hero-dragon.svg           Legado/retirado del skin anterior; ya no lo usa la app
tools/
  letters_data.py           Fuente única de los datos de letras; escribe app/src/main/assets/letters.json
  generate_audio.py         Regenera/verifica audios (Matxa para ca, TTS Muse para es)
.github/workflows/android.yml   CI: jobs `web` y `build` (APK debug + AAB release sin firmar)
gradle/wrapper/             Gradle Wrapper 8.9 (no instalar Gradle a mano)
NOTICE                      Licencias de audios (NO cubiertos por MIT) + aviso LEK
docs/                       Documentación del proyecto (ver docs/README.md)
```

## Comandos habituales

### Web / Capacitor (Node ≥ 18; no necesita `npm install` para la web)

```bash
cd apps/capacitor
npm run prepare   # copia datos y decodifica 54 audios + arte desde shared/ (fallback a app/)
npm run serve     # prepare + servidor estático en http://127.0.0.1:8080
npm run check     # node --check + prepare + tests de lógica (dificultad, migración, badges, scoring, glifos)
```

`npm install` solo es necesario para empaquetar con Capacitor
(`npm run cap:add:android`, `npm run cap:sync`, `npm run android`).

### Android nativa

```powershell
# Windows
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:bundleRelease

# Linux/macOS
./gradlew :app:assembleDebug
./gradlew :app:bundleRelease
```

Requisitos: JDK 17 y Android SDK (API 35), o Android Studio. El APK debug queda
en `app/build/outputs/apk/debug/app-debug.apk`. En CI se ejecuta con Java 17 y
`bash gradlew ...`; los artifacts se llaman `kinestemas-debug-apk` y
`kinestemas-release-aab-unsigned`.

Las pruebas unitarias Kotlin de progreso se ejecutan con
`./gradlew :app:testDebugUnitTest` (Windows: `.\gradlew.bat`); también están
`npm run check` para lógica web y la compilación/verificación de assets del APK.
Estas pruebas no sustituyen la validación en dispositivo.

## Arquitectura en 30 segundos

- **Nativa**: `MainActivity` carga `LetterData` (assets `letters.json`) y `Store`;
  el estado de pantalla es un `sealed interface Screen` en memoria
  (`Profiles`, `Home`, `Grid`, `Trace`, `History`, `About`). Persistencia:
  `SharedPreferences("kinestemas")` con `players` (JSON), `currentPlayer`, `lang`.
- **Web**: `app.js` carga `www/data/letters.json` y `www/data/glyphs.json` con
  `fetch`, pinta pantallas en `#app` con plantillas e `innerHTML` y guarda en
  `localStorage` (`kinestemas.players`, `kinestemas.current`, `kinestemas.lang`).
- **Assets**: los `.mp3.b64` y `.webp.b64` son la forma commiteada; se decodifican
  en tiempo de build/prepare. Nunca se commitean los `.mp3`/`.webp` generados.
- Detalle completo (diagramas, pantallas, pipeline de assets, persistencia):
  [`docs/arquitectura.md`](docs/arquitectura.md) y
  [`docs/datos-y-assets.md`](docs/datos-y-assets.md).

## Dirección arquitectónica

- Objetivo futuro: **monolito organizado por funcionalidades y capas ligeras**
  (UI, dominio y datos), con reglas independientes de Android cuando resulte
  útil. La arquitectura actual todavía no cumple ese objetivo.
- Refactorizar de forma gradual, con pruebas y PR pequeños; preservar aspecto,
  comportamiento, datos persistidos y accesibilidad. Procurar mantener la web
  al día según la prioridad de producto, sin prometer paridad no verificada.
  No mezclar refactorizaciones con cambios de producto sin acuerdo.
- Evitar hexagonal estricta, múltiples módulos Gradle, dependencias o
  abstracciones por defecto. Valorar ViewModels, contratos e inyección solo
  cuando resuelvan una necesidad concreta.
- Consultar [`docs/roadmap-arquitectura.md`](docs/roadmap-arquitectura.md).
  Sus fases son propuestas futuras, no autorización para ejecutarlas en la
  rama actual ni en tareas no relacionadas.

## Forma de trabajo y decisiones

- Antes de modificar, revisar estado de Git, código y pruebas afectados, reglas
  vigentes y documentación pertinente. Contrastar las afirmaciones con el
  estado real: el roadmap describe objetivos, no funcionalidades existentes.
- Mantener el alcance solicitado; dividir cambios grandes en incrementos
  verificables. No incluir arreglos ajenos ni descartar cambios de otras personas.
  Ante requisitos contradictorios o decisiones funcionales con consecuencias
  distintas, explicar alternativas y pedir una decisión.
- Para cambios funcionales no triviales, acordar antes alcance, exclusiones,
  comportamiento, compatibilidad de datos, criterios de aceptación y pruebas.
  Una especificación escrita puede ayudar, pero no se exige para cada arreglo.
- Preferir la solución idiomática más simple con responsabilidades claras,
  cohesión y pruebas. No introducir capas, patrones o dependencias preventivas;
  si una solución deja deuda relevante, explicar alternativas y consecuencias.
- Trabajar en una rama adecuada y mediante PR revisable; no hacer commit, push,
  fusionar ni modificar reglas de protección sin autorización del usuario.
  Comprobar el estado real de ramas y PR, sin depender de datos históricos.

## Reglas que no se deben romper

1. **Offline y privacidad**: la app nativa no declara permisos (ni `INTERNET`) y
   `android:allowBackup="false"`. La web solo carga sus propios archivos locales
   (`data/`, `audio/`, `img/`). No añadir red, analítica, cuentas, SDKs de terceros
   ni permisos sin decisión explícita.
2. **Licencias**: el código es MIT, pero **ningún audio** (ni catalán de Matxa-TTS
   ni español de Muse TTS) está cubierto por MIT; son de uso no comercial. No
   borres ni alteres `NOTICE`/`LICENSE` ni atribuciones. Uso comercial = sustituir
   todos los audios. El aviso LEK debe permanecer visible en la app y docs.
3. **Reglas de juego** (resumen; ver [`docs/juego-y-reglas.md`](docs/juego-y-reglas.md)):
   - 4 misiones (`UPPER`, `LOWER`, `NUMBERS`, `WORDS`) en `ca` y `es`.
   - 3 niveles (`easy`, `medium`, `hard`); el siguiente se desbloquea con **3
     estrellas en el nivel anterior del mismo reto, perfil e idioma**.
   - Trazado libre (sin raíles ni estrella guía): la nota penaliza orden y
     dirección incorrectos y recorrido extra. Umbrales: ≥0.80 → 3★, ≥0.60 → 2★,
     ≥0.40 → 1★.
   - La mejor marca guardada nunca baja; cada intento se registra con sus
     estrellas reales y su nivel; la celebración muestra el último intento.
   - Los círculos numerados nunca deben solaparse (`badgePositions`).
   - Al cambiar reglas o datos, revisar el impacto en la web y procurar mantenerla
     al día; ejecutar comprobaciones automáticas aplicables e informar divergencias.
     La validación manual prioriza Android.
4. **Fuentes duplicadas que deben coincidir**:
   - Trazos: `shared/glyphs.json` (web) **y** `Glyphs.kt` (nativa).
   - Datos de letras: `app/src/main/assets/letters.json` **y** `shared/letters.json`
     (hoy idénticos; `tools/letters_data.py` solo escribe el primero → copia manual).
   - Arte: `app/art-src/*.webp.b64` **y** `shared/art/*.webp.b64` (hoy idénticos).
   - Lista de arte retirado: `app/build.gradle.kts` **y**
     `apps/capacitor/scripts/prepare.mjs`.
   - Traducciones: cadenas `ca`/`es` inline en `MainActivity.kt`
     (`t(lang, ca, es)`) y en `app.js` (`t(ca, es)`). No hay archivos i18n.
5. **Seguridad web**: cualquier texto dinámico que vaya a `innerHTML` debe pasar
   por `esc()` (incluido el nombre de perfil en atributos). `serve.mjs` debe seguir
   escuchando solo en `127.0.0.1`, validar rutas con separador de directorio y
   enviar `X-Content-Type-Options: nosniff`.
   Para auditorías solicitadas, consultar
   [security-audit](.agents/skills/security-audit/SKILL.md).
6. **No commitear**: keystores, `local.properties`, `build/`, `www/data`,
   `www/audio/*.mp3`, `www/img/*.webp`, `shared/art/*.webp`, `*.mp3`/`*.webp`
   decodificados, `node_modules/`, `apps/capacitor/android|ios`.
7. **CI y PRs**: trabaja en rama y abre PR contra `main`; no saltar la revisión
   humana. El workflow fija las GitHub Actions a SHA y usa `permissions:
   contents: read`. No añadas secretos ni pasos de escritura/publicación.
   Comprueba rama, cambios pendientes y estado del PR antes de actuar.

## Dónde tocar según la tarea

| Tarea | Archivos principales |
|---|---|
| Pantallas/UI nativa | `app/.../MainActivity.kt` |
| Pantallas/UI web | `apps/capacitor/www/app.js`, `styles.css` |
| Reglas de puntuación/desbloqueo | `TraceScoring.kt`, `MainActivity.kt` (`badgePositions`, `TraceScreen`), `Model.kt` y `app.js`; tests en `app/src/test/` y `scripts/check.mjs` |
| Persistencia/modelo | `Model.kt` (nativa) y `normalizePlayer`/`persist` en `app.js` (web) |
| Datos de letras | `tools/letters_data.py` → `app/src/main/assets/letters.json` + copiar a `shared/letters.json` |
| Trazos de glifos | `shared/glyphs.json` + `Glyphs.kt` (ambos) |
| Audios | `tools/generate_audio.py`, `app/audio-src/` (y `shared/audio-src/` si existe) |
| Ilustraciones | `app/art-src/` y `shared/art/` + README de arte + listas de retirados |
| Build Android/assets | `app/build.gradle.kts`, `gradle/wrapper/` |
| Web scripts | `apps/capacitor/scripts/*.mjs` |
| CI | `.github/workflows/android.yml` |
| Docs | `docs/` (actualiza `docs/README.md` si añades una página) |

## Validación antes de dar por buena una tarea

```bash
# Siempre que toques web, datos, glifos, arte o lógica:
cd apps/capacitor && npm run check

# Si tocas Android/Kotlin/Gradle (requiere JDK 17 + Android SDK 35):
./gradlew :app:assembleDebug     # en Windows: .\gradlew.bat :app:assembleDebug
```

- Si cambias arte o audio, comprueba que `npm run prepare` termina sin warnings
  (`prepare: all 54 letter audios present`) y, en Android, que la verificación de
  assets del APK no falla.
- Si cambias datos o glifos, añade/ajusta aserciones en `scripts/check.mjs`.
- Si cambias reglas, actualiza `docs/juego-y-reglas.md`, evalúa el frontend web
  y aplica allí cambios equivalentes cuando proceda; informa lo que quede pendiente.

### Criterios de calidad y entrega

- Asociar cada criterio de aceptación funcional con pruebas automatizadas
  proporcionadas al riesgo: caso normal, límites, errores, persistencia y
  regresiones cuando correspondan. Priorizar pruebas enfocadas antes de la
  suite afectada; usar tests unitarios para reglas aislables y pruebas de
  integración o UI cuando la interacción con Android, almacenamiento o
  navegador sea relevante. No crear pruebas artificiales ni fijar umbrales de
  cobertura sin línea base acordada.
- Aplicar TDD cuando aporte ventaja: comprobar que la prueba falla por el
  comportamiento ausente, implementar y refactorizar con pruebas en verde.
  Si no es práctico, explicar la alternativa y mantener pruebas proporcionales.
  El check web no sustituye pruebas de Kotlin ni la validación en dispositivo.
- Para documentación o configuración no funcional, validar de forma
  proporcional: enlaces, sintaxis y estructura cuando aplique; no inventar
  tests de aplicación. Revisar el diff, cambios generados y secretos antes de
  entregar. Informar comandos y resultados, y distinguir pruebas no ejecutadas
  o fallidas de las superadas; no afirmar seguridad o calidad completa solo
  porque CI esté en verde.
- Revisar impacto en documentación y compatibilidad al cerrar cambios.
  Mantener `docs/` acorde con el producto real y marcar propuestas como futuras.
  Registrar decisiones arquitectónicas duraderas con alternativas y consecuencias
  cuando sea útil; no crear un ADR para cada cambio local. Para ADR solicitados,
  consultar [adr-generator](.agents/skills/adr-generator/SKILL.md).
- Revisar dependencias y GitHub Actions antes de actualizarlas: cambios directos
  y transitivos, compatibilidad, permisos, procedencia y pruebas aplicables.
  Mantener los SHA fijados y permisos mínimos del workflow.
- Nunca versionar tokens, claves privadas, keystores, credenciales o datos
  sensibles. Ante una exposición, avisar sin reproducir el secreto y recomendar
  su revocación o rotación; borrar el archivo no elimina el riesgo.

## Trampas conocidas y deuda técnica

- **Encoding**: todo es UTF-8; la consola de Windows puede mostrar mojibake aunque
  el archivo esté bien. Comprueba con `node -e`/editor, no con `Get-Content` a
  ciegas, antes de “arreglar” acentos.
- **Doble copia de arte/datos**: `shared/art/` y `app/art-src/` son idénticos hoy;
  `shared/letters.json` y `app/src/main/assets/letters.json` también. Mantenlas
  sincronizadas hasta que se unifiquen.
- **Arte retirado**: hay 56 `.webp.b64` en cada carpeta, pero solo 47 están activos.
  Los 9 retirados (`guild-reception`, `dragon-celebration`, `mission-upper/lower/
  numbers/words`, `icon`, `logo-kinestemas`, `avatar-cat-f`) siguen en el repo y
  se excluyen por lista negra duplicada en Gradle y `prepare.mjs`. `shared/art/
  README.md` habla de 47 archivos “en uso”; no es un error de conteo del script.
- **Verificación del APK**: el `doLast` de `assembleDebug`/`bundleRelease` solo
  comprueba `app/build/outputs/apk/debug/app-debug.apk` si existe; no inspecciona
  el AAB.
- **Claves de progreso divergen entre plataformas**: nativa usa
  `lang:MISSION:item:EASY|MEDIUM|HARD` (mayúsculas, migrate desde claves de 3
  partes); web usa `lang:MISSION:item` para fácil y `:medium`/`:hard` en
  minúsculas. Los datos locales no son intercambiables entre nativa y web.
- **README raíz y `apps/capacitor/README.md`** tienen detalles desactualizados
  (comando `gradle` sin wrapper, menciones al SVG/dragón antiguo, frase cortada,
  licencia de audios españoles). La referencia fiable es `docs/`.
- **Contrato de Gradle**: `app/build.gradle.kts` declara `DecodeAssets` antes del
  bloque `android` y registra su salida con `androidComponents { onVariants {
  sources.assets.addGeneratedSourceDirectory(...) } }`. No volver a apuntar
  `assets.srcDir` a un directorio generado sin dependencia explícita: Gradle 8
  falla (ver PR #1 / commits `d277e30`, `f83956f`, `1eba1a8`).

## Documentación

Toda la documentación vive en [`docs/`](docs/README.md):
Para mantener documentación ordinaria, consulta la skill del proyecto
[`documentation-maintainer`](.agents/skills/documentation-maintainer/SKILL.md).

- [`docs/arquitectura.md`](docs/arquitectura.md) — componentes, pantallas, flujos, persistencia.
- [`docs/juego-y-reglas.md`](docs/juego-y-reglas.md) — misiones, kinestemas, puntuación, niveles, historial.
- [`docs/datos-y-assets.md`](docs/datos-y-assets.md) — JSON, pipeline de audio/arte, recetas.
- [`docs/desarrollo.md`](docs/desarrollo.md) — entorno, comandos, CI, PRs, release.
- [`docs/seguridad-privacidad-licencias.md`](docs/seguridad-privacidad-licencias.md) — permisos, privacidad, licencias.
- [`docs/decisiones-tecnicas.md`](docs/decisiones-tecnicas.md) — decisiones extraídas de commits/PRs y deuda técnica.
- [`docs/roadmap-arquitectura.md`](docs/roadmap-arquitectura.md) — dirección arquitectónica y fases futuras.
