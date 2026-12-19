# Seguridad, privacidad y licencias

Resumen: la app es offline por diseño (sin permisos de red en Android, sin
peticiones externas en la web), guarda datos de menores solo en el dispositivo
y separa claramente la licencia MIT del código de las restricciones no
comerciales de **todos** los audios.

## Modelo de amenaza y superficie

| Aspecto | Estado actual | Evidencia |
|---|---|---|
| Red en Android | Sin permiso `INTERNET` ni otros permisos | `app/src/main/AndroidManifest.xml` solo declara la activity launcher |
| Red en web | Solo carga local `data/`, `audio/`, `img/`; sin CDN, fuentes remotas ni APIs | `apps/capacitor/www/app.js`, `index.html`, `styles.css` |
| Backend / cuentas | No existen | — |
| Analítica / anuncios / SDKs | Ninguno | Dependencias nativas solo AndroidX/Compose/Material3; web sin runtime deps |
| Componentes exportados | Solo `MainActivity` con intent-filter `MAIN`/`LAUNCHER` (necesario), `screenOrientation=portrait` | `AndroidManifest.xml` |
| WebView / JS bridges | No se usa WebView en nativa; sin `addJavascriptInterface`, `loadUrl`, `Runtime.exec` ni `ProcessBuilder` | búsqueda en `app/src/main/java` |
| Almacenamiento | Nativa: `SharedPreferences("kinestemas")` `MODE_PRIVATE`; web: `localStorage` | `Model.kt`, `app.js` |
| Copias de seguridad | `android:allowBackup="false"` (evita que nombres/perfiles salgan en backups de Android) | `AndroidManifest.xml` |
| Secretos | Ninguno en el repo; sin keystore ni `local.properties` commiteados | `.gitignore`, escaneo de commits/archivos |
| CI | `permissions: contents: read`; actions fijadas a SHA; sin secretos ni publicación | `.github/workflows/android.yml` |

### Hardening de la app web

- Todo texto dinámico que se inserta con `innerHTML` pasa por `esc()`
  (`& < > " '`), incluido el nombre de perfil en el atributo `value`. El único
  uso sin escapar es un `confirm()` con el nombre del perfil, que es texto
  plano y no ejecuta HTML.
- `serve.mjs` (solo desarrollo) escucha en `127.0.0.1`, valida la ruta
  normalizada contra `www + separador` (evita traversal a directorios hermanos
  `www-*`), añade `X-Content-Type-Options: nosniff` y responde 404 ante errores.
- Los datos de la web viven en `localStorage` del origen; en Capacitor queda en
  el almacenamiento privado del WebView de la app.

### Privacidad de menores

- Los perfiles solo contienen **nombre visible** (máx. 24 caracteres), avatar,
  estrellas e historial local; no se pide edad, email, cuenta, ubicación ni
  contactos. No hay publicidad ni perfilado.
- `allowBackup="false"` y desinstalar la app borra los datos (SharedPreferences
  y localStorage de la app).
- Al publicar en Play Store: preparar política de privacidad acorde (app
  infantil, sin datos personales recogidos) y revisar la ficha.

## Licencias (crítico)

| Activo | Licencia / términos | ¿Uso comercial? |
|---|---|---|
| Código y documentación | **MIT** ([`LICENSE`](../LICENSE)) | Sí, manteniendo copyright/aviso |
| Audios en catalán (`app/audio-src/ca_*.mp3.b64`, 27) | **Matxa-TTS v2** (BSC-CNS / Projecte Aina), voz balear femenina; **no cubiertos por MIT** | **No** sin licenciar voces; sustituir para uso comercial |
| Audios en español (`app/audio-src/es_*.mp3.b64`, 27) | **TTS de Muse**; **no cubiertos por MIT**, compartidos solo para uso familiar y educativo no comercial | **No**; sustituir para uso comercial |
| Ilustraciones (`app/art-src`, `shared/art`) | Sin licencia explícita en `NOTICE`/`LICENSE` más allá del proyecto | Aclarar antes de reutilizar comercialmente |
| Método LEK | Los gestos son una **adaptación** inspirada en principios públicos del método LEK; no son los oficiales de su guía impresa | El proyecto no está afiliado ni avalado por LEK |

- **Resumen comercial**: el código es MIT, pero **todos los audios** (catalán y
  español) quedan fuera de MIT y son de uso no comercial; para reutilizar
  comercialmente hay que **eliminar y regenerar/sustituir todos los audios**.
- `NOTICE` es la fuente de verdad legal junto con `LICENSE`; la pantalla «Sobre
  l'app» y la leyenda del trazado muestran el aviso LEK y la atribución de
  Matxa. No eliminar esos textos.
- `tools/generate_audio.py` documenta cómo se generaron los audios (modelo
  Matxa, speaker id 1, TTS de Muse); regenerar para uso comercial requiere
  fuentes/ voces con derechos adecuados.

## Checklist antes de añadir dependencias o cambios

- [ ] ¿La función puede hacerse sin red, sin permisos nuevos y sin librerías
      externas? (Por defecto, sí.)
- [ ] Si se añade una action de GitHub, ¿se fija a SHA y el workflow sigue con
      `permissions: contents: read`?
- [ ] ¿Algún texto de usuario se inserta sin `esc()` en HTML?
- [ ] ¿Se commitea algún binario generado, keystore, token o `local.properties`?
- [ ] ¿Se ha mantenido `NOTICE`, `LICENSE`, atribución de Matxa y aviso LEK?
- [ ] ¿El cambio en web tiene su gemelo en nativa (o viceversa) y pasa
      `npm run check` + build de CI?
