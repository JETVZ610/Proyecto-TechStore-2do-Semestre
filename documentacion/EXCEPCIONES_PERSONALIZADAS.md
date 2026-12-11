# Excepciones personalizadas de Bit&Byte

## Integración

| Excepción personalizada | Clase padre | Dónde se lanza | Dónde se gestiona | Justificación |
|---|---|---|---|---|
| `ReglaNegocioException` | `IllegalStateException` | `VentaDAO`, `VentaLocalDAO`, `CompraDAO`, `SuministraDAO`, `PedidoDAO` y `EmpleadoDAO`. Cambios de precio, oferta, IVA, medio de pago, disponibilidad del proveedor, carrito vacío, comprador no registrado o protección del último administrador activo. | Los `SwingWorker` de ventas, compras, ofertas, pedidos y empleados leen la causa de `ExecutionException` y mantienen su manejo de `IllegalStateException`. | Identifica una operación incongruente con el estado de negocio actual. Conserva las rutas de recarga existentes cuando aplica. |
| `ProductoNoDisponibleException` | `ReglaNegocioException` | `VentaDAO.verificarDisponibilidad`, también llamado por `PedidoDAO`, y `CompraDAO.validarProductos`. | `DialogoVentaLocal`, `DialogoConfirmarPedido` y `DialogoCompra`, mediante el manejo de `IllegalStateException`. | Identifica un producto ausente o que dejó de cumplir las condiciones para venderse o abastecerse. |
| `StockInsuficienteException` | `ProductoNoDisponibleException` | `VentaDAO.verificarDisponibilidad`, durante la confirmación de ventas o la preparación y confirmación de pedidos. | `DialogoVentaLocal` y `DialogoConfirmarPedido`, mediante el manejo de `IllegalStateException`. | Distingue la falta de unidades en un producto apto para la venta y conserva el mismo aviso visible. |
| `EstadoPedidoInvalidoException` | `ReglaNegocioException` | `PedidoDAO.avanzarEstado` y `PedidoDAO.cancelar`, cuando la actualización condicionada queda sin una fila válida. | `PanelPedidos` recarga el listado y `PanelHistorialCliente` aplica su manejo de `IllegalStateException`. | Distingue el rechazo de una transición sobre un pedido que ya no cumple las condiciones verificadas. |
| `OperacionNoAutorizadaException` | `SecurityException` | `EmpleadoDAO` en los controles de permisos y de cuentas administrativas, `ClienteOnlineDAO` para cuentas online y `PedidoDAO` para el carrito de la cuenta. | Las capas que reconocían `SecurityException` mantienen el aviso o la desactivación de controles. Entre ellas están `PanelPerfilCliente`, `PanelEmpleados`, `PanelPedidos`, `PanelResumenEmpleado` y las vistas de compras y finanzas. | Identifica la denegación de acceso sin alterar la comprobación de permisos. |
| `RegistroDuplicadoException` | `IllegalArgumentException` | `EmpleadoDAO`, `ClienteOnlineDAO`, `ClienteDAO`, `PersonaDAO` y `ProveedorDAO`. | Los formularios de alta, perfil, empleados y proveedores mantienen los avisos de `IllegalArgumentException`. | Identifica identidades o registros repetidos. Al traducir una infracción de unicidad conocida se conserva la `SQLException` original como causa. |

## Decisiones y garantías

