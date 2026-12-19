# Decisiones técnicas y deuda conocida

Resumen: registro estilo ADR (ligero) destilado de los commits y del PR #1, más
la lista de deuda técnica y próximos pasos. Fecha de corte: **17-dic-2026**.

## Contexto de repositorio y PR consultados

- Repo: `jcalafatbarcelo/Kinestemas-L-aventura-d-aprendre-a-escriure`.
- `main`: `cdb8231 Initial commit` + `f672fec Add letter data and audio
  generation scripts for Catalan and Spanish`.
- Rama activa `fix/android-ci` (misma punta que `origin/fix/android-ci`),
  **PR #1 abierto en draft** (`fix/android-ci → main`): «Fix Android CI: wire
  decodeAudio output into assets source set». Nació para desbloquear Gradle y
  acabó acumulando 50+ commits de app, arte, renombrado y skin.
- Historial reciente relevante: `ea525e1` hardening del servidor, `9b0aace`
  `allowBackup=false`, `097531c` aclaración de licencias de audio, `ba90aab`
  documentación de la duplicación de glifos, commits de `DecodeAssets`
  (`8301403`, `cd1caa8`, `5c6a51c`, `e5af124`, `1eba1a8`, `f83956f`, `e8cb193`),
  integración de arte (`04c2a2a`, `150e287`, `77f818c`), rediseño/skin y
  renombrado a «Lletres màgiques» (`0070999`, `dcb5055`, `4108eb6`,
  `fab7821`, `6102be6`, `29220b6`, `d2eb048`).

## Decisiones (ADR ligero)

