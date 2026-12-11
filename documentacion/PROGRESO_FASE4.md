# Progreso Fase 4 — Bit&Byte

Fecha de transferencia: 1 de diciembre de 2026 (Quito). Fuente: conversación del usuario, contexto original y entregables de Fase 3. Este archivo prevalece sobre descripciones antiguas de estado en CONTEXTO_PROYECTO.md. Actualízalo al final de cada implementación y al recibir validación del usuario.

## Punto de partida real
- La carpeta del usuario en IntelliJ incluye modificaciones posteriores al ZIP de Fase 3. No la sobrescribas. La copia local es fuente de verdad de lo implementado. No se adjunta un ZIP de código antiguo al paquete.
- Revisión preliminar suficiente para empezar; el usuario no quiere dedicar más tiempo a auditoría general. La Fase 3 reporta 60 Java, 12 DAO, 3 ventanas, 6 paneles y 25 tablas. La docente reportó 101 columnas; en el chat se mencionó un conteo preliminar de 102 sin reconciliar. No bloquear desarrollo por ese número; verificar con DDL/modelo al consolidar BDD o si es relevante a una implementación.
- Autenticación por correo y Argon2id: implementada manualmente en esta conversación. El usuario confirmó que el programa funcionó desde Main. No hay evidencia individual de todas las rutas ni del resultado de cada caso de prueba; verificar las rutas de registro/cambio/recuperación cuando se conecten a interfaces reales. No repetir una auditoría o pruebas artificiales.
- SLF4J mostró advertencia de ausencia de proveedor y uso de NOP logger. No fue error bloqueante; se decidió no agregar dependencia de logging solo por eso.
- Estado Git, archivos locales finales, base actual y ejecución de migración: deben comprobarse en la máquina del usuario, no presumirse. No se ha autorizado a Codex a hacer commits.

## Autenticación: cambios indicados en la conversación
- `pom.xml`: dependencia `com.password4j:password4j:1.8.4` agregada y Maven recargado, confirmado por usuario.
- Nueva `bitybyte.utilidades.SeguridadContrasenas`: Argon2id, memoria 19456 KiB, 2 iteraciones, paralelismo 1, salida 32 bytes, salt aleatorio de 16 bytes; métodos `generarHash` y `verificar`. Verificar implementación local si se necesita reutilizar.
- `ClienteOnline.java` y `Empleado.java`: validar credenciales mediante hash y cuenta activa; cambio de contraseña genera hash. Conservación de `Autenticable`.
- `ClienteOnlineDAO.java` y `EmpleadoDAO.java`: búsqueda mediante `PersonaDAO.buscarPorCorreo`, autenticación por correo, hashing en inserción/cambio/recuperación. Mantener cédula para identificación/registro. No duplicar cuentas de PERSONA.
- `VentanaLogin.java`: campo correo, validación de formato y llamadas de autenticación en SwingWorker.
- Se entregaron un script de migración de las 10 credenciales ficticias originales y un DML con hashes. Se indicó ejecutar solo la migración sobre la base ya existente, sustituir el DML dentro de `base_datos` conservando nombre, y no volver a ejecutar carga completa. El programa funciona según el usuario; verificar los archivos locales antes de dar por confirmado el estado exacto de la migración. No incluir el script de migración temporal en el proyecto ni reejecutarlo automáticamente. `INSTRUCCIONES.md` debía actualizar acceso de prueba a correo. Los datos ficticios de acceso se consultan ahí; no pedir secretos reales.
- No se han probado individualmente todas las rutas de registro, recuperación, cambio, cuenta inactiva ni contraseña incorrecta. Validarlas cuando exista la funcionalidad desde Main; no crear clases de prueba.

## Estado de módulos
| Orden operativo | Módulo | Estado |
|---|---|---|
| 0 | Revisión preliminar | Suficiente; revisar puntualmente al desarrollar |
| 1 | Autenticación y seguridad | Implementada; programa funcional reportado |
| 2 | Roles, permisos y navegación | Primera unidad validada por el usuario desde Main. |
| 3 | Inventario, categorías y marcas | F4-003 a F4-005 y F4-008 validadas por el usuario. |
| 4 | Proveedores y suministros | F4-006 y F4-007 validadas por el usuario. |
| 5 | Compras de abastecimiento | F4-009 validada por el usuario. |
| 6 | Clientes, empleados y cuentas | F4-010 a F4-014 validadas por el usuario. |
| 7 | Ventas presenciales | F4-015 validada por el usuario. |
| 8 | Cliente online y pedidos | F4-016 a F4-021 validadas por el usuario. |
| 9 | Finanzas, pagos e IVA | F4-022 a F4-024 validadas por el usuario. |
| 10 | Facturas PDF | F4-025 validada por el usuario desde Main. |
| 11 | Validación integral | Cerrada el 4 de diciembre de 2026 según la comprobación manual del usuario. |
| 12 | Perfeccionamiento gráfico | Inicio de sesión en claro y oscuro implementado y compilado. Pendiente de aprobación del usuario desde Main. |
| 13 | BDD definitiva | Pendiente; cambios estructurales indispensables se hacen desde el inicio |
| 14 | Informes, ZIP, defensa | Pendiente |

## Retroalimentaciones
Ver `RETROALIMENTACIONES.md`. Seguridad atendida. El DML de prueba incorpora la corrección de Kingston Fury en F4-003. La base ya instalada se verificará por separado al validar movimientos de abastecimiento. Consulta 3 se corrige junto a consultas finales, salvo que sea usada antes por el programa.

## Registro de cambios (ampliar, sin borrar entradas)
| ID | Cambio | Archivos / impacto | Evidencia / estado |
|---|---|---|---|
| F4-001 | Autenticación por correo, contraseñas Argon2id | pom.xml, SeguridadContrasenas, ClienteOnline, Empleado, ClienteOnlineDAO, EmpleadoDAO, VentanaLogin, DML, INSTRUCCIONES.md (según instrucciones dadas) | Usuario indica que programa funcionó. Revisar local solo lo necesario. |
| F4-002 | Acceso de empleados y navegación por permisos | VentanaLogin, VentanaEmpleado, tres paneles de inventario y dos DAO. Detalle abajo. | Compilado y validado por el usuario desde Main. |
| F4-003 | Edición y descontinuación desde la ficha de inventario | PanelInventario, DialogoEdicionProducto, ProductoDAO y DML de prueba | Compilado y validado por el usuario. |
| F4-004 | Gestión de categorías | VentanaEmpleado, PanelCategorias y CategoriaDAO | Compilado y validado por el usuario. |
| F4-005 | Gestión de marcas y reutilización de la vista de categorías | VentanaEmpleado, PanelClasificaciones, MarcaDAO, CategoriaDAO y EmpleadoDAO | Compilado y validado por el usuario. |
| F4-006 | Gestión de proveedores y teléfonos de contacto | VentanaEmpleado, PanelProveedores y ProveedorDAO | Compilado y validado por el usuario. |
| F4-007 | Gestión de ofertas y traslado del registro de productos | SuministraDAO, ProductoDAO, DialogoOfertas, PanelProveedores, PanelInventario, PanelRegistroProducto y VentanaEmpleado | Compilado y validado por el usuario. |
| F4-008 | Selección y gestión de imágenes de producto | SelectorImagenProducto, CargadorImagenes, PanelRegistroProducto, DialogoEdicionProducto y ProductoDAO | Compilado y validado por el usuario. |
| F4-009 | Compras de abastecimiento e historial por proveedor | CompraDAO, SuministraDAO, ProductoDAO, Compra, PanelProveedores y diálogos de compra e historial | Compilado y validado por el usuario. |
| F4-010 | Consulta y alta de clientes presenciales | PanelClientes, VentanaEmpleado, ClienteDAO, PersonaDAO y ClienteOnlineDAO | Compilado y validado por el usuario. |
| F4-011 | Alta de cliente online y carrito persistente | VentanaLogin, DialogoRegistroClienteOnline, FormularioPersona, PanelClientes y ClienteOnlineDAO | Compilado y validado por el usuario. |
| F4-012 | Gestión de empleados y asignación de roles | PanelEmpleados, FormularioPersona, VentanaEmpleado, EmpleadoDAO y PersonaDAO | Compilado y validado por el usuario. |
| F4-013 | Cambio y recuperación simulada de contraseñas | DialogoContrasena, MenuLateral, VentanaLogin, VentanaClienteOnline y VentanaEmpleado | Compilado y validado por el usuario. |
| F4-014 | Perfil del cliente online y dirección principal | PanelPerfilCliente, VentanaClienteOnline, BarraSuperior, ClienteOnlineDAO, PersonaDAO y EmpleadoDAO | Compilado y validado por el usuario. |
| F4-015 | Venta presencial, pago simulado, factura e historial | PanelClientes, DialogoVentaLocal, VentaLocalDAO y componentes de IVA compartidos con compras | Compilado y validado por el usuario. |
| F4-016 | Confirmación del pedido desde el carrito | PedidoDAO, VentaDAO, DialogoConfirmarPedido y componentes de carrito y venta | Compilado y validado por el usuario. |
| F4-017 | Historial de pedidos, compras presenciales y facturas | PanelHistorialCliente, VentanaClienteOnline, ClienteOnlineDAO, VentaDAO y VentaLocalDAO | Compilado y validado por el usuario. |
| F4-018 | Gestión interna y avance de los estados de entrega | PanelPedidos, VentanaEmpleado, PedidoDAO, VentaDAO, EstadoPedido, Pedido, DetalleComprobante y PanelHistorialCliente | Compilado y validado por el usuario. |
| F4-019 | Cancelación, restitución de stock y reembolso simulado | PedidoDAO, ClienteOnlineDAO, PanelHistorialCliente y VentanaClienteOnline | Compilado y validado por el usuario. |
| F4-020 | Repetición de pedidos desde Mis compras | PedidoDAO, CarritoDAO, PanelHistorialCliente y VentanaClienteOnline | Compilado y validado por el usuario. |
| F4-021 | Descripción técnica del catálogo y mensajes del carrito | PanelDetalleProducto, PanelCarrito y VentanaClienteOnline | Compilado y validado por el usuario. |
| F4-022 | Consulta de movimientos financieros por período | FinanzasDAO, PanelFinanzas y VentanaEmpleado | Compilado y validado por el usuario. |
| F4-023 | Estadísticas comerciales y financieras | EstadisticasDAO, FinanzasDAO, PanelEstadisticas y VentanaEmpleado | Compilado y validado por el usuario. |
| F4-024 | Registro e historial de vigencias de IVA | TasaIVADAO, PanelTasasIVA y VentanaEmpleado | Compilado y validado por el usuario. |
| F4-025 | Exportación de facturas PDF de ventas presenciales y pedidos | pom.xml, VentaDAO, FacturaPDF, ExportarFactura, PanelHistorialCliente, PanelClientes y PanelPedidos | Compilado. Generación y revisión visual con datos ficticios. Validado por el usuario desde Main. |

