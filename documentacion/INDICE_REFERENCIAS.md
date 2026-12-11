# Fuentes y cómo consultarlas

## Prioridad
1. Últimas instrucciones expresas del usuario y `AGENTS.md` para forma de trabajo, `PROGRESO_FASE4.md` para estado, `PLAN_FASE4.md` para orden.
2. Reglas oficiales del negocio (`referencias/Reglas_del_Programa.pdf` o su extracción `.txt`) y documento marco (`referencias/Proyecto_Integrador_Instrucciones.pdf` o `.txt`) para comportamiento/requisitos académicos. La extracción es una ayuda de lectura, el PDF manda ante diferencias.
3. Código real de `src/main/java`, `pom.xml`, `base_datos` e `INSTRUCCIONES.md` de la carpeta actual para estado implementado y nombres exactos. No tomar una descripción histórica como prueba de funcionamiento.
4. `CONTEXTO_PROYECTO.md` (texto completo original, 22 apartados), `RETROALIMENTACIONES.md` y documentos históricos para decisiones, alcance y trazabilidad. No leas todos los informes cada turno; consulta según módulo.

## Archivos de referencia incluidos
| Archivo en referencias/ | Uso |
|---|---|
| Reglas_del_Programa.pdf / .txt | Reglas numeradas, estados, roles, operaciones y restricciones. Leer secciones pertinentes antes de implementar. |
| Proyecto_Integrador_Instrucciones.pdf / .txt | Documento marco oficial de 23 páginas, rúbricas, fases, requisitos y entregables. |
| UML_Fase3.svg | Modelo de clases histórico; contrastar con código real y actualizar al final. |
| Diccionario_de_Datos_Fase3.pdf | Columnas, tipos, restricciones y relaciones históricas. |
| Fase3_BD_Grupo5.drawio | Modelos conceptual/lógico, versión entregada. |
| Fase3_BD_Grupo5.pdf | Informe de BDD y consultas/pruebas; Consulta 3 en p. 23. |
| Fase3_BD_Grupo5_Consultas_REFERENCIA.sql | Consultas/pruebas históricas; no ejecutar automáticamente. |
| Fase3_Programacion_Grupo5.pdf | Funciones e implementación reportadas, capturas y limitaciones. |
| Fase2_Programacion_Grupo5.pdf | Wireframes, alcance, roles y modelo inicial. |
| Fase2_BD_Grupo5.pdf | Normalización y decisiones de modelo. |
| Fase1_BD_Grupo10.pdf | Necesidades de información originales (nombre de grupo de la entrega inicial). |

No se incluye el ZIP de código Fase 3, DDL histórico separado, DML en claro ni scripts de migración: la carpeta local ya debe contener las versiones operativas actuales. No se incluye el DML hash como reemplazo porque el usuario ya lo incorporó o debe comprobar su versión local. Los PDFs y modelos se copian sin modificar, como documentación histórica, y podrían contener nombres del grupo o credenciales ficticias de ejemplo; mantenerlos locales y no publicarlos innecesariamente. No extraer ni almacenar credenciales reales. No hacer cambios en referencias salvo solicitud para la documentación definitiva.