| # | Decisión | Motivo | Consecuencia |
|---|---|---|---|
| 1 | **Monorepo con doble frontend**: nativa Kotlin/Compose + web vanilla/Capacitor | Tener app Android nativa y versión web embebible/empaquetable | Duplicación de UI, reglas y textos; obligación de mantener paridad |
| 2 | **Web sin framework ni build** (`app.js`, `styles.css`, `index.html`) | Cero dependencias para probar/servir; fácil de incrustar en asistentes | `app.js` monolítico (~970 líneas); sin tipado ni bundler |
| 3 | **Assets en base64 commiteados** (`*.mp3.b64`, `*.webp.b64`) | Poder subir/revisar binarios como texto y evitar binarios opacos en el repo | Repo más pesado; decodificación en build/prepare; duplicación de arte y datos entre `app/` y `shared/` |
| 4 | **Datos de letras generados con Python** (`tools/letters_data.py`) | Fuente única para letras, gestos, ejemplos, palabras y textos de audio | El script solo escribe `app/src/main/assets/letters.json`; `shared/letters.json` se copia a mano |
| 5 | **Trazos en dos fuentes**: `shared/glyphs.json` y `Glyphs.kt` | Cada frontend usa su lenguaje sin parser JSON en Kotlin | Cambios de trazo deben hacerse dos veces; `check.mjs` solo valida la web |
| 6 | **App 100% offline y privada**: sin permiso `INTERNET`, `allowBackup=false`, sin cuentas/analytics | App infantil; minimizar datos y superficie | Sin sincronización entre dispositivos; nombre y progreso solo locales |
| 7 | **Persistencia local JSON**: SharedPreferences en nativa, `localStorage` en web, con migración legacy | Sencillez y robustez ante datos dañados | Formatos de clave divergen entre plataformas (mayúsculas/minúsculas; nivel fácil sin sufijo en web) |
| 8 | **Assets generados vía `DecodeAssets` + `androidComponents.onVariants`** (PR #1) | Declarar dependencia implícita entre `decodeAudio` y las tareas de assets de AGP 8 | No volver a `assets.srcDir` directo; mantenimiento de tarea custom y verificación postal |
| 9 | **Verificación de arte dentro del APK** al final del build | Evitar que un fallo de assets cacheados entregue el skin plano sin ilustraciones | Solo comprueba el APK debug si existe; el AAB no se inspecciona |
| 10 | **Servidor de desarrollo endurecido**: loopback, path check con separador, `nosniff` | Evitar exposición en LAN y traversal de rutas | Solo afecta a `npm run serve` (desarrollo) |
| 11 | **CI con Gradle Wrapper 8.9, actions fijadas a SHA, permisos read-only, jobs `web` y `build`** | Reproducibilidad y cadena de suministro; validar lógica web además de compilar | `main`/PRs tardan dos jobs; artifacts sin firmar |
| 12 | **Arte retirado por lista negra duplicada** (`retiredArt` en Gradle y `prepare.mjs`) | Poder retirar ilustraciones sin borrarlas inmediatamente del repo | Los 9 `.webp.b64` retirados siguen commiteados; hay que sincronizar dos listas |
| 13 | **Renombrado a «Lletres màgiques» y nueva skin de gremio** | Validación de Jaume/Muse del logo y arte infantil | Nombres de artifacts/paquete siguen siendo `kinestemas*`; restos del nombre antiguo en docs/scripts |
| 14 | **Licencias**: código MIT; todos los audios fuera de MIT y no comerciales; aviso LEK | Cumplimiento legal con Matxa-TTS y TTS de Muse | Publicar requiere cuenta/keystore y, si hay uso comercial, sustituir todos los audios |

## Deuda técnica y próximos pasos

| Área | Situación | Propuesta |
|---|---|---|
| Glifos | `shared/glyphs.json` y `Glyphs.kt` duplicados | Generar `glyphs.json` desde Kotlin o viceversa, o compartir recurso JSON en Android y test de paridad |
| Datos de letras | `letters_data.py` no actualiza `shared/letters.json` | Hacer que el script escriba ambas copias (o unificar en `shared/` y enlazar/copiar en Gradle) |
| Arte duplicado | `app/art-src` y `shared/art` idénticos (56 archivos) | Unificar en `shared/art` y que Gradle lea de ahí; una sola lista `retiredArt` |
| Arte retirado | 9 `.webp.b64` retirados siguen commiteados; `shared/hero-dragon.svg` legado sigue en `shared/` | Borrar los archivos retirados y el SVG; actualizar `shared/art/README.md` |
| Verificación Android | `doLast` solo valida APK debug existente; no valida AAB ni contenido de audio | Inspeccionar el artefacto generado por variante y comprobar también audios |
| Tests | Hay tests web, unitarios Kotlin de progreso/glifos e instrumentados de persistencia; faltan scoring, paridad de geometría y UI | Ampliar las pruebas Kotlin y comprobar la paridad entre Kotlin y JS |
| Documentación | README raíz y `apps/capacitor/README.md` con detalles obsoletos (comando `gradle` sin wrapper, frase cortada del dragón, SVG, licencia de audios españoles, conteo de arte) | Actualizarlos o delegar en `docs/`; mantener `AGENTS.md` al día |
| Naming | Artifacts `kinestemas-*`, package `com.jcalafatbarcelo.kinestemas`, workflows con prefijo viejo; título nuevo «Lletres màgiques» | Decidir si se mantiene el `applicationId` (recomendable por compatibilidad) y solo se actualizan nombres visibles/artifacts |
| Web | `app.js` monolítico con plantillas en `innerHTML`; `esc()` manual | Si crece, separar módulos o al menos helpers de render; mantener el escape |
| Release | Sin `signingConfigs` ni keystore; `versionCode = 1` | Configurar firma por variables de entorno/secretos y política de versiones |
| Licencias | Arte sin licencia explícita en `NOTICE` | Aclarar términos de las ilustraciones (autoría, permiso de reutilización) |
| Internacionalización | Textos `ca`/`es` inline duplicados en nativa y web | Mantener paridad al editar; valorar archivos de recursos si crecen |
| Repositorio | Trabajo acumulado en PR #1 draft; `main` desactualizado | Revisar y fusionar PR #1 (o dividir en PRs temáticos) y activar ruleset de protección |

## Cómo mantener este documento

Cuando se tome una decisión que afecte a arquitectura, datos, seguridad,
licencias o flujo de trabajo, añade una fila a la tabla de decisiones con el
commit/PR que la respalda y actualiza la deuda si se resuelve.
