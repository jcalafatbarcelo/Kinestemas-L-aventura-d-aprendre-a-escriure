# Lletres màgiques: L'aventura d'aprendre a escriure 🧙🐉

Monorepo open source con dos versiones de la misma app para que los peques
aprendan a escribir trazando con el dedo, en **catalán y español**, con los
gestos de los **kinestemas**:

- 🤖 **Android nativa en Kotlin + Jetpack Compose** (raíz + `app/`).
- 🌐 **Web / Capacitor** en [`apps/capacitor/`](apps/capacitor/), reutilizable
  en un asistente tipo Muse o empaquetable con Capacitor para Android/iOS.

Ambas comparten datos de letras (`shared/letters.json`) y los
audios de las letras (`app/audio-src/*.mp3.b64`, decodificados al compilar o
al preparar la web).

Sin internet, sin cuentas y sin anuncios: los perfiles y el progreso se
guardan solo en el dispositivo.

## Documentación

La documentación técnica y funcional está en [`docs/`](docs/README.md):
[arquitectura](docs/arquitectura.md), [juego y reglas](docs/juego-y-reglas.md),
[datos y assets](docs/datos-y-assets.md), [desarrollo](docs/desarrollo.md),
[seguridad, privacidad y licencias](docs/seguridad-privacidad-licencias.md) y
[decisiones técnicas](docs/decisiones-tecnicas.md). Los agentes de código deben
leer también [`AGENTS.md`](AGENTS.md).

## Qué incluye

- 👥 **Perfiles de jugador** locales (nombre + personaje), cada uno con sus
  estrellas, progreso por idioma e historial de retos («Mi historia» / «La
  meva història»).
- 🗺️ **Cuatro misiones**: mayúsculas, minúsculas, números 0–9 y palabras, en
  catalán (con **Ç**) y español (con **Ñ**).
- ✋ **Letras en orden de kinestemas**: vocales (O I A U E), sonidos continuos,
  forzados, breves y especiales. Cada letra tiene su panel con el gesto con la
  mano izquierda, el sonido, un ejemplo con dibujo y los trazos numerados en
  orden de escritura, con color por dirección:
  🔵 bajar · 🟢 derecha · 🟣 diagonal · 🔴 curva · 🌸 detalle.
  La **M/m** es la mano en la mejilla, labios juntos, notando la vibración.
- ✍️ **Trazado libre con el dedo**: se puede empezar por cualquier trazo, ir
  en dirección contraria, salirse y volver, con la tinta real del dedo. Los
  círculos numerados (sin solaparse) y las flechas solo enseñan el orden; no
  son un raíl y no hay estrella guía al jugar. La puntuación juzga el intento
  (cercanía, orden de trazos, dirección y recorrido extra): empezar por el
  trazo 2 o hacer un trazo al revés cuesta una estrella. La celebración
  muestra siempre las estrellas del último intento, con la mejor marca en
  pequeño si es mayor; la marca guardada nunca baja y el historial registra
  cada intento con sus estrellas reales.
- 🛡️ **Dificultad por reto**: fácil (círculos numerados y flechas), medio
  (círculos numerados, sin flechas) y difícil (sin círculos numerados ni
  flechas). El siguiente nivel se desbloquea al conseguir 3 estrellas, con
  estrellas propias por nivel e historial por nivel.
- 🔊 **Audiodescripción** de cada letra con un botón grande de altavoz, en
  catalán (voz balear femenina de Matxa) y en español, para que puedan usarla
  sin saber leer todavía.

> **Aviso LEK:** los gestos son una adaptación inspirada en los principios
> públicos del método LEK (*Lectura y escritura por kinestemas*), no los
> gestos oficiales exactos de su guía impresa. Este proyecto no está afiliado
> al método LEK.

## Licencias (importante)

- **Código: open source con licencia [MIT](LICENSE).** Puedes usarlo,
  modificarlo y compartirlo, también comercialmente, manteniendo el aviso de
  copyright.
- **Audios en catalán: NO están cubiertos por la MIT.** Se generaron con
  **Matxa-TTS v2** (Barcelona Supercomputing Center / Projecte Aina), cuya
  licencia es de **uso no comercial**; el uso comercial requiere licenciar
  con los artistas de voz. Si reutilizas el proyecto comercialmente, debes
  regenerar o sustituir esos audios. Detalle y atribución en
  [NOTICE](NOTICE).

## Compilar e instalar

### Android nativa (Kotlin)

