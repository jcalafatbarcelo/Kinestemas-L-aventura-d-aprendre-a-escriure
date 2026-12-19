---
name: security-audit
description: Revisar defensivamente la seguridad y privacidad de cambios o componentes de Lletres màgiques cuando se solicite una auditoría o revisión de seguridad. Analiza las fronteras relevantes de Android, web, datos locales, servidor de desarrollo y CI; no certifica seguridad ni sustituye pruebas funcionales.
---

# Auditoría defensiva de seguridad

## Alcance

Delimitar con el usuario o el contexto qué revisión se solicita: diff de una
rama o PR, cambios locales, componente o aplicación completa. Identificar
base y revisión cuando corresponda; declarar exclusiones y cambios locales.
Una revisión es de solo lectura por defecto: no corregir código, crear informes
en el repositorio ni realizar acciones externas sin autorización.

Leer `AGENTS.md`, la documentación pertinente y el código y pruebas afectados.
La intención offline y los requisitos de privacidad son controles previstos,
no pruebas de que una versión compilada cumpla todos ellos.

## Superficies aplicables

Revisar solo las que afecten al alcance, incluyendo:

- Android: manifest final y componentes exportados, permisos, backup,
  almacenamiento de perfiles infantiles, intents, logs y dependencias.
- Web/Capacitor: entradas y renderizado DOM, escape contextual, recursos
  cargados, almacenamiento local, navegación y configuración del contenedor.
- Servidor de desarrollo: interfaz de escucha, resolución de rutas, límites de
  exposición y cabeceras; no tratarlo como servidor de producción.
- Datos y recursos: procedencia, integridad, generación y empaquetado de JSON,
  audios e imágenes; uso de datos personales en pruebas o capturas.
- CI y cadena de suministro: permisos, acciones y dependencias, eventos,
  secretos, artefactos y efectos de los scripts de compilación.

Para cada frontera, identificar actor, entrada controlable, recurso protegido,
control esperado y resultado observable. Seguir el flujo desde la entrada hasta
el uso de los datos; comprobar controles y rutas alternativas.

## Evidencia y validación

- Clasificar cada candidato como **confirmado**, **pendiente de validación** o
  **descartado**, explicando el motivo. Una ausencia de defensa adicional no
  demuestra por sí sola una vulnerabilidad.
- Para hallazgos confirmados, aportar ruta y línea, condiciones, impacto
  sustentado, corrección propuesta y prueba de regresión proporcional. Asignar
  severidad solo según la evidencia; no extrapolar desde un entorno local.
- Revisar de nuevo los candidatos y contrastar versiones y configuración
  efectivas. Si faltan APK, dispositivo, configuración o evidencia externa,
  indicarlo y dejar el candidato pendiente; no presumir controles.
- Las comprobaciones dinámicas requieren autorización y un entorno de prueba
  aislado y controlado. No usar datos de menores, secretos, cuentas reales ni
  servicios compartidos; no ejecutar código de origen no confiable sin
  aislamiento adecuado. Nunca probar despliegues reales sin permiso explícito.
- No confundir codificación base64, presencia de cabeceras o CI verde con
  verificación completa de seguridad o inocuidad de un recurso.

## Entrega

Presentar primero los hallazgos confirmados por importancia, con evidencia;
después los pendientes, alcance revisado, pruebas ejecutadas y límites. Si no
hay hallazgos confirmados, indicarlo sin asegurar que la aplicación sea segura.
La corrección y cualquier cambio funcional requieren una petición autorizada
separada o incluida expresamente en el alcance.
