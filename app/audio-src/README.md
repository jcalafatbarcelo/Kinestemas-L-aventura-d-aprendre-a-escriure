# Audios de Lletres màgiques: L'aventura d'aprendre a escriure

Audiodescripciones de las letras como **texto base64** (`*.mp3.b64`, líneas de
76 columnas), para poder subirlas y revisarlas en el repo como texto:

- **27 en catalán** `ca_*.mp3.b64` (incluida `ca_cedilla.mp3.b64`, la Ç),
  generadas con Matxa-TTS v2, voz femenina balear (speaker id 1; las muestras
  originales se etiquetaron al revés). **Uso no comercial**, no cubiertas por
  la licencia MIT del código: ver `NOTICE` en la raíz.
- **27 en español** `es_*.mp3.b64` (incluida `es_enye.mp3.b64`, la Ñ),
  sintetizadas con el TTS de Muse (`/opt/hatch/bin/tts`, voz por defecto,
  `es`).

Al compilar, la tarea Gradle `decodeAudio` (en `app/build.gradle.kts`)
decodifica cada `.mp3.b64` a `assets/audio/*.mp3` dentro del APK. Los MP3 de
`app/src/main/assets/audio/` son copias de trabajo locales generadas por el
script; la fuente que se commitea es este directorio.

## Regenerar / verificar

```bash
# Sintetizar los que falten (o todos con --force) y refrescar el base64.
# Hace falta un Python con onnxruntime + numpy y el modelo ONNX de Matxa.
python3 tools/generate_audio.py --matxa-model /ruta/matxa_v2_wavenext.onnx --verify

# Sin sintetizar: solo refrescar el base64 desde los MP3 existentes y
# verificar duración, volumen (nada de silencios) y round-trip base64→MP3.
python3 tools/generate_audio.py --encode-only --verify
```

Los textos hablados salen de `tools/letters_data.py` (`audio_text`), los
mismos del panel de cada letra.
