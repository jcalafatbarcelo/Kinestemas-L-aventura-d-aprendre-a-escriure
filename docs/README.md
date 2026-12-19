# Documentación de Lletres màgiques

Documentación técnica y funcional del proyecto **Lletres màgiques: L'aventura
d'aprendre a escriure** (monorepo Android nativo + web/Capacitor).

## Cómo se muestra esta documentación

- **Markdown dentro de `docs/`**, versionado junto al código y enlazado desde
  este índice. GitHub lo renderiza directamente en la web (tablas, bloques de
  código, enlaces relativos y diagramas **Mermaid**), y cualquier editor
  (VS Code, Android Studio, OpenCode) lo previsualiza sin herramientas extra.
- **Sin generador de sitio por ahora**: el proyecto es pequeño y no necesita
  MkDocs/Docusaurus. Si más adelante se quiere publicar en GitHub Pages, estos
  mismos `.md` sirven tal cual (MkDocs Material los renderiza sin reescribirlos).
- **Diagramas en Mermaid**, no imágenes: se mantienen en texto y se ven en GitHub.
  Para capturas de pantalla futuras, usar `docs/img/` (aún no existe).
- **Idioma**: español, con los textos de interfaz en catalán/español tal como
  aparecen en la app.
- **Convención**: cada documento empieza por un resumen de una frase, usa
  tablas para datos comparables y recetas numeradas para procedimientos. Los
  hechos que cambian con el tiempo llevan fecha explícita («Estado a 17-dic-2026»).

## Índice

| Documento | Qué cubre | Cuándo consultarlo |
|---|---|---|
| [arquitectura.md](arquitectura.md) | Componentes, pantallas, flujo de datos, persistencia y duplicaciones entre nativa y web | Antes de tocar cualquier pantalla o modelo |
| [juego-y-reglas.md](juego-y-reglas.md) | Misiones, kinestemas, niveles/desbloqueo, puntuación del trazado, estrellas e historial | Al cambiar reglas, UI de juego o tests |
| [datos-y-assets.md](datos-y-assets.md) | Esquema de `letters.json`/`glyphs.json`, pipeline de audio y arte en base64, recetas de edición | Al añadir letras, sonidos, trazos o ilustraciones |
| [desarrollo.md](desarrollo.md) | Entorno, comandos web y Android, CI, artifacts, PRs y release | Al montar el entorno, compilar o abrir un PR |
| [seguridad-privacidad-licencias.md](seguridad-privacidad-licencias.md) | Permisos, privacidad infantil, hardening web y licencias (MIT vs audios) | Antes de publicar, reutilizar o añadir dependencias |
| [decisiones-tecnicas.md](decisiones-tecnicas.md) | Decisiones extraídas de commits/PRs y deuda técnica conocida | Para entender el porqué de la estructura actual |
| [roadmap-arquitectura.md](roadmap-arquitectura.md) | Arquitectura objetivo, fases posteriores y criterios de aceptación | Antes de reorganizar Android o proponer nuevas capas |

También existe [`AGENTS.md`](../AGENTS.md) en la raíz como guía operativa breve
para agentes de código; resume reglas y comandos, y enlaza a estos documentos.

## Qué requiere documentación (análisis)

Se priorizó por **riesgo de error si no está escrito** y **frecuencia de uso**:

| Área | Por qué documentarla | Dónde está | Estado |
|---|---|---|---|
| Arquitectura y pantallas | Dos frontends en paralelo; cambios de UI deben mantener paridad | `arquitectura.md` | ✅ Documentado |
| Reglas de juego | Puntuación, desbloqueo y migración tienen invariantes fijadas por commits y por `check.mjs` | `juego-y-reglas.md` | ✅ Documentado |
| Datos y assets | Pipeline no evidente (base64 commiteado, decodificación en build, fuentes duplicadas, arte retirado) | `datos-y-assets.md` | ✅ Documentado |
| Desarrollo, CI y PRs | Wrapper, jobs, artifacts, rama/PR activos y flujo de aprobación | `desarrollo.md` | ✅ Documentado |
| Seguridad, privacidad y licencias | Requisito legal (audios no comerciales, aviso LEK) y promesa de app offline sin permisos | `seguridad-privacidad-licencias.md` | ✅ Documentado |
| Decisiones y deuda técnica | Los mensajes de commit/PR explican decisiones que no se ven en el código | `decisiones-tecnicas.md` | ✅ Documentado |
| Guía de uso para familias/docentes | Explicar misiones, niveles, audio y privacidad en lenguaje no técnico | — | ⏳ Pendiente (crear `guia-de-uso.md` con capturas) |
| Contribución | Proceso de rama/PR, estilo y licencias para colaboradores externos | parcialmente en `AGENTS.md`/`desarrollo.md` | ⏳ Pendiente (`CONTRIBUTING.md`) |
| Cambios / versiones | Qué cambió entre versiones del APK | — | ⏳ Pendiente (seguir `Keep a Changelog` o releases de GitHub) |
| Ficha de Play Store | Textos, capturas, política de privacidad y firma | — | ⏳ Pendiente (bloqueado por cuenta/keystore) |
| API pública | No aplica: no hay backend ni librería | — | N/A |

## Estado breve del repositorio (17-dic-2026)

- **App actual**: «Lletres màgiques», monorepo con nativa Kotlin/Compose y web
  vanilla/Capacitor; 47 ilustraciones activas, 23 avatares, 54 audios, 66 glifos
  (letras, números y variantes con acento resueltas en código).
- **Rama de trabajo**: `fix/android-ci` con PR #1 en *draft* hacia `main`;
  `main` solo contiene el commit inicial y `tools/`. El workflow **Android CI**
  ejecuta `web` (Node 20 + `npm run check`) y `build` (JDK 17 + Gradle Wrapper
  8.9 → APK debug y AAB release sin firmar como artifacts).
- **Sin backend ni red**: nativa sin permisos (`allowBackup="false"`), web
  autocontenida; datos solo en el dispositivo.
- **Licencias**: código MIT; **todos los audios** (catalán Matxa-TTS y español
  Muse TTS) son de uso no comercial y no están cubiertos por MIT (ver
  [`NOTICE`](../NOTICE)).
