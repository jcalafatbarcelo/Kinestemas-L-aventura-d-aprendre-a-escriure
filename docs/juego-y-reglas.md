# Juego y reglas

Resumen: app infantil para trazar letras, números y palabras en catalán y
español con gestos de kinestemas. El trazado es libre y se evalúa al terminar;
hay tres niveles por reto que se desbloquean con 3 estrellas en el nivel
anterior.

## Contenido y datos

- **Idiomas**: catalán (`ca`) y español (`es`), conmutables desde la barra
  superior; el idioma se persiste.
- **Alfabetos**: 27 letras en cada uno en orden de kinestemas:
  `O I A U E · M S F L N · Ç/Ñ · B D G V Z J · P T C K Q · R H X Y W`.
  `letters.json` tiene 28 entradas (27 catalanas + la Ñ, que no está en `order_ca`).
- **Agrupación**: `vocales`, `continuos`, `forzados`, `breves`, `especiales`.
- **Palabras** (15 por idioma), p. ej. `ca`: sol, mar, gat, gos, peix, lluna,
  casa, flor, braç, drac, tren, mà, ull, nas, ou; `es`: …, piña, tren, mano,
  ojo, nariz, huevo, ñu.
- **Dígitos**: 0–9; cada uno tiene nombre hablado/mostrado por idioma
  (`zero…nou` / `cero…nueve`).
- **Audios de letra**: 27 en catalán (incluida `ca_cedilla` para la Ç) y 27 en
  español (incluida `es_enye` para la Ñ). Si falta el audio del idioma actual, la
  app intenta el otro idioma; si no hay ninguno, muestra aviso.

## Misiones

| Misión (`Mission`) | Ítems | Vista en rejilla |
|---|---|---|
| `UPPER` | 27 mayúsculas del idioma (incluye Ç en ca / Ñ en es) | Agrupadas por grupo de kinestemas |
| `LOWER` | Las mismas 27 en minúscula | Agrupadas por grupo |
| `NUMBERS` | `0`–`9` | Rejilla numérica con nombre del dígito |
| `WORDS` | 15 palabras del idioma | Tarjetas de palabras; se trazan letra a letra |

Cada tarjeta de la rejilla muestra las estrellas conseguidas por nivel del
reto y bloquea visualmente los niveles aún no desbloqueados. Al entrar, se
inicia en el nivel más difícil ya desbloqueado salvo que se indique otro.

## Panel de letra y kinestemas

En el trazado de una letra (no en números) se muestra un panel con:

- **Gesto**: texto en el idioma activo (`gesture_ca`/`gesture_es`) y mano
  izquierda; la letra **M** es la mano en la mejilla notando la vibración.
  Emoji de mano por letra (`HAND` en web / `handEmoji` en nativa).
- **Sonido** (`sound`), **ejemplo** con emoji (`example_*`, `emoji`).
- **Botón de altavoz** grande para la audiodescripción.
- **Trazos numerados** con color por dirección:
  `down` azul `#1565c0`, `right` verde `#2e9e4f`, `diagonal` morado `#8e44ad`,
  `curve` rojo `#d32f2f`, `detail` rosa `#f06292`.

Los círculos numerados de inicio de trazo se calculan con `badgePositions`
(radio 7, separación mínima 15 unidades, empujando inicios coincidentes y
manteniéndolos dentro del tablero) para que **nunca se solapen**.

> **Aviso LEK**: los gestos son una adaptación inspirada en los principios
> públicos del método LEK (*Lectura y escritura por kinestemas*), no los gestos
> oficiales exactos de su guía impresa. El proyecto no está afiliado al método
> LEK. El aviso se muestra en la pantalla «Acerca de» y en la leyenda del
> trazado.

## Dificultad y desbloqueo

| Nivel | Ayudas en pantalla |
|---|---|
| `easy` / Fácil | Círculos numerados + flechas de dirección |
| `medium` / Medio | Círculos numerados, sin flechas |
| `hard` / Difícil | Sin círculos numerados ni flechas |

- Las ayudas **solo enseñan el orden**; el trazado es libre (no hay raíles ni
  estrella guía mientras se dibuja).
- **Desbloqueo por reto, perfil e idioma**: `medium` se abre al obtener 3★ en
  `easy` del mismo `(lang, mission, item)`; `hard` al obtener 3★ en `medium`.
  `easy` siempre está abierto. El desbloqueo no se comparte entre idiomas,
  misiones, ítems ni perfiles.
- Cada nivel guarda su **mejor marca** (0–3); la marca guardada nunca baja
  (`recordStars` / `if (stars > prev) progress[key] = stars`).
- El selector de escudos muestra las estrellas de cada nivel y un candado en
  los bloqueados; al pulsar uno bloqueado, un aviso explica qué escudo anterior
  necesita 3★.

## Puntuación del trazado

Implementación gemela: `scoreGlyph` en `MainActivity.kt` y en `www/app.js`
(comprobada por `scripts/check.mjs`). Devuelve un score `0..1`.

1. **Muestreo por longitud de arco**: objetivo y trazos del usuario se
   remuestrean (espaciado ≈ 3 unidades sobre tablero 0..100); los puntos
   duplicados o la velocidad del dedo no alteran la nota.