### F4-002 · 1 de diciembre de 2026 · Acceso y navegación por rol

- Implementación con Codex conforme a las reglas 11 y 126–132. Los cinco roles entran por la misma ventana de empleados. Inventario y Compras y Empleado Admin abren en Resumen y pueden consultar Inventario, ver el detalle y registrar productos ofrecidos. Ventas y Pedidos, Personal y Finanzas abren en Inicio con su nombre, rol y cierre de sesión. Solo se crean los paneles correspondientes al permiso de la sesión.
- Archivos Java modificados en `bitybyte`: `vista/VentanaLogin.java`, `vista/VentanaEmpleado.java`, `vista/paneles/PanelResumenInventario.java`, `vista/paneles/PanelInventario.java`, `vista/paneles/PanelRegistroProducto.java`, `DAO/EmpleadoDAO.java` y `DAO/ProductoDAO.java`. Registro actualizado en `documentacion/PROGRESO_FASE4.md`.
- Se reutilizaron `Sesion.puedeRealizar` y `GESTIONAR_PRODUCTOS`. El listado interno, la carga de opciones del formulario y el registro verifican el permiso vigente. El registro comprueba al empleado dentro de la transacción que guarda producto y suministros. Para el UML final, reflejar la sesión en el constructor de PanelResumenInventario, las firmas de los DAO y la dependencia de ProductoDAO hacia EmpleadoDAO. No se requiere SQL ni actualización del diccionario.
- Compilación con Java 17 y el Maven de IntelliJ: `mvn -o -DskipTests compile`, 61 archivos fuente, `BUILD SUCCESS`.

**Comprobación desde `bitybyte.Main` en IntelliJ**

1. Seleccionar Empleado e ingresar con el correo y la contraseña de la cuenta de Inventario y Compras (EMP002 en el DML local). Debe abrir Resumen. En Inventario, actualizar, seleccionar un producto y abrir Ver detalle.
2. Volver al listado, abrir + Nuevo producto y comprobar que se cargan las opciones. Cancelar el formulario y cerrar sesión. Debe volver al login. Con Empleado Admin (EMP005), verificar el mismo acceso.
3. Entrar sucesivamente con Ventas y Pedidos (EMP001), Personal (EMP003) y Finanzas (EMP004). Cada cuenta debe ver Inicio con su nombre y rol, sin vistas ni cifras de inventario. Cerrar sesión debe devolver al login en los tres casos.
4. El usuario confirmó que la implementación funciona correctamente desde Main. La confirmación corresponde a la unidad en conjunto. No se adjuntaron capturas.

El usuario autorizó continuar con productos del módulo 3 tras validar F4-002.

### F4-003 · 1 de diciembre de 2026 · Edición de productos en inventario

- Desde la ficha, Inventario y Compras y Empleado Admin pueden editar nombre, descripción técnica, referencia de imagen, categoría y marca. Se conservan las asociaciones actuales aunque estén inactivas. Para cambiar de categoría o marca se exige una activa. En productos activos también se editan precio de venta y stock mínimo. El stock actual es de consulta en todos los estados. La descontinuación requiere confirmación y conserva el producto y sus relaciones.
- Implementación con Codex basada en las reglas 78–91, 103–109, 128 y 139–140. El guardado verifica el permiso vigente y detecta cambios de ficha de otra sesión antes de escribir. La operación es transaccional y se ejecuta fuera del hilo de la interfaz. Las compras y ventas históricas conservan sus precios.
- Archivos Java: `vista/paneles/PanelInventario.java`, nuevo `vista/paneles/DialogoEdicionProducto.java` y `DAO/ProductoDAO.java`. En el UML final, reflejar el diálogo y la operación conjunta de actualización en ProductoDAO. Se mantienen el DDL y el diccionario.
- Datos de prueba: `base_datos/Fase3_BD_Grupo5_DML.sql` terminaba a mitad del INSERT de MARCA. Se recuperó únicamente el tramo faltante desde la revisión local de Fase 3 y se cotejó con ese antecedente. Para Kingston Fury 16GB, producto 6, el detalle de compra 4 suma 10 unidades y no hay líneas de venta. Se corrigió el stock inicial de 0 a 10 conservando su estado Descontinuado. Se verificaron estáticamente las 25 tablas con carga y la conservación del contenido previo, incluidos los diez hashes. La base instalada no se consultó ni se modificó. Para probar la edición en la instalación actual no se necesita ejecutar SQL ni recargar el DML.
- Maven compiló 62 archivos fuente con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-003 funciona correctamente. La confirmación corresponde a la unidad en conjunto y no se adjuntaron capturas.

**Comprobación desde `bitybyte.Main`**

1. Ingresar como Inventario y Compras o Empleado Admin. En Inventario, seleccionar un producto activo y abrir Ver detalle → Editar producto. Anotar sus valores originales.
2. Probar un precio con tres decimales. Debe rechazarse. Introducir un precio válido, cambiar el stock mínimo y guardar. Reabrir la ficha después de actualizar. Deben persistir los cambios y conservarse el stock actual. Se pueden restaurar los valores originales desde la misma ficha.
3. Abrir un producto pendiente. El stock, el precio y el mínimo deben ser de consulta. Editar la descripción y guardar debe mantenerlo pendiente.
4. Con un producto de prueba destinado a retirarse, marcar Descontinuar producto y guardar. Rechazar la primera confirmación debe conservar el estado. Al confirmar, debe seguir consultable bajo el filtro Descontinuado y quedar fuera del catálogo del cliente al actualizarlo.

### F4-004 · 1 de diciembre de 2026 · Gestión de categorías

- Se añadió **Categorías** al menú de Inventario y Compras y Empleado Admin. La vista permite listar categorías activas e inactivas, buscar por ID o nombre, crear, renombrar, desactivar y reactivar. El DAO verifica el permiso vigente antes de consultar o guardar.
- Conforme a las reglas 79–80, 128 y 139–141, desactivar una categoría conserva los productos asociados e impide asignarla a otros productos. Al reactivarla vuelve a aparecer entre las opciones disponibles.
- Archivos Java en `bitybyte`. Se añadieron `vista/paneles/PanelCategorias.java` y la entrada de navegación en `vista/VentanaEmpleado.java`. Se actualizaron las operaciones de `DAO/CategoriaDAO.java`. Reflejar el panel y las firmas del DAO en el UML final. La unidad usa el esquema actual y puede comprobarse con la base instalada.
- Implementado con Codex. Maven compiló 63 archivos fuente con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que la gestión de categorías funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar como Inventario y Compras o Empleado Admin. Abrir **Categorías**, crear una categoría de prueba, buscarla por nombre o ID y renombrarla. Pulsar **Actualizar** y comprobar que conserva el ID y muestra el nuevo nombre.
2. Seleccionarla, pulsar **Desactivar** y confirmar. Debe figurar como **Inactiva** y dejar de aparecer en **Inventario → + Nuevo producto**. Volver a **Categorías**, activarla y verificar que vuelve a aparecer al abrir el formulario.
3. Si se prueba con una categoría ya asociada a un producto, comprobar que la ficha conserva la asociación durante la desactivación y reactivar la categoría al terminar.

### F4-005 · 1 de diciembre de 2026 · Gestión de marcas

- Inventario y Compras y Empleado Admin pueden listar marcas activas e inactivas, buscar por ID o nombre, crear, renombrar, desactivar y reactivar marcas. El DAO verifica el permiso vigente y confirma los cambios dentro de la misma transacción.
- Conforme a las reglas 81–82, 128 y 139–141, desactivar una marca conserva las asociaciones existentes y la excluye de nuevas asignaciones. Al reactivarla, vuelve a estar disponible en los formularios.
- Con Codex se convirtió `PanelCategorias.java` en `PanelClasificaciones.java`, compartido por ambas entradas en `VentanaEmpleado.java`. Se actualizaron `MarcaDAO.java`, `CategoriaDAO.java` y `EmpleadoDAO.java` para reutilizar la transacción con verificación de permisos. Reflejar el panel compartido y las firmas de los DAO en el UML final. Se puede comprobar la unidad con el esquema y los datos de la instalación actual.
- Maven compiló 63 archivos fuente con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-005 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar como Inventario y Compras o Empleado Admin. Abrir **Marcas**, crear una marca de prueba, buscarla por nombre o ID y renombrarla. Actualizar y comprobar que conserva el ID y muestra el nombre nuevo.
2. Desactivar la marca. Debe figurar como **Inactiva** y quedar fuera del selector de **Inventario → + Nuevo producto**. Reactivarla y volver a abrir el formulario para comprobar que reaparece.
3. Si se usa una marca ya asociada, comprobar que la ficha del producto conserva la asociación mientras está inactiva. Reactivarla al terminar. Abrir **Categorías** y comprobar que la búsqueda y los controles de esa vista siguen disponibles.

### F4-006 · 1 de diciembre de 2026 · Gestión de proveedores

- Inventario y Compras y Empleado Admin pueden listar y buscar proveedores por RUC o razón social, consultar su ficha, registrarlos, editar sus datos de contacto y cambiar su estado. El RUC identifica al proveedor y es de solo lectura al editar. La ficha admite uno o varios teléfonos, uno por línea.
- Según las reglas 92–94, 128, 139 y 141, la desactivación conserva compras y suministros. Los formularios de registro de productos usan el listado vigente de proveedores activos y el DAO de productos exige que el proveedor siga activo al confirmar una asociación.
- Se actualizaron `vista/VentanaEmpleado.java` y `DAO/ProveedorDAO.java`, y se añadió `vista/paneles/PanelProveedores.java`. Se reutilizó la transacción autorizada del DAO de empleados para guardar ficha y teléfonos conjuntamente. Reflejar el nuevo panel y las firmas del DAO en el UML final. El esquema actual permite comprobar la unidad.
- Con Codex, Maven compiló 64 archivos fuente con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que la implementación funciona correctamente.
- Se añadió a `PLAN_FASE4.md` la unidad de selección y gestión de imágenes para el registro y la edición de productos, a petición del usuario.

