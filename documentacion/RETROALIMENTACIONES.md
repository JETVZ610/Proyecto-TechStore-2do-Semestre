# Retroalimentaciones docentes — Bit&Byte

## Bases de Datos Fase 3 (transcripción íntegra del usuario)
> Las 25 tablas y 101 columnas del script coinciden con la página Lógico, crearon CIUDAD para corregir lo observado en PERSONA, los pagos cuadran con el IVA y cada consulta y cada prueba tiene su captura. La nota no baja. Les sugiero tres mejoras para la Fase 4. En el archivo DML, la compra 4 (línea 291) registra 10 unidades de Kingston Fury, pero ese producto (línea 130) tiene stock 0 y ninguna venta: ¿dónde quedaron esas unidades? En la tabla CLIENTE_ONLINE (línea 66 en adelante) las contraseñas se leen a simple vista; conviene guardarlas cifradas. Y en la Consulta 3 (p. 23 del PDF), ¿no ayudaría más filtrar solo los pedidos que aún no se entregan?

Acciones: contraseñas protegidas con hashing Argon2id (también EMPLEADO), implementadas según conversación; verificar rutas cuando se usen. Revisar stock Kingston Fury con inventario/compras; corregir DML y verificar movimientos. Consulta 3 se corrige al finalizar BDD, salvo uso anterior; interpretar estados conforme reglas y no presentar cancelados como pendientes. No confundir sugerencia con pérdida de nota.

## Programación Fase 2 (contexto original §20)
Calificación 4,00/4,00. Reconocimiento del alcance, wireframes, clases, encapsulamiento, herencia, interfaces y correcciones previas. Observó cómo accedería el cliente online a escritorio desde fuera de la tienda y que UML en PDF era pequeño (SVG permitió revisarlo). Se aclaró en Fase 3: prueba de concepto local, misma app Swing, sesiones diferenciadas, pagos simulados, sin web/móvil, ni conexiones remotas. Mantener ese alcance; evidencias/modelos legibles al final.

## Bases de Datos Fases 1–2 y otras observaciones
Consultar informes previos adjuntos para correcciones trazables. CIUDAD incorporada para normalización de PERSONA. No inventar calificaciones ni retroalimentaciones de Programación Fase 3 que no fueron proporcionadas. Incorporar nuevas observaciones cuando el usuario las comparta.
