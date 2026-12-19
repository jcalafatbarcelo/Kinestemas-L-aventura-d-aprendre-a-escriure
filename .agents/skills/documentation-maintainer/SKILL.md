---
name: documentation-maintainer
description: Crear, actualizar, reorganizar o validar documentación ordinaria de Lletres màgiques en docs/ y sus índices, contrastándola con el código y las pruebas. Usar para guías, desarrollo, arquitectura y procedimientos; no sustituye flujos específicos de decisiones arquitectónicas, cambios de aplicación ni publicación externa.
---

# Mantener la documentación de Lletres màgiques

## Alcance

Mantener documentación en español, útil para su audiencia y coherente con la
versión real de las aplicaciones Android y web. Respetar `AGENTS.md` y
`docs/README.md`. Este flujo no autoriza ampliar el alcance de la petición.

## Procedimiento

1. Identificar audiencia, objetivo, plataformas afectadas y estado:
   implementado, previsto o pendiente de verificación. Consultar el índice
   documental y conservar la ubicación existente más específica.
2. Leer el código, pruebas y documentación relacionados. Contrastar las
   afirmaciones con sus fuentes; distinguir Android nativo de web/Capacitor y
   no presentar el roadmap como una funcionalidad existente. Si hay discrepancias
   que no se pueden resolver, comunicarlas y solicitar una decisión cuando sea
   necesaria.
3. Redactar el cambio mínimo completo: requisitos, pasos, resultados y errores
   frecuentes cuando proceda. Usar rutas, comandos y ejemplos verificables;
   enlazar las fuentes en lugar de duplicarlas. No inventar funciones, licencias,
   garantías de privacidad ni resultados de pruebas.
4. Utilizar Markdown legible, un título principal, encabezados descriptivos y
   enlaces relativos. Actualizar `docs/README.md` si se añade o mueve una
   página. No crear directorios vacíos ni reorganizar por anticipación.
5. Añadir diagramas o capturas solo cuando ayuden; usar datos ficticios,
   proteger información sensible y acompañar imágenes con texto alternativo.
6. Ejecutar validaciones proporcionales disponibles, como enlaces y formato,
   sin instalar herramientas por defecto. Revisar el diff, cambios ajenos y
   secretos. Informar resultados y limitaciones, sin declarar pruebas omitidas
   como superadas.

## Límites

- No modificar código o configuración ejecutable solo para que coincidan con
  un documento. Comunicar cualquier necesidad descubierta.
- No sustituir la revisión humana ni publicar en plataformas externas sin
  autorización. No incluir credenciales, datos reales de menores o información
  sensible.
- Para decisiones arquitectónicas, especificaciones o changelog, seguir los
  procedimientos aplicables acordados; esta skill no crea requisitos adicionales
  ni obliga a introducir esos artefactos.