2. **Cobertura y precisión**: `score = 0.62 * coverage + 0.38 * precision`, con
   tolerancias de 10 (objetivo cubierto) y 11 (tinta dentro del objetivo).
   Si hay muy pocos puntos/longitud (< 8) o no hay objetivo, score 0.
3. **Emparejamiento de trazos**: cada trazo del usuario se empareja como mucho
   con un trazo objetivo (calidad ≥ 0.30), ordenando por calidad.
4. **Penalizaciones**:
   - **Orden**: si los trazos emparejados están invertidos respecto al orden
     objetivo, `-0.22 - 0.04 * (inversiones / pares)`.
   - **Dirección**: un trazo recorrido al revés (desplazamiento del usuario
     hacia el extremo contrario) penaliza `-0.22 - 0.08 * (longitud invertida /
     longitud objetivo)`.
   - **Tinta sobrante**: trazos no emparejados `-0.18 * (longitud sobrante /
     longitud usuario)`.
   - **Recorrido extra**: si la longitud del usuario supera 1.35× la del
     objetivo, `-min(0.25, (ratio - 1.35) * 0.25)`.
5. Resultado acotado a `[0, 1]`.

Equivalencias a estrellas (`starsForScore`):

| Score | Estrellas |
|---|---|
| ≥ 0.80 | 3 ★ |
| ≥ 0.60 | 2 ★ |
| ≥ 0.40 | 1 ★ |
| < 0.40 | 0 ★ |

Consecuencias esperadas (fijadas en `check.mjs`): trazar la guía exacta da 3★;
empezar por el segundo trazo o invertir el primero baja a 2★ aunque la geometría
sea perfecta; un trazo tembloroso pero correcto sigue dando 3★; un garabato lejano
da ≤ 1★ o 0★.

### Palabras

En `WORDS` (y en cualquier ítem de varios caracteres) se recorre el texto
carácter a carácter con `glyphIndex`:

1. Por cada glifo se calcula `score` y `stars = starsForScore(score)`.
2. Si `stars == 0`, no se avanza: se muestra un ánimo («Gairebé!…») y el niño
   repite ese glifo.
3. Si `stars >= 1`, se guarda la puntuación del glifo y se pasa al siguiente; al
   terminar el último, se calculan las estrellas del reto:
   `overall = max(1, starsForScore(media de scores))`; si `overall == 3` pero
   algún glifo tuvo `score < 0.80`, baja a `2`.
4. El resultado se guarda para el reto completo (`item` = palabra) y el nivel
   activo, y se registra el intento con esas estrellas (`overall`).

## Celebración, estrellas e historial

- **Celebración**: muestra las estrellas del **último intento**; si la mejor
  marca guardada es mayor, aparece en pequeño como referencia. En `WORDS`
  continúa al siguiente glifo o muestra el resultado final con dragón.
- **Historial de intentos**: cada intento se registra con `stars` reales,
  `epochMs`, `lang`, `mission`, `item` y `difficulty`/`level`. Ambas versiones
  conservan los últimos 300 intentos por jugador y muestran los últimos 100 en
  la pantalla de historial.
- **Historial de pantalla**: totales por idioma, totales por nivel, progreso
  (`hechos/total` y estrellas) por misión y nivel, y lista de intentos.
- **Reinicio**: «Tornar a començar» pide confirmación y borra el progreso y los
  intentos del idioma activo solo para el jugador actual (mismo comportamiento
  en nativa y web).
- **Migración**: los datos anteriores a los niveles se conservan como `easy`
  (ver tabla de persistencia en [`arquitectura.md`](arquitectura.md)).

## Perfiles

- Nombre (recortado, máximo 24 caracteres) + avatar entre 23 personajes
  (`dragon-m/f`, `fox-m/f`, `owl`, `catbad-m`, `cat2-f`, `dog-m/f`, `eagle-m/f`,
  `rabbit-f`, `bear`, `penguin`, `unicorn`, `knight-m/f`, `wizard-m/f`,
  `elf-m/f`, `pirate-m/f`). La web acepta además los emojis antiguos
  (`🐉🦊🐱🦉🦄`) y los mapea a un avatar válido.
- El nombre se muestra escapado en HTML (`esc()` en web) y en texto en nativa.
- Se puede crear, editar, borrar y cambiar de perfil desde la recepción.

## Marca y presentación visual (resumen)

- Skin aprobada: gremio de aventureros diurno, anime limpio para niños,
  colores planos sin degradados, sombras planas, botones cuadrados tipo casilla
  RPG, madera miel, pergamino claro, verde hoja, azul cielo y ámbar.
- Nombre visible actual: **Lletres màgiques: L'aventura d'aprendre a escriure**
  (logo `logo-lletres-magiques`).
- Ilustraciones activas (47): escena/logo (`guild-hero`, `guild-reception-full`,
  `logo-lletres-magiques`), menú (`menu-bg`, `mission-board`, `mission-paper`),
  héroes de misión (`hero-knight/elf/owl/dragon`), texturas (`wood-board`,
  `quest-sheet`, `quest-sheet-wide`), 23 avatares, 8 botones ilustrados
  (`btn-grimori/goma/check/arrow-left/arrow-right/lock/repeat/next`) y 3
  escudos (`shield-easy/medium/hard`). Siempre que se menciona un nivel se usa
  su escudo.
- Lista completa y notas de arte retirado: [`shared/art/README.md`](../shared/art/README.md)
  y [`datos-y-assets.md`](datos-y-assets.md).