**Comprobación desde `bitybyte.Main`**

1. Iniciar sesión como Inventario y Compras o Empleado Admin y abrir **Proveedores**. Buscar un proveedor por RUC o razón social y comprobar que su ficha muestra el estado, los datos de contacto y los teléfonos.
2. Registrar un proveedor de prueba con RUC de 13 dígitos sin usar y dos teléfonos en líneas distintas. Abrir su ficha, editar la dirección y un teléfono, guardar y volver a consultar. El RUC debe mantenerse. Intentar registrar el mismo RUC debe informar que ya existe.
3. Desactivar el proveedor. Debe figurar como **Inactivo** y quedar fuera del selector de **Inventario → + Nuevo producto**. Reactivarlo y volver a abrir el formulario para comprobar que reaparece.

### F4-007 · 1 de diciembre de 2026 · Ofertas de proveedores

- **Proveedores → Ofertas** permite consultar por proveedor, comparar precios para un mismo producto y crear o actualizar una oferta sobre el ID del producto existente y el RUC del proveedor. La consulta conserva las asociaciones de proveedores inactivos y productos descontinuados. El guardado exige un proveedor activo y un producto disponible para abastecimiento. Las modificaciones afectan el precio vigente de `SUMINISTRA` y conservan los valores históricos de las compras.
- **Registrar producto ofrecido** ahora se abre desde Proveedores y admite varios proveedores por alta. Los productos nuevos quedan pendientes y con stock cero. La opción equivalente de Inventario se retiró. La regla 78 identifica los productos por ID. Como protección de alta, se rechaza una ficha coincidente en nombre, marca, categoría y descripción y se indica el ID que se puede reutilizar. La búsqueda por ID sigue distinguiendo variantes.
- Se añadieron `DAO/SuministraDAO.java` y `vista/paneles/DialogoOfertas.java`. Se actualizaron `DAO/ProductoDAO.java`, `vista/VentanaEmpleado.java` y los paneles `PanelProveedores.java`, `PanelRegistroProducto.java` y `PanelInventario.java`. Reflejar el nuevo DAO y el diálogo en el UML final. La unidad usa el esquema actual.
- Con Codex, Maven compiló 66 archivos fuente con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-007 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar como Inventario y Compras o Empleado Admin. En **Proveedores → Ofertas**, elegir un producto activo o pendiente y un proveedor activo que aún no lo ofrezca. Guardar un precio y volver a cambiarlo. Debe quedar una sola fila para esa combinación.
2. Cambiar el selector a **Todos los proveedores** manteniendo el producto. Deben verse juntos sus precios vigentes. Elegir un proveedor inactivo o un producto descontinuado debe dejar el guardado deshabilitado.
3. Usar **Proveedores → Registrar producto ofrecido** para dar de alta una ficha nueva con dos proveedores. Debe figurar como **Pendiente** con stock cero en Inventario. Al repetir la misma ficha, debe mostrarse el ID existente. Ambos suministros deben aparecer en Ofertas.

### F4-008 · 1 de diciembre de 2026 · Imágenes de producto

- El alta y la edición comparten un `JFileChooser` que acepta JPG, JPEG y PNG. El selector comprueba el formato real y muestra la vista previa. Al guardar, se copia el contenido validado a `src/main/resources/imagenes/` con un nombre único y SQL Server recibe la ruta relativa. `CargadorImagenes` puede leer la copia directamente durante la ejecución y también admite los recursos empaquetados.
- Cancelar el formulario descarta la selección sin crear un archivo. Si el guardado falla antes de confirmar la transacción, se retira la copia. Al sustituir una imagen importada por la aplicación, se retira la anterior después de comprobar las referencias de productos. Los recursos preexistentes se conservan. Si SQL Server no permite verificar el resultado de una confirmación interrumpida o el sistema de archivos impide retirar una copia, se conserva el archivo y se registra la incidencia para evitar romper una referencia válida.
- Archivos Java en `bitybyte`. Se añadió `vista/paneles/SelectorImagenProducto.java` y se actualizaron `utilidades/CargadorImagenes.java`, `vista/paneles/PanelRegistroProducto.java`, `vista/paneles/DialogoEdicionProducto.java` y `DAO/ProductoDAO.java`. Reflejar el componente compartido y las firmas del DAO en el UML final. Se usa el esquema vigente.
- Con Codex, Maven compiló 67 archivos fuente con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-008 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. En **Proveedores → Registrar producto ofrecido**, elige un JPG, JPEG o PNG. Comprueba la vista previa y guarda una ficha nueva. Abre su detalle en Inventario en la misma ejecución y verifica que aparece la imagen con una ruta `imagenes/producto-…`.
2. En **Inventario → Ver detalle → Editar producto**, elige otra imagen y cancela. Al volver al detalle debe verse la anterior y la carpeta de recursos debe conservar el mismo número de archivos. Repite y guarda. La nueva imagen debe verse inmediatamente y el archivo importado anterior debe retirarse si carece de referencias.
3. Intenta seleccionar un archivo de texto renombrado con extensión `.png`. El selector debe rechazarlo y conservar la vista previa que tenía.

### F4-009 · 1 de diciembre de 2026 · Compras de abastecimiento

- Inventario y Compras y Empleado Admin pueden abrir **Comprar** desde un proveedor activo. El borrador admite varias líneas, edición de cantidades y retiro de líneas. Para cada producto pendiente se exige precio de venta y stock mínimo. Los totales se calculan con `BigDecimal` y el IVA del subtotal se redondea a dos decimales.
- Al confirmar se verifican el empleado de la sesión, el proveedor, el estado de los productos, los precios ofrecidos y la tasa vigente en la fecha del servidor SQL. Si cambian los datos mostrados, se pide actualizar y revisar. Una sola transacción guarda la cabecera y las líneas, incrementa el stock y activa los pendientes con sus condiciones iniciales. Los fallos revierten el conjunto.
- **Historial de compras** está disponible también para proveedores inactivos. Muestra el empleado, la fecha, las líneas y los totales derivados de los precios unitarios históricos y la tasa asociada a la compra.
- Nuevos archivos en `bitybyte`: `DAO/CompraDAO.java`, `vista/paneles/DialogoCompra.java` y `vista/paneles/DialogoHistorialCompras.java`. Se actualizaron `DAO/ProductoDAO.java`, `DAO/SuministraDAO.java`, `modelo/compras/Compra.java` y `vista/paneles/PanelProveedores.java`. Incorporar estos componentes al UML final. La unidad utiliza el esquema actual.
- Con Codex, Maven compiló 70 archivos fuente con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-009 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Con Inventario y Compras o Empleado Admin, anotar el stock de un producto activo y otro pendiente ofrecidos por el mismo proveedor. Si conserva el DML local, MantaTech ofrece Logitech G203 y Lenovo ThinkVision E24.
2. En **Proveedores**, seleccionar ese proveedor y pulsar **Comprar**. Agregar ambos productos, definir precio de venta y stock mínimo del pendiente, revisar subtotal, IVA y total, y confirmar.
3. Abrir **Historial de compras** y comprobar el ID, las cantidades, los precios unitarios y el total. En **Inventario**, comprobar que cada stock subió en su cantidad y que el pendiente ahora figura como **Activo** con los valores ingresados.
4. Abrir otra compra y cerrarla tras agregar una línea. El historial y las existencias deben conservar los valores de la compra confirmada.

### F4-010 · 1 de diciembre de 2026 · Clientes presenciales

- **Clientes** permite identificar por cédula y consultar o dar de alta clientes presenciales como preparación para la venta local. La vista y el DAO exigen el permiso `REGISTRAR_VENTA_LOCAL`, disponible para Ventas y Pedidos y Empleado Admin.
- Para una cédula nueva se registran la persona, sus teléfonos, su dirección principal y el subtipo cliente en una sola transacción. Para una persona ya existente se reutiliza su ID y se añade solo el subtipo si falta. Si ya es cliente, se muestra su ficha. Rigen las reglas 1–4, 12–17 y 126.
- En `bitybyte` se añadió `vista/paneles/PanelClientes.java` y se actualizaron `vista/VentanaEmpleado.java`, `DAO/ClienteDAO.java`, `DAO/PersonaDAO.java` y `DAO/ClienteOnlineDAO.java`. Los dos tipos de alta reutilizan el bloqueo por cédula en PersonaDAO. La unidad usa el esquema vigente. Incorporar el panel y las operaciones nuevas al UML final.
- Con Codex, Maven compiló 71 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-010 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar como Ventas y Pedidos o Empleado Admin. En **Clientes**, buscar por cédula a un cliente existente. Debe mostrarse su ficha y el alta debe quedar deshabilitada.
2. Buscar a una persona registrada solo como empleado. Anotar el ID, pulsar **Registrar cliente** y volver a buscar. Debe aparecer como cliente con el mismo ID y datos.
3. Buscar una cédula nueva de 10 dígitos y completar el formulario con una ciudad, dirección y dos teléfonos. Guardar y volver a buscar para verificar los datos. Una cédula de formato inválido o un correo ya registrado deben rechazarse.

### F4-011 · 1 de diciembre de 2026 · Alta de cliente online

- **Crear cuenta de cliente online** está disponible en el acceso de cliente. Primero verifica cédula y correo. Si la persona existe y ambos coinciden, conserva sus datos y añade los subtipos requeridos. Si la cédula es nueva, solicita la ficha personal. La cuenta activa y su carrito se crean juntos en una transacción. Se usa Argon2id para la contraseña online y se respeta la independencia de las credenciales de empleado, conforme a las reglas 5–7 y 18.
- En `bitybyte` se actualizaron `vista/VentanaLogin.java`, `vista/paneles/PanelClientes.java` y `DAO/ClienteOnlineDAO.java`. Se añadieron `vista/paneles/DialogoRegistroClienteOnline.java` y `vista/paneles/FormularioPersona.java`, compartido por las altas presencial y online. Reflejar los componentes en el UML final. La unidad utiliza el esquema vigente.
- Con Codex, Maven compiló 73 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-011 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Seleccionar **Cliente online → Crear cuenta de cliente online**. Usar la cédula y el correo de un cliente presencial sin cuenta online. Debe pedir solo la contraseña y su confirmación. Con un correo distinto, debe rechazar la combinación.
2. Crear la cuenta, entrar con la contraseña elegida y abrir el carrito. Debe estar vacío. Agregar un producto disponible, cerrar sesión e ingresar de nuevo para comprobar que la línea persiste.
3. Repetir con una cédula y correo nuevos. Debe pedir los datos personales y crear una cuenta con carrito vacío. Al intentar crear de nuevo esa cuenta, debe indicar que ya existe.

