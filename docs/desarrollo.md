# Desarrollo

Resumen: cómo montar el entorno, ejecutar y validar cada frontend, cómo
funciona el CI y cómo se trabaja con ramas/PRs y release.

## Requisitos

| Herramienta | Versión | Para qué |
|---|---|---|
| Node.js | ≥ 18 (CI usa 20) | Web/Capacitor, `check.mjs`, `prepare.mjs`, `serve.mjs` |
| JDK | 17 | Compilar Android (AGP 8.7.3 / Kotlin 2.0.21) |
| Android SDK | Platform 35 + Build-Tools 35 | Compilar Android; o Android Studio |
| Gradle | No instalar | El repo incluye Gradle Wrapper 8.9 (`gradlew`/`gradlew.bat`) |
| Python 3 | — | Solo para regenerar datos (`letters_data.py`) o audios (`onnxruntime`, `numpy`, `ffmpeg/ffprobe` y modelo Matxa) |
| Git | — | Control de versiones |

`npm install` **no** hace falta para la web (cero dependencias); solo para
empaquetar con Capacitor (`@capacitor/*` 6.2). En Windows, el `java` del PATH
puede ser JDK 11: para compilar en local usa JDK 17 (Android Studio trae su
propio JDK) o el CI.

### Evaluación futura: Gradle y JDK 25

**Pendiente de valoración; no es una actualización aprobada.** Actualmente el
wrapper usa Gradle 8.9, el CI ejecuta Gradle con JDK 17 y el proyecto configura
Java/Kotlin con destino 17. El 19-dic-2026 se compiló el APK y se ejecutaron
las pruebas unitarias locales con JVM 21; un intento con JVM 25 falló al
iniciar Gradle. La JVM que ejecuta Gradle y el destino del código compilado
son configuraciones distintas.

Antes de adoptar JDK 25, revisar la documentación oficial vigente y la
compatibilidad conjunta de Gradle, Android Gradle Plugin, Kotlin y Android
Studio; evaluar notas de migración, dependencias y ventajas reales. Si se
decide actualizar, hacerlo en una rama y PR independientes, probar compilación,
tests, generación de APK/AAB y CI, y documentar incompatibilidades o cambios
necesarios. Mientras tanto, mantener la configuración actual.

## Web / Capacitor

```bash
cd apps/capacitor
npm run prepare   # sincroniza shared/ y app/ → www/data, www/audio, www/img
npm run serve     # prepare + servidor en http://127.0.0.1:8080
npm run check     # node --check www/app.js + prepare + tests de lógica
```

- `www/data`, `www/audio/*.mp3` y `www/img/*.webp` son **generados** e ignorados
  por git; edítalos siempre en sus fuentes (`shared/`, `app/audio-src/`,
  `app/art-src/`).
- Abrir `www/index.html` con `file://` no funciona (usa `fetch`); sirve por HTTP.
- `serve.mjs` escucha solo en `127.0.0.1` (no expone en LAN), valida que la ruta
  no salga de `www` usando separador de directorio y añade
  `X-Content-Type-Options: nosniff`.
- Empaquetado Capacitor (requiere `npm install`):

```bash
npm install
npm run cap:add:android   # primera vez: genera apps/capacitor/android (ignorado)
npm run cap:sync          # prepare + cap sync android
npm run cap:open          # abre Android Studio
npm run android           # prepare + sync + open
```

`appId` Capacitor: `com.kitsuneproject.lletresmagiques.web`; `appName`:
«Lletres màgiques: L'aventura d'aprendre a escriure».

Los identificadores anteriores (`com.jcalafatbarcelo.kinestemas` en nativa y
su variante `.web` en Capacitor) corresponden a aplicaciones distintas en
Android. La instalación nueva no actualiza la anterior ni migra sus datos.
Al actualizar una misma aplicación, debe conservarse también una firma
compatible y un código de versión válido.

