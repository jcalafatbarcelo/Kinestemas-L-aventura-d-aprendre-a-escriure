---
name: adr-generator
description: Proponer, redactar, revisar o actualizar registros de decisiones arquitectónicas de Lletres màgiques cuando se solicite un ADR y la decisión sea duradera, transversal y tenga alternativas significativas. No usar para correcciones rutinarias ni refactors locales.
---

# Decisiones arquitectónicas (ADR)

Un ADR conserva el contexto, las alternativas y las consecuencias de una
decisión; no sustituye la aprobación del usuario ni implementa el cambio.

## Cuándo utilizarlo

Aplicar esta skill cuando se solicite un ADR sobre una decisión duradera que
afecte a varios componentes o imponga una restricción transversal, con
alternativas razonables y consecuencias que merezca conservar. Para cambios
locales o reversibles, preferir una explicación breve en el PR o la
documentación existente.

## Procedimiento

1. Leer `AGENTS.md`, `docs/arquitectura.md`, `docs/roadmap-arquitectura.md`,
   `docs/decisiones-tecnicas.md` y los ADR relacionados que existan. Contrastar
   con el código y las pruebas pertinentes; distinguir estado actual y objetivo.
2. Detectar decisiones previas o requisitos que entren en conflicto. Si no se
   puede resolver con la evidencia disponible, explicar alternativas y pedir
   una decisión; no atribuir aceptación por inferencia.
3. Al crear un ADR autorizado, utilizar `docs/adr/ADR-NNNN-titulo.md`, con el
   siguiente número libre posterior al mayor existente; no sobrescribir ni
   renumerar. Si hay identificadores duplicados o ambiguos, detenerse y
   comunicarlo. Crear la carpeta solo cuando se necesite el primer ADR.
4. Incluir título, fecha, estado, contexto y problema, alternativas con ventajas
   y costes, decisión propuesta o aceptada, consecuencias y enlaces relevantes.
   Documentar impacto en Android, web, datos existentes, privacidad, pruebas y
   migración cuando corresponda. Omitir lo que no aplique sin inventar hechos.
5. Usar inicialmente **Propuesto**, salvo aceptación explícita ya acreditada.
   Solo marcar **Aceptado**, **Rechazado**, **Obsoleto** o **Reemplazado**
   conforme a una decisión autorizada. En reemplazos, enlazar ambos registros.
6. Revisar coherencia, enlaces y diff con las herramientas disponibles; informar
   los límites de validación. Al añadir un ADR, actualizar cualquier índice de
   ADR mantenido manualmente para incluirlo. Si se crea la primera carpeta o un
   índice de ADR, actualizar también el índice documental correspondiente.

La skill no autoriza cambios funcionales, commits, publicación ni ampliación
del alcance. Una comprobación estructural no demuestra que la decisión sea
correcta o viable.