### F4-012 · 1 de diciembre de 2026 · Gestión de empleados

- **Empleados** permite a Personal y Empleado Admin consultar y buscar empleados por código, cédula o nombre. El alta reutiliza los datos de una persona existente o crea su ficha junto con la cuenta interna en una transacción. Se verifica la unicidad del código de empleado y el alta protege la contraseña mediante Argon2id.
- **Editar datos** actualiza la ficha personal compartida, incluida la dirección, el correo y los teléfonos. **Cambiar rol** y **Activar/Desactivar** actúan sobre la cuenta interna. Personal dispone de los cuatro roles ordinarios y la gestión de cuentas administrativas queda reservada a otro administrador para la asignación del rol o a un administrador autorizado para editar datos y estado. Si el operador cambia su propio rol o estado, debe autenticarse de nuevo. Se protege al último administrador activo para conservar el acceso administrativo.
- En `bitybyte` se añadió `vista/paneles/PanelEmpleados.java` y se actualizaron `vista/paneles/FormularioPersona.java`, `vista/VentanaEmpleado.java`, `DAO/EmpleadoDAO.java` y `DAO/PersonaDAO.java`. La unidad usa el esquema vigente. Reflejar el panel y las operaciones de gestión en el UML final.
- Con Codex, Maven compiló 74 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-012 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar como Personal. En **Empleados → Registrar empleado**, usar un cliente de prueba cuya cédula todavía no tenga cuenta interna. Debe reutilizar su ficha y ofrecer los cuatro roles ordinarios. Guardar con un código único y una contraseña interna.
2. Buscar la cuenta creada, editar un teléfono o la dirección y cambiarla a otro rol ordinario. Volver a abrir la ficha y comprobar los datos guardados. Seleccionar un Empleado Admin y comprobar que las acciones de modificación quedan deshabilitadas para Personal.
3. Desactivar la cuenta de prueba y comprobar que su acceso interno se rechaza. Reactivarla desde Personal o Empleado Admin y comprobar que vuelve a entrar con el rol asignado.

### F4-013 · 1 de diciembre de 2026 · Gestión de contraseñas

- **Cambiar contraseña** está disponible dentro de las sesiones de cliente online y empleado. Solicita la contraseña actual, la nueva y su confirmación. **Recuperar contraseña** está disponible en el inicio de sesión para el tipo de acceso seleccionado. La recuperación simulada verifica la coincidencia de cédula y correo conforme a las reglas 144–146.
- El diálogo reutiliza los métodos de `ClienteOnlineDAO` y `EmpleadoDAO` que guardan el hash Argon2id de cada acceso. La contraseña del otro tipo de cuenta y el estado de activación se conservan. Las operaciones de base de datos se ejecutan fuera del hilo de la interfaz.
- Se añadió `vista/componentes/DialogoContrasena.java` y se actualizaron `vista/componentes/MenuLateral.java`, `vista/VentanaLogin.java`, `vista/VentanaClienteOnline.java` y `vista/VentanaEmpleado.java`. La unidad usa el esquema vigente. Reflejar el diálogo en el UML final.
- Con Codex, Maven compiló 75 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-013 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar con una cuenta de prueba y elegir **Cambiar contraseña**. Comprobar que una contraseña actual incorrecta y una confirmación distinta se rechazan. Guardar con datos válidos, cerrar sesión y verificar que funciona la contraseña nueva.
2. Desde el inicio de sesión, seleccionar el tipo de acceso y pulsar **Recuperar contraseña**. Probar primero con un correo que no corresponda a la cédula. Después usar el par correcto y verificar el acceso con la contraseña recuperada.
3. Repetir con el otro tipo de acceso. Si la persona tiene las dos cuentas, comprobar que el cambio o la recuperación de una conserva la contraseña de la otra.

### F4-014 · 1 de diciembre de 2026 · Perfil del cliente online

- **Mi perfil** permite a un cliente online activo consultar y editar nombres, apellidos, correo, teléfonos y dirección principal. La cédula se muestra como identificador de solo lectura. Los cambios actualizan la ficha compartida de Persona conforme a las reglas 12–17 y 143. Una persona con los dos accesos usa el nuevo correo en ambos.
- Se reutilizó el formulario personal y se compartió con la edición de empleados la verificación de concurrencia, la unicidad del correo y el guardado transaccional de datos y teléfonos. La dirección principal queda disponible para el flujo de pedido, que conservará su propia dirección histórica según las reglas 31–32.
- Se añadió `vista/paneles/PanelPerfilCliente.java` y se actualizaron `vista/VentanaClienteOnline.java`, `vista/componentes/BarraSuperior.java`, `DAO/ClienteOnlineDAO.java`, `DAO/PersonaDAO.java` y `DAO/EmpleadoDAO.java`. La unidad usa el esquema vigente.
- Con Codex, Maven compiló 76 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-014 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Iniciar sesión como cliente online y abrir **Mi perfil**. Editar un teléfono o la dirección principal, guardar y pulsar **Recargar datos** para comprobar la persistencia.
2. Intentar guardar el correo de otra persona. Debe rechazarse. Después guardar un correo de prueba disponible, cerrar sesión y entrar con el nuevo correo y la misma contraseña.
3. Si la persona tiene también acceso interno, comprobar que puede entrar como empleado con el nuevo correo y su contraseña interna.

### F4-015 · 1 de diciembre de 2026 · Ventas presenciales

- Desde **Clientes**, Ventas y Pedidos y Empleado Admin identifican al comprador por cédula y reutilizan el flujo de alta cuando haga falta. La venta admite varias líneas con productos activos y existencias suficientes. Permite cambiar cantidades, retirar líneas, elegir un método de pago precargado y revisar subtotal, IVA y total.
- La confirmación verifica permisos, stock, precio y tasa vigente. Una transacción registra venta, líneas, pago simulado y factura, y descuenta existencias. Los precios unitarios y la tasa asociada se conservan para la consulta histórica. El historial por cliente muestra la factura y el monto cobrado.
- Se añadieron `DAO/VentaLocalDAO.java`, `DAO/TasaIVADAO.java` y `vista/paneles/DialogoVentaLocal.java`. Se actualizaron `vista/paneles/PanelClientes.java`, `DAO/CompraDAO.java`, `vista/paneles/DialogoCompra.java`, `modelo/compras/Compra.java` y `modelo/ventas/TasaIVA.java` para compartir la consulta de la tasa vigente y el cálculo con `BigDecimal`. Se usa el esquema vigente.
- Con Codex, Maven compiló 79 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-015 funciona correctamente. La factura se consulta en pantalla. La exportación a PDF corresponde al módulo 10.

**Comprobación desde `bitybyte.Main`**

1. Iniciar sesión como Ventas y Pedidos o Empleado Admin. En **Clientes**, buscar por cédula a un cliente de prueba y pulsar **Nueva venta**. Seleccionar un producto e intentar agregar una cantidad mayor que el stock mostrado. Debe rechazarse.
2. Agregar existencias válidas, elegir un método de pago y confirmar. Comparar la factura que aparece con el subtotal, IVA y total mostrados antes de confirmar.
3. Abrir **Historial de ventas** para consultar la misma factura. Con Empleado Admin o Inventario y Compras, verificar en Inventario que el stock bajó en las cantidades vendidas.
4. Preparar otra venta y pulsar **Cancelar** antes de confirmar. El historial debe conservar únicamente la venta confirmada y el stock debe mantenerse.

### F4-016 · 1 de diciembre de 2026 · Confirmación de pedidos

- **Mi carrito → Continuar al pedido** permite revisar las líneas, elegir la dirección principal o indicar otra para esa compra, seleccionar un método de pago simulado y confirmar los importes. La dirección de entrega se guarda en el pedido de forma independiente de la dirección principal.
- Una sola transacción verifica la cuenta activa, el carrito, los precios, la disponibilidad y el IVA. Guarda la venta, el pedido en estado **Empaquetándose**, las líneas, el pago y la factura, descuenta stock y vacía el carrito. Las validaciones y los errores SQL revierten la operación.
- Se añadieron `DAO/PedidoDAO.java`, `DAO/VentaDAO.java` y `vista/paneles/DialogoConfirmarPedido.java`. Se actualizaron `DAO/CarritoDAO.java`, `DAO/ClienteOnlineDAO.java`, `DAO/VentaLocalDAO.java`, `vista/paneles/DialogoVentaLocal.java`, `vista/paneles/PanelClientes.java` y `vista/paneles/PanelCarrito.java`. Las ventas presenciales y los pedidos comparten la validación final y el guardado de venta, pago, factura y stock.
- Con Codex, Maven compiló 82 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-016 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Iniciar sesión como Cliente online, agregar un producto con stock y abrir **Mi carrito → Continuar al pedido**. Verificar cantidades, IVA y dirección principal. Pulsar **Volver al carrito** y comprobar que se conserva la línea.
2. Volver al pedido, desmarcar **Usar mi dirección principal** e ingresar una dirección de prueba. Elegir un método de pago, revisar y confirmar. La pantalla debe mostrar los números de pedido y factura, el estado **Empaquetándose**, la dirección elegida y el total.
3. Comprobar que el carrito queda vacío, que **Mi perfil** conserva su dirección principal y que el stock baja en la cantidad pedida. Repetir con la dirección principal si se desea validar ambas opciones.

### F4-017 · 1 de diciembre de 2026 · Historial de compras del cliente

- **Mis compras** permite a una cuenta online activa consultar sus pedidos y compras presenciales, filtrar por modalidad y abrir el detalle de cada operación. Muestra las líneas de factura con precios históricos, IVA, monto cobrado, método y estado del pago. Los pedidos incluyen su estado, la dirección guardada y la fecha de reembolso cuando existe.
- Se añadió `vista/paneles/PanelHistorialCliente.java` y se actualizaron `vista/VentanaClienteOnline.java`, `DAO/ClienteOnlineDAO.java`, `DAO/VentaDAO.java` y `DAO/VentaLocalDAO.java`. La consulta usa el ID de la persona autenticada y reutiliza la lectura de comprobantes del historial presencial. Se usa el esquema vigente. La consulta de factura es en pantalla y la exportación a PDF pertenece al módulo 10.
- Con Codex, Maven compiló 83 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-017 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar como Cliente online, abrir **Mis compras** y seleccionar el pedido probado en F4-016. Verificar estado, dirección de entrega, precios, total y número de factura.
2. Elegir el filtro **Compra presencial**. Si la persona tiene una venta local, abrirla y comparar el número de factura y el total con el historial de la vista interna **Clientes**. Si la cuenta no tiene ventas de esa modalidad, debe aparecer el mensaje de lista vacía.
3. Entrar con otra cuenta online y comprobar que **Mis compras** muestra únicamente sus operaciones.

