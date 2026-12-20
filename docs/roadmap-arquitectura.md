# Roadmap de organización y arquitectura

**Estado: propuesto, pendiente de ejecutar en ramas posteriores.** Este documento
recoge la dirección acordada; no describe una refactorización ya realizada ni
autoriza cambios de arquitectura en la rama actual.

## Punto de partida y objetivo

La app Android es un monolito con separación parcial: `MainActivity.kt` reúne
navegación, pantallas y parte de la puntuación; `Model.kt` mezcla modelos y
persistencia; `Glyphs.kt` define trazos. La web es otra implementación
independiente en el mismo repositorio. La situación actual se describe en
[arquitectura.md](arquitectura.md).

**Prioridad de producto:** Android nativa es la versión principal y se valida
manualmente en dispositivo o emulador. La web/Capacitor se intenta mantener al
día y se valida con las comprobaciones automáticas disponibles cuando proceda,
sin exigir pruebas manuales web rutinarias ni afirmar paridad no verificada.
Las divergencias y comprobaciones omitidas deben comunicarse.

El objetivo es **un monolito organizado por funcionalidades y capas ligeras**:
una sola aplicación Android, con límites claros entre interfaz, reglas y datos.
Se toman ideas hexagonales cuando ayuden a mantener el dominio independiente
de Android, sin imponer hexagonal estricta ni crear interfaces innecesarias.
No se proponen microservicios ni varios módulos Gradle por ahora; se reevaluarán
solo si el tamaño o el equipo justifican su coste.

## Forma orientativa

La organización final se ajustará a lo que se descubra durante el trabajo:

```text
app/src/main/java/com/kitsuneproject/lletresmagiques/
  MainActivity.kt          # arranque
  navigation/              # estado y coordinación de navegación
  ui/
    profiles/ home/ missions/ tracing/ history/ about/
    components/ theme/     # piezas visuales compartidas
  domain/                  # reglas y modelos independientes de Android
  data/                    # persistencia y acceso a recursos
```

`src/main/java/` es una ruta convencional Android y contiene Kotlin (`.kt`);
no implica que la app esté escrita en Java. Moverla a `src/main/kotlin/` es
opcional y no constituye una meta ni un requisito del roadmap.

Dependencias deseadas: la UI presenta estado y comunica eventos; el dominio
concentra reglas puras; datos implementa almacenamiento y lectura de recursos.
Introducir un contrato entre dominio y datos cuando realmente facilite las
pruebas o desacople una dependencia, no por obligación. Valorar ViewModels y
estado unidireccional por pantalla cuando simplifiquen su gestión; evitar
inyección de dependencias y librerías nuevas sin una necesidad demostrada.

## Fases propuestas

Cada fase debe poder dividirse en cambios pequeños y PR revisables. No mezclar
refactorización estructural con rediseños o cambios de reglas sin acordarlo.

**Incidencia funcional pendiente, fuera de la refactorización:** según la
observación del usuario, el punto 1 de la **m minúscula** inicia el trazado
desde abajo y debería empezar desde arriba. Revisar y reproducir más adelante,
comprobar Android y web y sus definiciones de glifos, y añadir pruebas de
regresión antes de corregir. Plataformas afectadas aún por confirmar; no se ha
modificado el trazado en este paso.

1. **Cerrar y estabilizar la base actual.** Revisar el PR existente, los cambios
   de documentación y los resultados de CI. Antes de iniciar la refactorización,
   partir de la versión integrada y registrar una línea base de compilación y
   pruebas manuales en dispositivo. No presumir que CI o el APK han pasado sin
   comprobarlos.
2. **Añadir red de seguridad.** Incorporar pruebas unitarias Kotlin para
   desbloqueo, migración, mejores marcas, scoring y casos límite; registrar
   ejemplos equivalentes en web cuando corresponda. Añadir comprobaciones de
   paridad para trazos o puntuación cuando sean factibles. Mantener el check web.
3. **Extraer componentes visuales.** Separar tema y componentes compartidos
   como escudos o avatares, con previews de Compose cuando sea práctico y usando
   datos de ejemplo. Validar que el aspecto y la accesibilidad no cambian.
4. **Separar pantallas y navegación.** Mover una pantalla o grupo coherente por
   PR; mantener contratos, textos, comportamiento y estado. Dejar `MainActivity`
   centrada en el arranque. Introducir ViewModels solo donde tengan utilidad.
5. **Aislar reglas y datos.** Extraer progresivamente puntuación, desbloqueo y
   modelos del dominio; encapsular persistencia y lectura de recursos. Conservar
   claves existentes y migraciones; no borrar ni reiniciar progreso de usuarios.
6. **Evaluar duplicaciones y siguientes pasos.** Revisar fuentes duplicadas de
   glifos, letras y arte entre Android y web; proponer una fuente única o
   verificaciones automáticas antes de modificar el pipeline. Decidir más tarde
   si se justifican módulos Gradle independientes.

## Criterios de aceptación por cambio

- La app conserva diseño validado, idiomas, audio, funcionamiento offline,
  privacidad, licencias y comportamiento de juego salvo decisión explícita.
- Los perfiles y progreso existentes siguen siendo legibles; probar migraciones,
  mejor marca, historial y desbloqueos por perfil, idioma, reto y nivel.
- Compilar Android y ejecutar las pruebas Kotlin disponibles; ejecutar
  `npm run check` cuando afecte a web, datos o reglas compartidas. Documentar
  qué no se pudo ejecutar y por qué.
- Revisar el impacto en la web cuando cambien reglas o datos, procurar mantenerla
  al día y ejecutar las comprobaciones automáticas aplicables; los tests web no
  demuestran por sí solos que Kotlin funcione igual.
- Validar manualmente Android en móvil o emulador: navegación, trazado, audio y
  persistencia; revisar vistas en distintos tamaños y accesibilidad. No se exige
  validación manual rutinaria de la web; declarar esa limitación.
- Mantener PR pequeños, con revisión humana y evidencia de pruebas. Actualizar
  la documentación para distinguir lo implementado de lo pendiente.