Requisitos: JDK 17 y Android SDK (API 35), o simplemente Android Studio.

```bash
# APK de depuración (instalable directamente)
gradle :app:assembleDebug
# queda en app/build/outputs/apk/debug/app-debug.apk

# Instalar en un móvil conectado por USB con depuración activada
adb install app/build/outputs/apk/debug/app-debug.apk
```

Sin compilar nada: cada push a `main` ejecuta el workflow
[Android CI](.github/workflows/android.yml), que deja el APK debug como
*artifact* descargable en la pestaña **Actions** del repositorio. Ese APK se
puede instalar en Android permitiendo «instalar apps desconocidas» para el
navegador o el gestor de archivos.

Datos técnicos: `applicationId = com.kitsuneproject.lletresmagiques`,
`minSdk = 26` (Android 8.0+), `targetSdk = 35`, Kotlin 2.0.21, AGP 8.7.3,
Gradle 8.9.

### ¿Y Google Play?

Falta lo que no se puede commitear: una **clave de firma de release**
(keystore) y una cuenta de desarrollador de Play Console. Con eso habría que
configurar `signingConfigs` en `app/build.gradle.kts` (leyendo las credenciales
de variables de entorno o de `local.properties`, nunca del repo), generar el
AAB firmado con `gradle :app:bundleRelease` y subirlo a Play Console. El
workflow ya genera el AAB sin firmar como artifact para comprobar que empaqueta.

### Web / Capacitor

```bash
cd apps/capacitor
npm run serve     # web local en http://localhost:8080 (sin instalar nada)
npm run check     # tests de lógica (dificultad, progreso, Ç/Ñ, trazado)
npm install       # solo para empaquetar con Capacitor
npm run cap:add:android   # primera vez: crea el proyecto Android
npm run android           # prepara datos/audios, sincroniza y abre Android Studio
```

Detalle en [`apps/capacitor/README.md`](apps/capacitor/README.md).

## Estructura

```
app/src/main/java/com/kitsuneproject/lletresmagiques/
  MainActivity.kt   UI Compose: perfiles, misiones, trazado, historial
  Model.kt          datos de letras + persistencia local (SharedPreferences)
  Glyphs.kt         trazos de letras/números, orden y colores por dirección
app/src/main/assets/
  letters.json      letras, kinestemas, ejemplos, palabras (generado)
app/audio-src/      audiodescripciones ca_*.mp3.b64 / es_*.mp3.b64
                    (base64; la tarea Gradle `decodeAudio` las decodifica a
                    assets/audio/*.mp3 dentro del APK al compilar)
apps/capacitor/     versión web/Capacitor (www/ + scripts/prepare.mjs)
shared/             letters.json (compartido) + glyphs.json (solo web) +
tools/
  letters_data.py   fuente única de los datos de letras
  generate_audio.py regenera los audios (Matxa en catalán, TTS en español)
```

Para regenerar `letters.json` tras tocar los datos:
`python3 tools/letters_data.py`. Para regenerar los audios hace falta el
modelo ONNX de Matxa y un Python con `onnxruntime` + `numpy`; ver la cabecera
de `tools/generate_audio.py`. Ojo: la voz balear femenina aprobada es el
*speaker id 1* del modelo (las muestras originales se etiquetaron al revés).
El script deja los MP3 en `app/src/main/assets/audio/` y, en la misma pasada,
su base64 en `app/audio-src/*.mp3.b64`, que es lo que se commitea (la tarea
Gradle `decodeAudio` lo decodifica dentro del APK). Sin resintetizar nada:
`python3 tools/generate_audio.py --encode-only --verify` refresca el base64
y comprueba duración, volumen (nada de silencios) y que cada `.b64` decodifica
exactamente a su MP3. Son 27 audios en catalán (con Ç) y 27 en español
(con Ñ).

## Privacidad

La app no pide permiso de internet ni ningún otro permiso. Todo (perfiles,
estrellas, historial) vive en el almacenamiento privado de la app en el
dispositivo y se borra al desinstalarla.

## Trazos: dos fuentes que deben coincidir

Ojo al cambiar un trazo: `shared/glyphs.json` es la fuente de la versión
web/Capacitor, mientras que la app nativa usa `Glyphs.kt`
(`app/src/main/java/com/kitsuneproject/lletresmagiques/Glyphs.kt`). Hoy son
dos copias del mismo dato: cambiar el orden o la forma de un trazo exige
tocar ambos sitios (o unificarlos generando uno desde el otro) para que
las dos versiones no diverjan.