### F4-018 · 1 de diciembre de 2026 · Gestión interna de pedidos

- **Pedidos** permite a Ventas y Pedidos y Empleado Admin buscar por número de pedido, nombre o cédula, filtrar por estado y consultar entrega, líneas y factura. La vista del cliente reutiliza el formato del comprobante.
- El avance autorizado sigue **Empaquetándose → En camino → Entregado** y exige confirmación. El DAO verifica el permiso y actualiza solo cuando el pedido conserva el estado que vio el empleado. **Entregado** y **Cancelado** quedan disponibles para consulta, conforme a las reglas 42–45 y 50–51.
- Se añadieron `vista/paneles/PanelPedidos.java` y `vista/paneles/DetalleComprobante.java`. Se actualizaron `vista/VentanaEmpleado.java`, `vista/paneles/PanelHistorialCliente.java`, `DAO/PedidoDAO.java`, `DAO/VentaDAO.java`, `enums/EstadoPedido.java` y `modelo/ventas/Pedido.java`. Se usa el esquema vigente.
- Con Codex, Maven compiló 85 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-018 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entrar como Ventas y Pedidos o Empleado Admin y abrir **Pedidos**. Buscar un pedido en **Empaquetándose**, abrir el detalle y comprobar cliente, dirección, líneas y factura.
2. Pulsar **Marcar En camino** y confirmar. Verificar que el pedido aparece con ese estado. Después pulsar **Marcar Entregado** y comprobar que el avance queda deshabilitado.
3. Entrar como el cliente y abrir **Mis compras**. Comprobar que el pedido muestra **Entregado** y conserva su factura y sus importes.

### F4-019 · 3 de diciembre de 2026 · Cancelación y reembolso simulado

- Desde **Mis compras**, el cliente online puede confirmar la cancelación de un pedido propio en **Empaquetándose**, conforme a las reglas 46–49. El historial recarga el pedido y muestra el estado **Cancelado**, el pago **Reembolsado** y la fecha de reembolso.
- Una transacción verifica la cuenta activa, la titularidad y el estado inicial. Cambia el estado, devuelve al inventario las cantidades de las líneas y registra el reembolso con la fecha del servidor. El pedido, las líneas, el monto original del pago y la factura permanecen en el historial. Si falla un paso, se revierte la operación completa.
- Se actualizaron `DAO/PedidoDAO.java`, `DAO/ClienteOnlineDAO.java`, `vista/paneles/PanelHistorialCliente.java` y `vista/VentanaClienteOnline.java`. Se usa el esquema vigente.
- Con Codex, Maven compiló 85 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-019 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Anotar el stock de un producto de un pedido de prueba en **Empaquetándose**. Entrar como el cliente, abrir **Mis compras**, seleccionar ese pedido y rechazar la confirmación de **Cancelar pedido**. El pedido debe seguir en el mismo estado.
2. Confirmar la cancelación. Verificar **Cancelado**, pago **Reembolsado**, fecha de reembolso y la misma factura. Volver a consultar Inventario y comprobar que el stock aumentó exactamente en las unidades vendidas.
3. Seleccionar el mismo pedido cancelado y un pedido **En camino** o **Entregado**. El botón de cancelación debe quedar deshabilitado.

### F4-020 · 3 de diciembre de 2026 · Repetición de pedidos

- **Mis compras → Repetir pedido** vuelve a agregar al carrito los productos de un pedido propio, conforme a las reglas 75–77. Conserva las líneas existentes y suma la cantidad original cuando el producto está activo, tiene precio vigente y el stock alcanza para la cantidad acumulada. El resultado identifica los productos omitidos y permite abrir el carrito para revisar los precios vigentes.
- Se reutilizó el alta de líneas del carrito. La transacción verifica la cuenta activa y la titularidad del pedido y del carrito. Una falla de escritura revierte los cambios. La operación solo actualiza el carrito, sin reservar existencias.
- Se modificaron `DAO/PedidoDAO.java`, `DAO/CarritoDAO.java`, `vista/paneles/PanelHistorialCliente.java` y `vista/VentanaClienteOnline.java`. Se usa el esquema vigente.
- Con Codex, Maven compiló 85 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-020 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entra como cliente, abre **Mis compras**, elige un pedido anterior y pulsa **Repetir pedido**. Tras confirmar, pulsa **Ir al carrito** y compara las cantidades y los precios con el catálogo vigente.
2. Con una línea ya presente en el carrito, repite un pedido que incluya ese producto. Comprueba que hay una sola línea y que se suma la cantidad únicamente si alcanza el stock. Si falta stock o un producto está descontinuado, debe aparecer entre los omitidos.
3. Cierra sesión y vuelve a entrar para comprobar que las líneas agregadas persisten. Verifica que el historial sigue mostrando los importes del pedido original.

### F4-021 · 3 de diciembre de 2026 · Ficha del catálogo y mensajes del carrito

- El detalle del catálogo muestra nombre, clasificación, precio, disponibilidad y descripción técnica en un área desplazable. La descripción se presenta como texto, con sus párrafos y saltos de línea.
- El carrito mantiene la confirmación o el error de la última acción durante la recarga automática. Al entrar de nuevo, actualizar manualmente o iniciar otra operación se limpia el aviso anterior. Las respuestas asíncronas de visitas anteriores no vuelven a mostrar avisos en la nueva vista.
- Se modificaron `vista/paneles/PanelDetalleProducto.java`, `vista/paneles/PanelCarrito.java` y `vista/VentanaClienteOnline.java`. Maven compiló 85 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-021 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entra como cliente online, abre un producto con descripción extensa y reduce la altura de la ventana. Desplázate hasta el final de la descripción. Los controles para agregar deben seguir accesibles.
2. En **Mi carrito**, cambia una cantidad y verifica que la confirmación continúa visible al terminar la recarga. Pulsa **Actualizar** y verifica que se limpia. Repite la edición, abre **Catálogo** y regresa al carrito para comprobar que el aviso anterior no reaparece.
3. Deja una línea en el carrito, cierra la aplicación y vuelve a ejecutar `Main`. Inicia sesión con la misma cuenta. La línea y su cantidad deben seguir guardadas y los avisos de la sesión anterior no deben aparecer.

### F4-022 · 3 de diciembre de 2026 · Consultas financieras

- **Finanzas** permite a Finanzas y Empleado Admin consultar movimientos por fechas inclusivas y filtrar la tabla por modalidad o tipo. La consulta reúne cobros de ventas presenciales y pedidos, reembolsos y compras de abastecimiento con su referencia, tercero, método cuando corresponde y monto.
- Los cobros se muestran por su fecha original y los reembolsos por su propia fecha, incluso si pertenecen a otro período. El gasto de cada compra usa las cantidades, precios y tasa de IVA históricos. La diferencia del período corresponde a cobros menos reembolsos y compras, conforme al alcance de consultas de las reglas 130 y 133–136.
- Se añadieron `DAO/FinanzasDAO.java` y `vista/paneles/PanelFinanzas.java`. Se actualizó `vista/VentanaEmpleado.java`. La unidad usa el esquema vigente.
- Maven compiló 87 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-022 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entra como **Finanzas** o **Empleado Admin**. Abre **Finanzas**, ingresa un período conocido en formato AAAA-MM-DD y pulsa **Consultar**. Con el DML académico cargado, el período del 1 de octubre al 30 de noviembre de 2026 contiene compras y ventas de prueba.
2. Filtra por **Compra de abastecimiento** y compara el importe de una fila con el historial del proveedor. Compara un cobro de venta o pedido con el pago guardado. Si hay un reembolso, comprueba que aparece en su propia fecha.
3. Quita el filtro y comprueba la diferencia del período. Prueba una fecha inicial posterior a la final y verifica que la consulta se rechaza.

### F4-023 · 3 de diciembre de 2026 · Estadísticas comerciales y financieras

- **Estadísticas** permite a Finanzas y Empleado Admin consultar por período el número de ventas presenciales y pedidos, los cobros, los reembolsos, las compras y la diferencia agrupados por mes. También muestra los usos y cobros por método de pago y hasta 20 productos ordenados por unidades vendidas con pago vigente.
- Los totales mensuales y los métodos reutilizan los movimientos de Finanzas. Se agrupan los cobros por fecha de pago, las compras por su fecha y los reembolsos por la fecha en que se registraron. El ranking de productos usa cantidades y precios de las líneas históricas. La consulta comprueba el permiso específico de estadísticas y usa el esquema vigente.
- Se añadieron `DAO/EstadisticasDAO.java` y `vista/paneles/PanelEstadisticas.java`. Se actualizaron `DAO/FinanzasDAO.java`, `vista/VentanaEmpleado.java` y `PLAN_FASE4.md`. El plan recoge la pausa acordada tras la validación integral, antes del pulido visual.
- Maven compiló 89 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-023 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. Entra como Finanzas o Empleado Admin. Abre **Estadísticas**, consulta un período con compras y ventas y compara los importes de **Por mes** con **Finanzas** para las mismas fechas.
2. Abre **Métodos de pago** y verifica la cantidad de cobros por método. Comprueba en **Productos más vendidos** que las unidades correspondan a ventas con pago vigente y que el subtotal use el precio de la línea histórica.
3. Consulta un período sin movimientos para comprobar que las tablas quedan vacías.

### F4-024 · 3 de diciembre de 2026 · Gestión de tasas de IVA

- **Tasas de IVA** permite a Finanzas y Empleado Admin consultar vigencias históricas, vigentes y programadas, y registrar una tasa del 0 al 99.99 por ciento con hasta dos decimales.
- El inicio se compara con la fecha del servidor. Se rechazan las fechas pasadas y los inicios duplicados. Si la nueva vigencia coincide con la anterior, esta se cierra el día previo. Si existe una tasa posterior, el nuevo período se cierra el día previo a esa tasa. El registro y el cierre se guardan en una sola transacción.
- Se conserva el porcentaje y el identificador de las tasas aplicadas a compras y facturas, conforme a las reglas 67–72 y 123. Se rechaza un cierre que deje operaciones ya registradas fuera de la vigencia de su tasa. La consulta de IVA vigente que usan compras y ventas sigue leyendo el mismo catálogo.
- Se añadió `vista/paneles/PanelTasasIVA.java` y se actualizaron `DAO/TasaIVADAO.java` y `vista/VentanaEmpleado.java`. Se usa el esquema vigente. Maven compiló 90 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. El usuario confirmó que F4-024 funciona correctamente.