Si ya existe `apps/capacitor/android/`, cambiar `appId` no actualiza
necesariamente su `applicationId` al sincronizar. Conserva el proyecto
generado y sus cambios nativos antes de regenerarlo; consulta el procedimiento
en [`apps/capacitor/README.md`](../apps/capacitor/README.md#si-ya-existe-un-proyecto-android-generado-con-el-identificador-anterior).

## Android nativa

```powershell
# Windows
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:bundleRelease

# Linux/macOS
./gradlew :app:assembleDebug
./gradlew :app:bundleRelease
```

- APK debug: `app/build/outputs/apk/debug/app-debug.apk` (instalable con
  `adb install` o permitiendo «instalar apps desconocidas» en el móvil; Android
  8.0+).
- AAB release: `app/build/outputs/bundle/release/app-release.aab` — **sin firmar**
  (no hay keystore en el repo); sirve para comprobar que empaqueta.
- La tarea `decodeAudio` (clase `DecodeAssets` en `app/build.gradle.kts`)
  decodifica `app/audio-src/*.mp3.b64` y `app/art-src/*.webp.b64` (saltando los 9
  nombres retirados) en `build/generated/decodedAssets/{audio,art}` y se registra
  en `androidComponents { onVariants { sources.assets.addGeneratedSourceDirectory(...) } }`.
  No cambiar a un `assets.srcDir` “pelado”: Gradle 8 falla por dependencia no
  declarada (ver PR #1).
- `assembleDebug`/`bundleRelease` ejecutan al final una verificación del APK
  debug (si existe) comprobando que las ilustraciones activas y ≥23 avatares
  están en `assets/art/`.
- Probar el APK: móvil real (recomendado para trazado táctil y audio) o
  emulador Android (Android Studio → Device Manager, API 35).

### Play Store (pendiente)

No commitear nunca la keystore. Cuando exista cuenta de desarrollador y clave
de firma: configurar `signingConfigs` en `app/build.gradle.kts` leyendo
credenciales de variables de entorno/CI secrets o `local.properties` (ignorado),
subir `versionCode`, generar AAB firmado con `:app:bundleRelease` y publicar.
Antes, revisar [`seguridad-privacidad-licencias.md`](seguridad-privacidad-licencias.md)
(audios no comerciales) y preparar ficha de Play + política de privacidad.

## Integración continua (`.github/workflows/android.yml`)

Disparadores: `push` a `main` y `fix/**`, `pull_request`, `workflow_dispatch`.
Permisos: `permissions: contents: read`. Las actions están fijadas a **SHA de
commit** con el tag como comentario (`actions/checkout`, `actions/setup-node`,
`actions/setup-java`, `actions/upload-artifact`).

| Job | Pasos | Resultado |
|---|---|---|
| `web` | Node 20; en `apps/capacitor`: `node --check www/app.js` y `npm run check` | Valida sintaxis, datos, glifos, arte preparado y lógica de juego |
| `build` | JDK 17 (Temurin); `bash gradlew :app:testDebugUnitTest`; compila `:app:assembleDebug` y `:app:bundleRelease`; sube los artifacts | Tests Kotlin, APK debug y AAB sin firmar |

Los artifacts se descargan desde la pestaña **Actions** del repositorio
(artifacts del run). Nota: el nombre de los artifacts aún usa el prefijo
`kinestemas-`.

No hay secretos en el repo ni en el CI. No habilitar «Allow GitHub Actions to
create and approve pull requests».

## Tests y validación

- Las pruebas JVM en `app/src/test/` (`./gradlew :app:testDebugUnitTest`;
  en Windows `.\gradlew.bat :app:testDebugUnitTest`) cubren desbloqueo,
  aislamiento por perfil/idioma/misión/ítem, mejores marcas, límites de
  estrellas, migración de claves y propiedades básicas de los glifos y su
  muestreo. Las pruebas de puntuación cubren trazos perfectos, orden,
  dirección, garabatos y umbrales. No prueban la interfaz ni demuestran la
  paridad completa de geometría o puntuación con la web.
- Las pruebas instrumentadas de `app/src/androidTest/` comprueban persistencia
  real, migración de claves y JSON dañado con preferencias aisladas. Con un
  emulador o dispositivo conectado: `./gradlew :app:connectedDebugAndroidTest`
  (Windows: `.\gradlew.bat`). Instalan la app debug y el APK de pruebas en el
  dispositivo. El CI actual no ejecuta estas pruebas instrumentadas.
- `apps/capacitor/scripts/check.mjs` (`npm run check`) cubre:
  - desbloqueo por reto/perfil/idioma y migración de progreso legacy;
  - `Ç`/`Ñ` y letras acentuadas de palabras;
  - badges numerados sin solaparse para los 66 glifos;
  - trazado perfecto = 3★ en todos los glifos, orden/dirección penalizados,
    trazo tembloroso = 3★, garabato lejano ≤ 1★;
  - palabras de ambos idiomas con glifos trazables;
  - presencia del arte validado en `www/img`.
- No hay tests de UI Android ni de navegador. La compilación y verificación
  de assets complementan las pruebas unitarias e instrumentadas.

Checklist manual recomendada al tocar UI/reglas/assets: crear/editar/borrar
perfil; cambiar `ca`/`es`; entrar en las 4 misiones; comprobar desbloqueo con 3★;
trazar guía exacta y trazo invertido; botón de altavoz en letras (Ç/Ñ incluidas);
revisar celebración e historial; recargar y comprobar persistencia; probar en
móvil real el gesto táctil y el audio; comprobar que no hay peticiones externas
en DevTools.

## Flujo de trabajo con Git y PRs

- **Estado a 17-dic-2026**: rama activa `fix/android-ci` (PR **#1**, *draft*,
  `fix/android-ci → main`) con toda la evolución de la app; `main` solo tiene
  `cdb8231 Initial commit` y `f672fec Add letter data and audio generation
  scripts...`. El PR #1 nació para corregir el cableado de `decodeAudio` en
  Gradle y ha acumulado el resto de commits de UI/arte.
- Flujo acordado: trabajar en rama (`fix/...`, `feat/...`) y abrir PR contra
  `main`; la fusión la aprueba y hace una persona. Para que la aprobación sea
  bloqueante de verdad con un asistente (Muse/Kali), usar una cuenta bot con
  rol *Write* y un PAT fine-grained limitado a este repo (`Contents`,
  `Pull requests`, `Workflows`), y proteger `main` con ruleset: PR obligatorio +
  1 aprobación + dismiss stale approvals + require approval of most recent
  reviewable push + check `build`/`web` + bloquear force-push y borrado; sin
  bypass. El detalle operativo está en [`AGENTS.md`](../AGENTS.md).
- Tamaño del diff: evita commitear `.mp3`/`.webp` decodificados; los `.b64`
  ocupan bastante (audios ~6,4 MB; arte ~decenas de MB en total), así que agrupa
  cambios de arte en commits coherentes.

## Problemas frecuentes

| Síntoma | Causa / solución |
|---|---|
| `gradle` no se reconoce | Usar `.\gradlew.bat` / `./gradlew` (wrapper incluido) |
| Error de Java al compilar | JDK 11 activo; usar JDK 17 (`JAVA_HOME` o Android Studio) |
| Gradle: `uses this output of task ':app:decodeAudio' without declaring...` | No volver a `assets.srcDir(buildDir...)`; mantener `addGeneratedSourceDirectory` (ver `app/build.gradle.kts`) |
| `prepare: ... letters.json not found` | Faltan `shared/letters.json`/`app/src/main/assets/letters.json`; ejecutar desde `apps/capacitor` |
| App web en blanco / «No s'han pogut carregar les dades» | Ejecutar `npm run prepare` y servir por HTTP (`npm run serve`), no abrir con `file://` |
| `Missing artwork` en Android | El nombre no está en `app/art-src/` / está en la lista retirada / el APK no incluyó `assets/art`; revisar `DecodeAssets` y la verificación |
| Mojibake en consola Windows | Los archivos son UTF-8; verificar con editor o Node antes de tocar acentos |