- Las seis excepciones son no comprobadas. Las especializaciones de negocio heredan de `IllegalStateException` y las ramas de autorización y duplicados conservan sus respectivas clases padre. Así, el mismo `catch` o `instanceof` sigue reconociendo las excepciones por polimorfismo.
- Los límites transaccionales siguen en los DAO. Los bloques existentes capturan `SQLException | RuntimeException`, ejecutan `rollback()` ante dichas excepciones y conservan como suprimido un fallo de rollback. Los cierres de recursos, la secuencia de escrituras y el `commit()` tras una operación exitosa se mantienen para los cambios de tipado. Los errores de JDBC no traducidos por una regla existente conservan `SQLException`.
- Se revisaron los contratos de los modelos, las validaciones de los DAO, `SeguridadContrasenas` y los manejadores Swing. La autenticación conserva `null` o `false` al rechazar las credenciales. Los predicados de stock, los rechazos de carrito y la validación estructural de campos conservan el contrato vigente. Argon2id sigue intacto.
- El alta de empleado usa `EMP` y el siguiente número de la serie existente, con un mínimo de tres dígitos. El número mostrado en el formulario es una vista previa. Al guardar se recalcula en la transacción con un bloqueo de tabla tomado antes de bloquear las filas de autorización, para serializar altas concurrentes. Los códigos históricos ajenos a esa serie quedan intactos. El código efectivo se muestra al completar el registro.

## Archivos y verificación

- Creados `ReglaNegocioException.java`, `ProductoNoDisponibleException.java`, `StockInsuficienteException.java`, `EstadoPedidoInvalidoException.java`, `OperacionNoAutorizadaException.java` y `RegistroDuplicadoException.java` dentro de `bitybyte.excepciones`, además de este informe.
- Modificados para las excepciones `ClienteDAO.java`, `ClienteOnlineDAO.java`, `CompraDAO.java`, `EmpleadoDAO.java`, `PedidoDAO.java`, `PersonaDAO.java`, `ProveedorDAO.java`, `SuministraDAO.java`, `VentaDAO.java` y `VentaLocalDAO.java`.
- Modificados para la interfaz `PanelClientes.java`, `PanelEmpleados.java` y `EstiloGestionEmpleado.java`. `EmpleadoDAO.java` también participa en el cálculo del código. Se actualizaron `PROGRESO_FASE4.md` y `PROGRESO_FRONTEND.md`.
- Maven compiló la etapa de interfaz y la de excepciones por separado. `mvn -o -B -ntp verify` compiló 110 archivos Java con JDK 17 y generó el JAR. Surefire completó su fase con `src/test/java` vacío. Se contrastaron los lugares de lanzamiento con los manejadores Swing y con los bloques de transacción, y pasó `git diff --check`.
- La verificación del rollback y del alta simultánea fue estática. Quedan pendientes la comprobación con SQL Server y la revisión visual y funcional desde `Main`.

## Comprobaciones desde Main

1. Abrir «Nueva Venta» desde el menú. Escribir o pegar letras y más de diez dígitos, y comprobar que el campo solo acepte hasta diez dígitos. Crear un empleado de prueba y verificar que el código sea de solo lectura, que ambos ojos oculten y revelen sus campos y que el código confirmado siga la serie.
2. Con dos sesiones, dejar abierta una venta presencial o un pedido y reducir el stock disponible desde la otra sesión. Confirmar que se conserve el aviso previsto y que el intento rechazado no genere venta, pago ni factura. Revisar también una compra cuando cambie su oferta antes de confirmar.
3. Intentar avanzar o cancelar un pedido cuyo estado ya cambió en otra sesión. Comprobar que se rechace y que no se duplique el reembolso ni la restitución del stock. Revisar las operaciones de gestión con un rol limitado.
4. Probar una cuenta online ya registrada, un correo duplicado y un inicio de sesión con clave incorrecta. Comprobar que se mantengan los avisos y las reglas de acceso.

## UML y defensa académica

En el diagrama de clases, agregar el paquete `bitybyte.excepciones`, las generalizaciones de la tabla y las dependencias desde los DAO que las lanzan. Actualizar la firma de `EmpleadoDAO.insertar` y documentar el punto de asignación del código en la secuencia del alta. Para la defensa, se puede seguir el caso de stock insuficiente desde `Producto.puedeVenderse` hasta `VentaDAO`, el rollback del DAO y el aviso que muestra Swing. Eso muestra especialización, herencia, propagación y recuperación en una operación real.
