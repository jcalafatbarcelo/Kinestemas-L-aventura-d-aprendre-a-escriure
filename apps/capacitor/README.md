# Lletres màgiques: L'aventura d'aprendre a escriure — versión web / Capacitor 🌐🏰

La app infantil de kinestemas como **web app** (HTML/CSS/JS sin framework),
empaquetable con [Capacitor](https://capacitorjs.com) para Android y
reutilizable dentro de un asistente o cualquier webview. Comparte datos,
textos y audios con la app nativa Kotlin. (El prototipo web original se
llamaba «Writing Wizard»; el nombre visible actual es el de arriba.)

Incluye lo mismo que la nativa: perfiles locales (en `localStorage`),
misiones de mayúsculas, minúsculas, números y palabras en catalán (Ç) y
español (Ñ), letras en orden de kinestemas con su gesto, panel con colores
por dirección (🔵 bajar · 🟢 derecha · 🟣 diagonal · 🔴 curva · 🌸 detalle)
y audiodescripción 🔊 en ambos idiomas —también para Ç y Ñ, con respaldo
al otro idioma si falta el suyo—, trazado con el dedo, varita de
demostración 🪄, de 1 a 3 estrellas según la precisión y «Mi historia».

### Dificultad por reto

- 🌱 **Fácil**: círculos numerados (sin solaparse) y flechas de dirección.
- ⚔️ **Medio**: círculos numerados, sin flechas.
- 🐉 **Difícil**: sin flechas y sin círculos numerados.

El trazado es libre en todos los niveles: se puede empezar por cualquier
trazo, ir en dirección contraria, salirse y volver, sin estrella guía ni
raíl. La puntuación juzga cercanía, orden, dirección y recorrido extra;
empezar por el trazo 2 o revertir un trazo cuesta una estrella. La
celebración muestra el último intento (con la mejor marca en pequeño si es
mayor), la marca guardada nunca baja y el historial guarda cada intento con
sus estrellas reales. El dragoncito de la celebración es

El nivel siguiente se desbloquea **por reto, perfil e idioma** al conseguir
3 ⭐ en el nivel anterior de ese mismo reto. Cada nivel tiene sus propias
estrellas, visibles en la rejilla, en el selector de nivel de la pantalla de
trazado y en «Mi historia» (totales y detalle por misión y nivel, e
historial de intentos con su nivel). El progreso guardado antes de que
existiera la dificultad se conserva como nivel fácil (las claves antiguas
`idioma:MISIÓN:item` son el fácil; medio/difícil añaden `:medium`/`:hard`).

Skin aprobada: gremio de aventureros diurno para niños, anime limpio,
colores planos sin degradados, sombras planas, botones cuadrados grandes
tipo casilla RPG, hojas de misión con fondo ilustrado ligero (SVG) sobre el
tablero de madera miel protagonista; paleta madera miel / pergamino claro /
verde hoja / azul cielo / ámbar, con colores fuertes solo para lo
funcional. La celebración se adapta al móvil sin recortes.

## Usarla como web

```bash
npm run prepare    # sincroniza datos y audios a www/ (ver «Datos» abajo)
npm run serve      # prepare + servidor estático sin dependencias en :8080
npm run check      # node --check + prepare + tests de lógica sin navegador
```

`npm install` solo hace falta para Capacitor; la web no tiene dependencias.
También vale cualquier servidor estático sobre `www/` tras el `prepare`
(p. ej. `python3 -m http.server -d www`). Abrir `index.html` con `file://`
no funciona porque los datos se cargan con `fetch`.

## Usarla en un asistente (tipo Muse)

Sirve o incrusta la carpeta `www/` (tras `npm run prepare`) como página web:
es autocontenida, no hace llamadas de red salvo sus propios archivos, y
guarda perfiles y progreso en `localStorage` del webview. Si el asistente
necesita persistencia entre sesiones, su webview debe conservar el
`localStorage` del origen.

## Compilarla para Android con Capacitor

```bash
npm install
npm run cap:add:android   # genera el proyecto android/ (no se commitea)
npm run cap:sync          # prepare + cap sync android
npm run cap:open          # abre Android Studio para compilar/instalar
npm run android           # prepare + sync + open, todo en uno
```

`cap:add:android` y `cap:sync` sincronizan también el icono Android de la app.
Si el proyecto Android ya existe, `npm run cap:icon` actualiza sus recursos
generados. La imagen adaptable procede de `app/src/main/res/drawable-nodpi/`;
los PNG para versiones Android anteriores a la API 26 están en
`resources/android/`. El script sobrescribe los recursos de icono del proyecto
generado `android/`. Esto no configura iconos iOS.

`appId` de Capacitor: `com.kitsuneproject.lletresmagiques.web` (distinto del de la
nativa para poder instalar ambas a la vez). `appName`:
«Lletres màgiques: L'aventura d'aprendre a escriure».

### Si ya existe un proyecto Android generado con el identificador anterior

Cambiar `appId` en `capacitor.config.json` y ejecutar `cap:sync` no garantiza
que se modifique el `applicationId` del proyecto Android ya generado. Antes de
regenerarlo, conserva `apps/capacitor/android/` fuera de esa ruta y revisa sus
cambios nativos, configuración y firma; puede contener trabajo no versionado.
No borres la copia hasta comprobar que has recuperado lo necesario.

Con `android/` respaldado y ya fuera de `apps/capacitor/`, ejecuta:

```bash
npm run cap:add:android
npm run cap:sync
```

Reaplica y revisa los cambios nativos necesarios sobre el proyecto nuevo.
Comprueba `applicationId` y `namespace` en `android/app/build.gradle`, el
paquete de `MainActivity` y el manifest; compila el APK y verifica su
identificador. El identificador nuevo instala otra aplicación y no traslada
automáticamente el `localStorage` del identificador anterior.

## Datos: estructura que espera `scripts/prepare.mjs`

Estructura canónica (la que se prefiere, en este orden):

```
../../shared/letters.json
../../shared/glyphs.json
../../shared/audio-src/<nombre>.mp3.b64   # base64 → se decodifica a www/audio/
../../shared/audio/<nombre>.mp3           # mp3 directo → se copia
```

Mientras la nativa siga siendo dueña de los archivos, hay *fallbacks*
(la primera fuente que tenga cada archivo gana; las demás no lo pisan):

```
../../app/audio-src/<nombre>.mp3.b64
../../app/src/main/assets/letters.json
../../app/src/main/assets/glyphs.json
../../app/src/main/assets/audio/<nombre>.mp3
```

`prepare` copia los JSON a `www/data/`, decodifica/copia los audios a
`www/audio/` (limpiando los obsoletos), dice de dónde salió cada cosa y
avisa de los audios de letra que aún falten según `letters.json` (el
altavoz mostrará un aviso en esas letras; no es un error fatal). Edita los
datos en su fuente, no en `www/data/` ni `www/audio/` (están en
`.gitignore` porque se generan).

## Licencias y aviso LEK

- Código con licencia **MIT** (ver `../../LICENSE`).
- Los audios en catalán son de **Matxa-TTS, uso no comercial**, y no están
  cubiertos por la MIT: para un uso comercial hay que regenerarlos o
  sustituirlos. Ver `../../NOTICE`.
- **Aviso LEK:** los gestos son una adaptación inspirada en los principios
  públicos del método LEK (*Lectura y escritura por kinestemas*), no los
  gestos oficiales exactos de su guía impresa. Este proyecto no está
  afiliado al método LEK. El mismo aviso se muestra en la pantalla
  «Sobre l'app» de la propia app.