**Comprobación desde `bitybyte.Main`**

1. En la base de prueba, entra como Finanzas o Empleado Admin y abre **Tasas de IVA**. Intenta registrar una fecha pasada y verifica que se rechaza.
2. Registra una tasa con inicio futuro que no coincida con otro inicio. Comprueba que figura como **Programada** y que el período anterior, si estaba abierto, acaba el día anterior. Repite la fecha y comprueba que se rechaza.
3. Consulta una compra o factura previa y verifica que conserva el IVA original. Comprueba que una venta o compra fechada antes del nuevo inicio todavía usa la tasa vigente.

### F4-025 · 3 de diciembre de 2026 · Facturas PDF

- **Guardar factura PDF** exporta una venta presencial o un pedido desde **Mis compras** y desde las vistas autorizadas de **Clientes** y **Pedidos**. El selector permite elegir destino y pide confirmación para reemplazar un archivo existente.
- El PDF incluye la etiqueta **Simulación académica**, la identificación de Bit&Byte y del cliente, el número y fecha de emisión, la modalidad, el pago y las líneas de la venta. Los importes usan las cantidades, precios y tasa de IVA guardados en la operación. El nombre y la cédula proceden de la ficha asociada. Se usa el esquema vigente.
- Se añadieron `utilidades/FacturaPDF.java` y `vista/paneles/ExportarFactura.java`. Se actualizaron `pom.xml`, `DAO/VentaDAO.java` y los paneles `PanelHistorialCliente.java`, `PanelClientes.java` y `PanelPedidos.java`.
- Maven compiló 92 archivos con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`. Se generaron y revisaron todas las páginas de dos PDFs ficticios, una venta presencial de una página y un pedido de tres páginas. El usuario confirmó que F4-025 funciona correctamente desde Main.

**Comprobación desde `bitybyte.Main`**

1. Entra como cliente online, abre **Mis compras**, selecciona un pedido y pulsa **Guardar factura PDF**. Abre el archivo y compara el número, las líneas, el IVA y el total con el detalle. Repite con una compra presencial vinculada a la misma cuenta, si está disponible.
2. Entra como Ventas y Pedidos o Empleado Admin. Exporta desde **Clientes → Historial de ventas** y desde el detalle de **Pedidos**. Comprueba que ambos archivos llevan la etiqueta **Simulación académica**.
3. Intenta guardar de nuevo con el mismo nombre y rechaza el reemplazo. El PDF anterior debe seguir disponible.

### Módulo 11 · 3 de diciembre de 2026 · Validación integral

- Las unidades funcionales hasta F4-025 están implementadas y revisadas individualmente. Maven verificó el estado del proyecto con Java 17 mediante `mvn -o -DskipTests compile` y devolvió `BUILD SUCCESS`.
- Verificación inicial del 3 de diciembre de 2026. `bitybyte.Main` arrancó desde IntelliJ y mostró la pantalla de inicio de sesión. El servicio local SQL Server Express respondió en el puerto configurado. El arranque y la disponibilidad del puerto se comprobaron antes de iniciar sesión con una cuenta de prueba.
- Ejecutar los casos desde `bitybyte.Main` en IntelliJ sobre la base de prueba. Anotar para cada caso el resultado observado y la evidencia disponible, como el ID de la operación, los saldos antes y después o una captura sin credenciales. Usar SSMS para consultar datos cuando haga falta.

| Caso | Flujo desde Main | Resultado esperado | Evidencia individual al iniciar la revisión |
|---|---|---|---|
| V11-01 | Iniciar sesión con cuentas de prueba de cliente online y empleado. Repetir con clave incorrecta y con un empleado de prueba inactivo. Comparar la navegación de los cinco roles. | Las cuentas activas válidas entran a su ventana. Las credenciales incorrectas y las cuentas inactivas se rechazan. Cada rol accede a las operaciones asignadas. | Pendiente |
| V11-02 | Registrar, editar y desactivar un registro de prueba donde aplique. Probar un valor obligatorio vacío y una cédula o correo duplicados al registrar una persona nueva. Cambiar una imagen de producto. | Los datos válidos persisten y el historial se conserva. Los datos inválidos se rechazan, los duplicados se controlan y la nueva imagen se ve al guardar. | Pendiente |
| V11-03 | Registrar la primera compra a proveedor de un producto pendiente. Anotar existencias, precio y mínimo. Consultar después Inventario y el historial del proveedor. | El producto se activa con los datos comerciales exigidos y el stock sube en la cantidad comprada. El historial conserva cantidades, costo e IVA. | Pendiente |
| V11-04 | Registrar una venta presencial y confirmar un pedido online. Comprobar stock y carrito. Intentar confirmar otra operación cuya disponibilidad haya cambiado tras revisar los importes. | Las operaciones válidas generan las facturas y descuentan las unidades vendidas. El pedido confirmado vacía su carrito. La operación rechazada conserva carrito y stock y no genera venta, pago ni factura. | Pendiente |
| V11-05 | Cancelar un pedido que esté **Empaquetándose**. Intentar cancelar otra vez y probar con un pedido **En camino**. | El pedido cancelado conserva su factura, registra un solo reembolso y devuelve las unidades al stock una sola vez. El pedido en camino queda sin cambios. | Pendiente |
| V11-06 | Reiniciar Main y consultar los historiales, las facturas PDF, Finanzas y Estadísticas. Comparar cantidades, precios, IVA y movimientos del mismo período. | Persisten los cambios y los importes históricos. Los reembolsos aparecen en su propia fecha. Los PDFs conservan los importes y la etiqueta académica. | Pendiente |
| V11-07 | Solo en la base de prueba, iniciar **Debug** desde Main y confirmar un pedido válido. Colocar un punto de interrupción en la llamada a `guardarLineas` de `VentaDAO.confirmar`. En ese punto, cambiar el argumento local `idMetodo` a `0` con **Set Value** y continuar para provocar el rechazo del pago por su clave foránea. Quitar el punto y reintentar normalmente. | La aplicación informa del error. La venta provisional, el pedido y sus líneas se revierten. El stock y el carrito permanecen intactos. El reintento válido registra una sola operación. | Pendiente |
| V11-08 | Ejecutar Main con una configuración de prueba de IntelliJ que use un valor ficticio inválido para `DB_PASSWORD`. Intentar iniciar sesión y repetir con la configuración habitual. | El fallo de conexión se informa sin exponer credenciales. El inicio de sesión funciona con la configuración habitual. | Pendiente |

**Cierre del módulo 11 · 4 de diciembre de 2026.** El usuario confirmó que completó la validación manual de todas las funcionalidades y que sus observaciones corresponden al diseño. Constituye una confirmación global. No se recibieron resultados individuales ni evidencias por caso.

**Módulo 12.** El usuario entregó el logotipo y autorizó el inicio de sesión. La implementación del 5 de diciembre de 2026 está registrada en [PROGRESO_FRONTEND.md](PROGRESO_FRONTEND.md), con el alcance general en [PLAN_FRONTEND.md](PLAN_FRONTEND.md).

## Registro de cada nueva unidad (añadir al finalizar)
- ID / fecha / módulo:
- Qué se implementó y qué archivos cambiaron:
- Decisión de negocio o técnica, impacto sobre UML/DDL/diccionario si aplica:
- Compilación ejecutada y resultado real (o no ejecutada y razón):
- Pasos de validación desde Main / resultado esperado:
- Resultado observado por el usuario y evidencia si existe:
- Estado: pendiente de validación humana / validado / bloqueado.
- Siguiente unidad (solo iniciar cuando el usuario lo pida):


**Módulo 12 · 7 de diciembre de 2026.** Rediseño de Mi Carrito compilado con Java 17. Los archivos, las decisiones de interfaz y los pasos pendientes de comprobar desde Main están en [PROGRESO_FRONTEND.md](PROGRESO_FRONTEND.md).

Se ajustaron la alineación, los nombres largos y la altura de la lista en `PanelCarrito.java`. Maven compiló con Java 17. La [comprobación visual desde Main](PROGRESO_FRONTEND.md) sigue pendiente.

Se redondearon los cuadros del carrito y se aceleró el refresco de importes al confirmar una cantidad. Se corrigió la configuración del borde que causaba el aviso de FlatLaf. La compilación de Java 17 pasó. El [registro del frontend](PROGRESO_FRONTEND.md) recoge la comprobación pendiente.

Se rediseñó la confirmación de compra en `DialogoConfirmarPedido.java`. `PanelCarrito.java` alinea los encabezados y `Tema.java` unifica la tipografía de los avisos. Maven compiló con Java 17. El [registro del frontend](PROGRESO_FRONTEND.md) detalla la comprobación pendiente desde Main.

La ventana de pago incorpora los cinco PNG adjuntos en dos filas centradas y se abre con tamaño fijo. Maven compiló con Java 17. La revisión visual y del tamaño desde Main queda registrada como pendiente en el [progreso del frontend](PROGRESO_FRONTEND.md).

Se centraron los encabezados del carrito y se ajustó la distribución de los importes en ambos diálogos de pago. Maven compiló con Java 17. Pendiente revisar la interfaz desde Main.

Se rediseñó el listado de Categorías en `PanelInicioCliente.java`, con seis tarjetas por página y navegación al catálogo filtrado. Maven compiló con Java 17. Los pasos pendientes desde Main figuran en el [registro del frontend](PROGRESO_FRONTEND.md).

Se corrigió en `PanelCarrito.java` el cálculo de altura de los nombres de producto al redimensionar. Compiló con Java 17. Queda pendiente repetir el caso de la captura desde Main.

Se adaptó Mi perfil de Cliente a ambos temas en `PanelPerfilCliente.java`, con apoyo de `FormularioPersona.java` y `VentanaClienteOnline.java`. Maven compiló con Java 17. El [registro del frontend](PROGRESO_FRONTEND.md) detalla la revisión pendiente desde Main.

Se unificó la presentación de cambio y recuperación de contraseña de Cliente y Empleado y se localizaron las confirmaciones Swing. Maven compiló con Java 17. La comprobación desde Main queda pendiente según el [registro del frontend](PROGRESO_FRONTEND.md).

Se rediseñaron los dos pasos de Crear cuenta y se agregó la ficha precargada de solo lectura para las cédulas registradas elegibles. Maven compiló con Java 17. La [revisión desde Main](PROGRESO_FRONTEND.md) queda pendiente.

Se ajustó la alineación del registro y se redondeó el campo de teléfonos. Maven compiló con Java 17. Pendiente revisar los dos pasos desde Main.

Se actualizó Mis compras y la factura PDF común de pedidos y ventas presenciales. Se revisaron cuatro páginas PDF generadas con datos ficticios y Maven compiló con Java 17. Los archivos afectados y la validación de interfaz pendiente están en el [registro del frontend](PROGRESO_FRONTEND.md).

Se ajustó la altura del historial y se simplificaron el estado del pedido y el pie de factura según la revisión del usuario. Maven compiló con Java 17 y se comprobaron dos PDF ficticios. Queda pendiente la comprobación visual del historial desde Main.

Se ajustó el tamaño inicial de Cliente y su ficha adaptable, se unificaron los títulos principales y se aplicaron los retoques de Inicio, Carrito y Perfil. Compiló con Java 17. Se comprobaron en memoria el ajuste y el desplazamiento de la ficha. Los pasos pendientes están en el [registro del frontend](PROGRESO_FRONTEND.md).

Se restauró el tamaño original del nombre de producto en la ficha. Compiló con Java 17 y se comprobó su ajuste en memoria.

El listado de Categorías ajusta sus columnas al ancho de la vista. Compiló con Java 17 y se comprobaron tres anchos y la conservación de la página en memoria.

Se unificó la fuente de las ventanas emergentes Swing. Compiló con Java 17 y se comprobó Inter en los controles del aviso y del selector de archivos.

Se corrigió el fondo sobrante de las vistas desplazables de Cliente. Compiló con Java 17 y se verificó en memoria el fondo de Catálogo en ambos temas.

**7 de diciembre de 2026.** El usuario dio por terminado el frontend de Cliente y confirmó que seguirá con Empleado. El [registro del frontend](PROGRESO_FRONTEND.md) recoge el cierre y el flujo acordado.

**Módulo 12 · 7 de diciembre de 2026.** Se implementó el Resumen de Empleado con encabezado y menú por rol, filtros de navegación e historial de Compras. El usuario autorizó la consulta de solo lectura en `EstadisticasDAO` para contar las unidades vendidas sin el límite del ranking. Maven compiló con Java 17. No se requiere ejecutar scripts SQL. La comprobación desde `bitybyte.Main` y los archivos afectados están en el [registro del frontend](PROGRESO_FRONTEND.md). La siguiente sección de Empleado se inicia cuando el usuario la indique.

Se ajustó el selector y los colores del gráfico de ventas, se rotularon los porcentajes del inventario y se incorporó el cambio de tema en el menú de perfil de Empleado. Compiló con Java 17. Pendiente de revisión visual desde Main.

**Módulo 12 · Gestión de Inventario.** Se rediseñó la tabla y se trasladó la edición de productos a una vista interna. La eliminación de imagen se guarda como ruta vacía en la columna existente. El [registro del frontend](PROGRESO_FRONTEND.md) recoge los archivos y la validación pendiente desde Main. Maven compiló con Java 17. No se requiere ejecutar SQL. La siguiente sección queda pendiente de indicación del usuario.

Se excluyeron los productos pendientes del listado y del filtro de Inventario en `PanelInventario.java`. Las ofertas del proveedor conservan el acceso a esos productos. Sin cambios de base de datos.

**Módulo 12 · Gestión de Categorías.** El listado adaptable y el diálogo de tamaño fijo reutilizan el estilo de Inventario. Maven compiló con Java 17. La revisión desde Main está en el [registro del frontend](PROGRESO_FRONTEND.md). No se requiere ejecutar SQL. La siguiente sección se inicia cuando el usuario la indique.

Se alinearon los controles de actualización en Categorías y Compras, se ajustó la columna de nombres de Categorías y se amplió «Editar Producto» en Inventario. Compiló con Java 17.

**Módulo 12 · Gestión de Marcas.** Marcas comparte el diseño de Categorías en `PanelClasificaciones.java`. `VentanaEmpleado.java` aplica el cambio de tema a ambos listados. Maven compiló con Java 17. Queda revisar desde Main la búsqueda, el filtro y el cuadro fijo de alta y edición. No se requiere SQL.

**Módulo 12 · Gestión de Proveedores.** El listado adaptable, la comparación de ofertas y los formularios de proveedores y abastecimiento siguen el diseño de Empleado. Las compras se abren desde «Realizar Compra» y se consultan en «Historial de Compras». Maven compiló con Java 17. No se requiere ejecutar SQL. El [registro del frontend](PROGRESO_FRONTEND.md) documenta las decisiones y la comprobación desde Main. La siguiente sección queda pendiente de indicación del usuario.

«Realizar Compra» integra proveedor, productos, cantidades, líneas y totales en una ventana redimensionable. Proveedores permite editar las fichas pendientes y revisa ese estado al guardar. Maven compiló con Java 17. Pendiente de comprobar desde Main según el [registro del frontend](PROGRESO_FRONTEND.md).

Durante la pausa de Empleado, el catálogo de Cliente pasó a diez filas por página. Compiló con Java 17. Pendiente comprobar desde Main el desplazamiento y la paginación al redimensionar.

`PanelRegistroProducto.java` ajusta el ancho de «Registrar Producto» a su texto y coloca las acciones en una fila propia. Maven compiló con Java 17. Pendiente revisar el botón con el diálogo a su ancho mínimo. Sin cambios de SQL.

**Módulo 12 · 8 de diciembre de 2026 · Historial de Compras.** `PanelCompras.java` adapta listado y detalle al estilo empresarial. `SelectorFecha.java` incorpora el calendario emergente reutilizable para los filtros del listado en ambos temas. Maven compiló con Java 17 sin cambios de SQL, DAO ni dependencias. Las comprobaciones pendientes desde Main están en el [registro del frontend](PROGRESO_FRONTEND.md). La siguiente sección queda pendiente de indicación del usuario.

**Módulo 12 · Ajustes de Historial de Compras e Inventario.** El historial aplica sus filtros desde los controles y el detalle muestra código y nombre del empleado. Inventario ofrece «Descontinuar» con confirmación, reutilizando el guardado de la ficha y sus controles de permisos. Maven verificó la compilación con Java 17. La validación visual y funcional queda pendiente desde Main. No se requiere ejecutar SQL.

El listado y el detalle de Historial de Compras conservan el recorte redondeado al repintar y desplazarse. Maven verificó la compilación con Java 17. Queda comprobar visualmente las dos tablas desde Main.

Historial de Compras calcula los totales en segundo plano y reemplaza las filas con una sola notificación Swing. Se difiere el filtrado si el panel está oculto. Maven verificó Java 17. Queda pendiente reproducir y medir la navegación desde Main. Sin cambios en DAO ni SQL.

**Módulo 12 · 8 de diciembre de 2026 · Pedidos y Empleados.** Se adaptaron listados y diálogos en ambos temas con un estilo compartido. Se mantuvieron las consultas, validaciones, permisos y flujos de guardado existentes. Maven verificó Java 17. Las comprobaciones desde Main y el orden pendiente están en el [registro del frontend](PROGRESO_FRONTEND.md). No se requiere ejecutar SQL.

Se corrigió el recorte de la fila de acciones en Pedidos y se retiraron los cuadros emergentes de celdas y avisos en Pedidos, Empleados e Historial de Compras. Maven verificó Java 17. Queda comprobar visualmente desde Main.

Se reordenaron Empleados y Pedidos en el menú lateral. Los rótulos visibles son ahora «Pedidos en Línea» y «Movimientos Financieros». Maven compiló con Java 17. Queda comprobar la lectura del rótulo largo a ancho mínimo.

Se ajustó el espacio de las filas de botones de Empleado al reducir la ventana y se actualizó el título a «Gestión de Pedidos en Línea». Maven verificó Java 17. Queda revisar visualmente desde Main con la ventana al tamaño mínimo.

Se unificaron las alturas de filtros y acciones de los listados de Empleado, con Proveedores como excepción. Inventario muestra su conteo debajo de la tabla y Pedidos conserva Technoma en el título. Maven verificó Java 17. La comprobación visual queda pendiente desde Main.

**Módulo 12 · Ventas y Pedidos.** El listado y el detalle de Empleado incorporan ventas locales, con filtro por tipo y facturas para ambas modalidades. Se reutilizaron los permisos comerciales y las comprobaciones existentes del cambio de estado de pedidos. Maven verificó Java 17. Las pruebas desde Main quedan pendientes y se detallan en el registro del frontend. No se requiere ejecutar SQL.

**Módulo 12 · Tasas de IVA.** Se adaptaron el historial, el formulario con calendario y su confirmación al estilo de Empleado en ambos temas. Las validaciones y operaciones existentes se conservan. Maven verificó Java 17. La comprobación desde Main está en el registro del frontend. No se requieren scripts de base de datos.

En Tasas de IVA el encabezado de la columna ahora es «Fin». Se conserva la vigencia inclusiva.

**Módulo 12 · 9 de diciembre de 2026 · Clientes.** Se implementaron la búsqueda exacta por cédula, el listado y detalle de proporción fija, la navegación a «Ventas y Pedidos» filtrada por cliente y el acceso autorizado a «Nueva Venta» desde el menú. Se adaptaron los formularios de alta y venta. Tasas de IVA muestra «Fecha actual». Maven verificó Java 17. Las comprobaciones pendientes desde Main figuran en el registro del frontend. No se requieren cambios de SQL.

Nueva Venta separa el selector de cantidad del botón de agregar y comparte los botones de método de pago con el flujo de Cliente. La venta presencial muestra sus opciones en una fila y conserva su selección al actualizar cuando el método sigue disponible. Maven verificó Java 17. Queda revisar visualmente desde Main.

Se alinearon los importes y botones de Nueva Venta y se corrigió la aplicación de `borderColor` al campo interno del selector numérico. Maven verificó Java 17. La comprobación visual y de la consola queda pendiente desde Main.

Se retiró el aviso «Línea actualizada» de Nueva Venta.

El detalle de Cliente usa un fondo gris en ambos temas.

## 9 de diciembre de 2026 · Alta de empleados y excepciones de negocio

La cédula del acceso a Nueva Venta acepta hasta diez dígitos. El alta de empleados presenta un código `EMP` automático de solo lectura y controles para mostrar u ocultar las dos contraseñas. El código se recalcula dentro de la transacción para altas concurrentes. Compiló con Java 17.

Se integraron seis excepciones no comprobadas en autorizaciones, duplicados, ventas, pedidos y compras, conservando las capturas Swing y el rollback. Maven verificó los 110 archivos Java y generó el JAR. No existen pruebas Java en el proyecto. Quedan pendientes las comprobaciones desde Main detalladas en el [informe de excepciones](EXCEPCIONES_PERSONALIZADAS.md). No se requieren scripts SQL. Los dos módulos de interfaz pendientes quedan para el siguiente turno autorizado.

## 9 de diciembre de 2026 · Movimientos Financieros y ajustes de navegación

`PanelFinanzas`, `SelectorFecha`, `TarjetaEstadistica` y `VentanaEmpleado` integran el diseño de Movimientos Financieros con filtros de fecha y tipo, tarjetas y tabla redondeadas. Se conservan las consultas, los permisos y el acceso desde Resumen con el período de ventas indicado. «Limpiar» vuelve al intervalo del mes actual y a todos los movimientos.

`PanelInicioCliente` pagina Categorías cada diez filas según el ancho disponible y ajusta los nombres a varias líneas. `PanelInventario`, `PanelComparacionOfertas` y `PanelCatalogo` limitan el ancho de los selectores. `BarraSuperior` usa la misma acción de cierre de sesión que el menú lateral.

Maven verificó los 110 archivos Java con Java 17 y generó el JAR. La comprobación desde Main se detalla en el [registro del frontend](PROGRESO_FRONTEND.md). No se requiere ejecutar SQL. Estadísticas queda como siguiente módulo de interfaz.

## 9 de diciembre de 2026 · Estadísticas Comerciales y Financieras

`PanelEstadisticas`, `EstiloGestionEmpleado` y `VentanaEmpleado` integran los tres reportes existentes al diseño empresarial en ambos temas. Se incorporaron las pestañas con subrayado celeste, las tablas redondeadas y un modelo que actualiza cada reporte en bloque y conserva la ordenación por tipo de dato.

`FiltroPeriodoEmpleado` comparte los calendarios de Estadísticas y `PanelFinanzas`. Los controles de Finanzas ocupan el ancho disponible con separaciones constantes. «Limpiar» selecciona el primer día del mes en «Desde», deja «Hasta» vacío y consulta sin límite superior. El acceso desde Resumen conserva su período específico.

Maven verificó los 111 archivos Java con Java 17 y generó el JAR. Queda la comprobación visual y funcional desde Main descrita en el [registro del frontend](PROGRESO_FRONTEND.md). No se requiere ejecutar SQL. Con este cambio quedan implementados los módulos de interfaz de Empleado solicitados, pendientes de revisión desde Main.

## 9 de diciembre de 2026 · Ajustes finales de listados, detalle e historial

`PanelEmpleados` combina la búsqueda con el filtro de estado. `PanelInventario` distribuye el ancho disponible entre la búsqueda y los selectores. En el detalle del catálogo de Cliente, `PanelDetalleProducto` escala la fotografía y el texto al ampliar la ventana y ajusta los nombres largos a varias líneas.

`CompraDAO` consulta juntas las compras del historial y verifica el permiso una vez por consulta. `PanelCompras` reutiliza esa consulta y su listado de proveedores. `PanelResumenEmpleado` solicita únicamente las compras de su período semanal. Se preservan los detalles y los totales históricos.

Maven verificó los 111 archivos Java con Java 17. La revisión final desde Main incluye anchos y alturas distintos, el filtro de estado, la apertura del historial con varios proveedores y la coincidencia de totales. La duración real queda pendiente de medir con la base local. No se requiere ejecutar SQL.

El detalle de producto de Cliente calcula el ancho de la ficha a partir del contenedor y reserva el ancho de la barra vertical en ese cálculo. `PanelDetalleProducto` mide y dibuja las mismas líneas para el nombre y la marca. Maven verificó Java 17. Queda confirmar desde Main que el título de «SteelSeries QcK Medium» permanece estable al dejar de redimensionar la ventana. No se requieren scripts SQL.

`SelectorImagenProducto` recuerda en las preferencias del usuario la carpeta de la última imagen elegida. Productos y categorías comparten esa preferencia, que se conserva entre ejecuciones. Si la carpeta deja de existir, se usa la ubicación predeterminada. Maven verificó Java 17. Queda elegir una imagen desde Main, reiniciar y comprobar la carpeta inicial al volver a abrir el selector. No se requieren scripts SQL.

`PanelDetalleProducto` divide el nombre, la marca y la descripción en líneas medidas con la tipografía que pinta Swing. La columna de datos ocupa el ancho disponible después de la foto y conserva una medida estable al alternar la barra vertical. La vista previa de la descripción muestra líneas completas y ofrece «Ver más» si hay contenido adicional. Maven verificó con Java 17. Distintos anchos, los títulos largos y la descripción completa quedan por comprobar desde Main. No se requieren scripts SQL.

## 9 de diciembre de 2026 · Optimización de imágenes

El catálogo, Categorías y las pantallas de proveedores decodificaban las imágenes de todos los resultados antes de mostrarlos. También se detectó la lectura de imágenes en el hilo de Swing al abrir la vista previa de edición, preparar los iconos de pago y crear las barras de navegación. Se conservó el trabajo en segundo plano que ya hacían el carrito, el detalle y la generación de PDF. El PDF sigue usando los recursos de marca previstos para impresión.

`CargadorImagenes` comparte imágenes por ruta y dimensiones. Expulsa las entradas menos recientemente utilizadas para mantener un máximo de 512 entradas y 24 MiB estimados de píxeles. La lectura de archivos locales compara identidad, tamaño y fecha de modificación. Una sustitución en la aplicación usa la ruta única que ya generaba la importación y una retirada válida invalida sus miniaturas. Hay un máximo de tres lecturas con decodificación concurrentes, con deduplicación para solicitudes simultáneas de una variante. `ImageReader` lee una resolución intermedia y Java 2D ajusta el tamaño manteniendo proporción y transparencia. La importación sigue guardando los bytes originales de JPG, JPEG y PNG. Se conservan las rutas de recursos y el acceso desde IntelliJ y desde el JAR.

`MiniaturasVisibles` solicita una tarjeta visible por rejilla a la vez y libera las referencias de las que salen de vista. La actualización ocurre en el EDT y comprueba que la tarjeta siga registrada y visible. Se aplicó a `PanelCatalogo`, `TarjetaProducto`, `PanelInicioCliente` y `RejillaProductosOfrecidos`. `PanelComparacionOfertas`, `DialogoCompra` y `DialogoOfertas` entregan productos a la rejilla sin leer sus imágenes de antemano. `SelectorImagenProducto`, `PanelDetalleProducto` y `OpcionPago` solicitan sus vistas previas en segundo plano. `Main`, `PanelMarcaAcceso`, `BarraSuperior` y `BarraTienda` comparten los recursos de marca reducidos, precargados antes de construir la interfaz. El carrito conserva su carga en segundo plano y reutiliza la caché para miniaturas de 46 × 51.

`mvn -o -B -ntp verify` compiló 112 archivos Java con JDK 17. Se comprobó la presencia de las clases de imágenes y de 73 archivos de `imagenes/` en el JAR. El objetivo opcional `clean` en modo sin red se detuvo por dos dependencias del plugin ausentes en la caché Maven. Queda comprobar desde Main la carga al desplazarse y filtrar, la ausencia de fotos cruzadas al cambiar de página o tema, y la importación y sustitución de JPG y PNG, incluida una foto de 1920 × 1920. No se midió RAM ni tiempo de respuesta con SQL Server. No se requieren scripts SQL.

## 9 de diciembre de 2026 · Scripts de base de datos de Fase 4

- `base_datos/Fase4_BD_Grupo5_DDL.sql` parte del archivo local de Fase 3. La comparación contra SQL Server 17 confirmó 25 tablas, 103 columnas, 25 claves primarias, 11 restricciones `UNIQUE`, 31 claves foráneas, 20 `CHECK` y 12 valores predeterminados. Coinciden los nombres y columnas de las claves, las referencias y la nulabilidad. El DDL explicita la intercalación `Modern_Spanish_CI_AS`. Las expresiones de `CHECK` y `DEFAULT` se conservaron de Fase 3, pues el acceso de lectura todavía devolvía `VIEW DEFINITION = 0`.
- `base_datos/Fase4_BD_Grupo5_DML.sql` exporta las 1.509 filas de las 25 tablas, con `INSERT ... VALUES` y los identificadores originales. Los valores de contraseña presentes en el origen tienen formato Argon2id. Se conservan rutas de imagen y valores históricos. Hay 22 tablas con al menos 30 filas. Las otras contienen 5 roles, 6 métodos de pago y 1 tasa de IVA, pendientes de excepción docente si el mínimo se aplica a los catálogos.
- ScriptDom analizó ambos archivos. En los datos exportados se comprobaron las 36 claves primarias y únicas y las 31 relaciones foráneas, incluido el orden de inserción. En origen, los 73 pagos coinciden con sus líneas e IVA. Los dos Kingston Fury actuales cuadran con sus movimientos. Los productos 144 a 151 tienen stock que difiere de compras menos ventas no canceladas. El DML conserva esos valores y la conciliación queda pendiente. Las categorías sin ruta y los productos con la ruta provisional `imagenes/sin-imagen.png` conservan su tratamiento actual.
- La base existente se consultó exclusivamente en modo de lectura. Queda probar DDL y DML en una instancia o base de prueba separada y revisar las expresiones `CHECK` y `DEFAULT` cuando la cuenta pueda verlas. La actualización de Consulta 3 y las consultas finales quedan fuera de estos dos archivos.

## 10 de diciembre de 2026 · Actualización de imágenes en los scripts de Fase 4

- Se compararon las 1.509 filas de las 25 tablas con SQL Server usando la cuenta de lectura. El DML cambia 36 rutas de productos y 13 de categorías. Sus 109 rutas de imagen corresponden a archivos existentes en los recursos del proyecto. El formato y los identificadores se conservaron.
- El DDL conserva la versión anterior tras cotejar las 25 tablas, 103 columnas, 67 claves, 20 restricciones CHECK y 12 valores predeterminados. La cuenta de lectura sigue sin mostrar las expresiones CHECK y DEFAULT. ScriptDom analizó ambos archivos sin errores.
- No se ejecutaron los scripts contra la base ni se compiló Java. El DML queda listo para su comprobación en una base separada junto con el DDL.
