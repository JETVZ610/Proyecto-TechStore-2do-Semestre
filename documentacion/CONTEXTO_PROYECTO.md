> **Nota de transferencia (1 de diciembre de 2026):** el texto siguiente se conserva íntegro como contexto histórico original del usuario. Para estado actual y forma de trabajo prevalecen AGENTS.md, PROGRESO_FASE4.md y PLAN_FASE4.md. La revisión preliminar ya es suficiente; autenticación por correo y Argon2id fue implementada; siguiente tarea: roles y permisos. No repetir auditorías ni crear pruebas temporales.

# CONTEXTO COMPLETO DEL PROYECTO INTEGRADOR — BIT&BYTE — FASE 4

## 1. Contexto general

Estoy desarrollando un Proyecto Integrador de segundo semestre de la carrera de Ingeniería en Sistemas de Información de la Universidad Internacional del Ecuador (UIDE).

El proyecto corresponde al Grupo 5, integrado por Choez Paco, Estévez José y Vilca Cristian, paralelo A.

Nuestro escenario es una tienda de productos tecnológicos denominada “Bit&Byte”. El proyecto integra los conocimientos de diferentes asignaturas, aunque en este chat trabajaremos principalmente en:

- Programación Estructurada y Funcional.
- Estructura, Modelado y Almacenamiento de Bases de Datos.

Ya hemos completado las fases anteriores y entregado la Fase 3. Ahora comenzaremos la Fase 4, correspondiente al desarrollo definitivo, validación integral, documentación técnica y preparación de los entregables finales.

Este chat debe funcionar como una continuación directa del trabajo desarrollado en una conversación anterior. No quiero comenzar el proyecto desde cero ni reconstruir componentes que ya funcionan correctamente.

Te proporcionaré los archivos actuales para que puedas analizar el contexto completo, las reglas del programa, los modelos, los informes anteriores y el código fuente.

Tu función será acompañarme durante todo el desarrollo, ayudarme a programar, investigar tecnologías cuando sea necesario, detectar inconsistencias, revisar el cumplimiento de las reglas y preparar los entregables finales.

## 2. Escenario y alcance del proyecto

Bit&Byte representa una tienda de productos tecnológicos que administra sus productos, proveedores, compras de abastecimiento, clientes, empleados, ventas presenciales, pedidos online simulados, pagos, facturas, inventario y procesos financieros.

La aplicación se desarrolla utilizando Java Swing y SQL Server, mediante JDBC.

Es fundamental comprender que el sistema constituye una prueba de concepto académica local.

Durante la evaluación de la Fase 2, el docente cuestionó cómo accedería un cliente online a una aplicación de escritorio desde un lugar diferente de la tienda.

Como respuesta, en la Fase 3 aclaramos expresamente que:

- El cliente online y los empleados utilizan sesiones diferenciadas dentro de la misma aplicación de escritorio.
- La modalidad online representa una simulación académica del proceso comercial.
- El cliente no accede realmente desde su domicilio mediante Internet.
- No se implementará una aplicación web ni móvil.
- No existe una arquitectura distribuida.
- No existe una conexión remota entre las computadoras de los integrantes.
- Cada integrante dispone de una instancia local e independiente de SQL Server.
- Los pagos son simulados.
- No existe integración con bancos, pasarelas de pago ni servicios de facturación electrónica.
- No se pretende construir una plataforma real de comercio electrónico.

Este alcance debe conservarse durante toda la Fase 4.

No elimines la modalidad de cliente online ni propongas sustituir Java Swing por tecnologías web, JavaFX u otras plataformas.

## 3. Tecnologías actuales

El proyecto utiliza:

- Java 17.
- IntelliJ IDEA.
- Apache Maven.
- Java Swing.
- FlatLaf.
- Microsoft SQL Server.
- SQL Server Management Studio (SSMS).
- JDBC mediante el controlador de Microsoft.
- Programación orientada a objetos.
- Patrón DAO (Data Access Object).
- CardLayout para la navegación entre paneles.
- SwingWorker para determinadas operaciones que requieren procesamiento fuera del hilo principal de la interfaz gráfica.

El proyecto se organiza mediante Maven y dispone de un archivo pom.xml que administra las dependencias.

En la Fase 3 se utilizó Microsoft JDBC Driver 13.6.0.jre11. Verifica la versión real en el pom.xml que te proporcionaré.

La base de datos se denomina TiendaTecnologicaByB.

La conexión se centraliza mediante la clase Conexion y utiliza:

- Servidor localhost.
- Puerto 1433.
- Usuario tiendatech.
- Variable de entorno DB_PASSWORD para la contraseña.
- Cifrado habilitado.
- Validación del certificado omitida exclusivamente por tratarse de un entorno académico local.

No incorpores contraseñas reales directamente al código fuente ni a archivos que se compartirán con otras personas.

Cada integrante puede configurar sus propias credenciales locales.

## 4. Estado actual del proyecto

Al finalizar la Fase 3, el proyecto disponía de 60 archivos Java, distribuidos de la siguiente manera:

| Paquete | Archivos Java | Responsabilidad |
|---|---:|---|
| bitybyte | 1 | Clase Main y punto de entrada. |
| bitybyte.modelo.personas | 7 | Personas, clientes, empleados, roles, ciudades y direcciones. |
| bitybyte.modelo.inventario | 3 | Productos, categorías y marcas. |
| bitybyte.modelo.compras | 4 | Proveedores, suministros, compras y detalles. |
| bitybyte.modelo.ventas | 10 | Carritos, ventas, pedidos, pagos, facturas e IVA. |
| bitybyte.enums | 4 | Estados y operaciones. |
| bitybyte.interfaces | 2 | Contratos de comportamiento. |
| bitybyte.database | 1 | Conexión con SQL Server. |
| bitybyte.DAO | 12 | Persistencia de información. |
| bitybyte.sesion | 1 | Gestión de sesiones. |
| bitybyte.utilidades | 2 | Apariencia gráfica y carga de imágenes. |
| bitybyte.vista | 3 | Ventanas principales. |
| bitybyte.vista.componentes | 4 | Componentes gráficos reutilizables. |
| bitybyte.vista.paneles | 6 | Paneles de funcionalidades. |
| Total | 60 | Código fuente de la Fase 3. |

Estas cantidades corresponden a la última entrega de la Fase 3. Verifícalas con el ZIP real antes de utilizarlas como información definitiva.

La base de datos cuenta con 25 tablas según la revisión anterior. Debes comprobarlo mediante el DDL proporcionado.

## 5. Modelo orientado a objetos existente

Las principales decisiones de diseño que deben conservarse son las siguientes:

- Los atributos del modelo se encuentran encapsulados.
- Producto protege sus existencias mediante métodos como aumentarStock() y reducirStock().
- No se debe permitir modificar arbitrariamente el stock desde la interfaz.
- Cliente y Empleado se relacionan con Persona mediante composición, no mediante herencia.
- ClienteOnline hereda de Cliente.
- Venta es una clase abstracta.
- Pedido y VentaLocal heredan de Venta.
- Las subclases implementan de manera específica confirmar(Pago pago, Factura factura).
- Factura utiliza una referencia de tipo Venta para trabajar con ambas modalidades de venta.
- Autenticable establece comportamientos relacionados con las credenciales.
- Desactivable establece comportamientos relacionados con la gestión del estado de las entidades.
- Carrito, Compra y Venta mantienen colecciones de sus respectivos detalles.
- Suministro representa la asociación entre Producto y Proveedor, incluyendo el precio de compra ofrecido.
- Se utilizan enumeraciones para los estados de productos, pedidos, pagos y operaciones de empleados.

Debes comprobar la correspondencia exacta entre las clases, atributos, métodos, enumeraciones e interfaces del ZIP y el diagrama UML.

Si es necesario modificar el modelo, explica primero la razón y registra el cambio para actualizar posteriormente el UML y los documentos.

No confundas un método existente en una clase del modelo con una funcionalidad que realmente se encuentra integrada con la interfaz y SQL Server.

## 6. DAO existentes

Durante la Fase 3 implementamos las siguientes doce clases DAO:

| Clase | Responsabilidad general |
|---|---|
| CiudadDAO | Consulta, registro y actualización de ciudades. |
| CategoriaDAO | Consulta, registro, actualización y gestión de estados. |
| MarcaDAO | Consulta, registro, actualización y gestión de estados. |
| ProveedorDAO | Consulta, registro, actualización y gestión de proveedores. |
| ProductoDAO | Consulta y registro de productos, gestión de datos comerciales y estados. |
| SuministroDAO | Gestión de las asociaciones entre productos y proveedores. |
| PersonaDAO | Registro, búsqueda y actualización de información personal. |
| RolEmpleadoDAO | Consulta de roles. |
| EmpleadoDAO | Registro, autenticación, consulta y gestión de empleados. |
| ClienteDAO | Registro y consulta de clientes. |
| CarritoDAO | Consulta, incorporación, modificación, retirada y vaciado de productos. |
| ClienteOnlineDAO | Registro, autenticación y gestión de cuentas online. |

Debes revisar los métodos reales antes de reutilizarlos, modificarlos o afirmar que una operación está completamente implementada.

Todavía quedan pendientes las operaciones de persistencia relacionadas con compras, ventas, pedidos, pagos, facturas, métodos de pago, tasas de IVA y otras funcionalidades necesarias según el modelo existente.

No todos los métodos de los DAO actuales están conectados con las interfaces gráficas.

La creación de nuevos DAO deberá realizarse progresivamente conforme se implementen los módulos que los necesitan.

También podemos evaluar la incorporación de un paquete de servicios para centralizar operaciones comerciales que involucren múltiples DAO, validaciones y transacciones.

No impongas una arquitectura excesivamente compleja ni reconstruyas todo el proyecto. Debemos mantener una estructura apropiada para un proyecto universitario desarrollado por estudiantes de segundo semestre.

## 7. Funcionalidades implementadas en la Fase 3

### 7.1. Autenticación

La ventana VentanaLogin permite seleccionar entre Cliente online y Empleado.

Actualmente se utiliza cédula y contraseña.

Las credenciales se verifican mediante ClienteOnlineDAO y EmpleadoDAO.

El sistema comprueba que la cuenta se encuentre activa.

La clase Sesion conserva los datos necesarios del usuario autenticado, entre ellos su identificador, nombre, tipo de acceso y, según corresponda, su carrito o rol.

La sesión no conserva la contraseña.

Actualmente se encuentran habilitadas las interfaces correspondientes al cliente online y al Empleado Admin.

Cuando un empleado de otro rol inicia sesión, se presenta un mensaje indicando que su módulo estará disponible durante la Fase 4.

### 7.2. Cliente online

La ventana VentanaClienteOnline y sus paneles permiten:

- Consultar el catálogo.
- Buscar productos por nombre o marca.
- Filtrar por categoría.
- Consultar detalles individuales.
- Visualizar precios de venta y existencias.
- Seleccionar cantidades.
- Agregar productos al carrito.
- Consultar el carrito persistente.
- Modificar cantidades.
- Retirar productos individualmente.
- Vaciar el carrito.
- Calcular subtotales utilizando el precio vigente.
- Rechazar cantidades superiores a las existencias disponibles.

Si se agrega un producto que ya existe en el carrito, se incrementa su cantidad en la misma línea, respetando las existencias disponibles.

Agregar productos al carrito no representa una compra confirmada, no reserva stock y no disminuye las existencias.

Los subtotales actuales se presentan sin IVA.

Todavía no se encuentra implementado el proceso completo de confirmación de compra, pago, generación de pedidos ni facturación.

### 7.3. Administrador

Actualmente, VentanaEmpleado dispone de:

- Resumen de inventario.
- Consulta general de productos.
- Búsqueda y filtros.
- Consulta del detalle administrativo.
- Registro de productos ofrecidos.

El resumen presenta:

- Total de productos.
- Productos activos.
- Productos pendientes.
- Productos descontinuados.
- Productos agotados.
- Productos con stock bajo.
- Productos que requieren reabastecimiento.

Un producto activo requiere reabastecimiento cuando sus existencias son inferiores o iguales al stock mínimo establecido, conforme a las reglas del programa.

La interfaz administrativa permite consultar productos independientemente de su estado, mientras que el catálogo comercial únicamente presenta aquellos que cumplen las condiciones necesarias para comercializarse.

### 7.4. Registro de productos ofrecidos

El formulario PanelRegistroProducto permite registrar un nuevo producto, seleccionando su nombre, categoría, marca, descripción, referencia de imagen y uno o varios proveedores con sus respectivos precios de compra ofrecidos.

Se comprueba:

- Que los campos obligatorios estén completos.
- Que las longitudes sean válidas.
- Que los precios ofrecidos sean positivos.
- Que exista al menos un proveedor asociado.
- Que no se repita el mismo proveedor dentro del formulario.
- Que los proveedores correspondientes cumplan las condiciones requeridas.

ProductoDAO realiza el registro del producto y sus suministros dentro de una transacción.

El producto se registra inicialmente:

- En estado Pendiente.
- Con stock igual a cero.
- Sin precio de venta establecido.
- Sin stock mínimo establecido.
- Con las correspondientes asociaciones en SUMINISTRA.

El producto pendiente no aparece en el catálogo comercial.

Actualmente, el formulario se encuentra temporalmente dentro del módulo de Inventario. Esta ubicación deberá modificarse durante la Fase 4.

### 7.5. Interfaz existente

Se implementaron las ventanas:

- VentanaLogin.
- VentanaClienteOnline.
- VentanaEmpleado.

Existen componentes reutilizables como MenuLateral, BarraSuperior, TarjetaProducto y TarjetaEstadistica.

La clase Tema centraliza la apariencia gráfica.

La identidad visual utiliza principalmente azul oscuro, cian y magenta.

Existe una clase CargadorImagenes para gestionar referencias de imágenes.

En la Fase 3 decidimos no incorporar todavía las fotografías definitivas de los productos. Por esta razón, se presenta el texto “Sin imagen”.

## 8. Problemas y limitaciones identificados en la Fase 3

Durante el desarrollo se corrigieron algunos problemas, entre ellos:

- Un error de compilación provocado por invocar setHgap() sobre JPanel en lugar de configurar FlowLayout.
- Problemas de contraste de determinados botones.
- La navegación hacia el detalle de productos mediante cuadros de diálogo, que posteriormente se integró dentro de la ventana principal.
- La configuración de las credenciales de SQL Server mediante una variable de entorno.

También se identificaron aspectos pendientes:

- La descripción técnica no se visualiza adecuadamente en ciertas fichas del cliente.
- Algunos mensajes del carrito permanecen después de cambiar de vista o ejecutar nuevas operaciones.
- La distribución de determinados componentes puede mejorarse.
- Algunos errores de persistencia generan mensajes demasiado generales.
- Es necesario mejorar la prevención de productos duplicados.
- Las contraseñas de prueba todavía se almacenan en texto plano.
- Es necesario reforzar la comprobación de permisos fuera de la interfaz gráfica.

En cuanto a las pruebas, quedó pendiente documentar experimentalmente:

- Recuperación del carrito después de reiniciar la aplicación.
- Reversión mediante rollback cuando ocurre un fallo durante una transacción.
- Rechazo específico de cuentas inactivas.

Estas pruebas deben incorporarse a la validación final.

No debemos inventar resultados ni presentar como comprobada una funcionalidad que no hemos ejecutado.

## 9. Estrategia definitiva de trabajo para la Fase 4

Hemos decidido modificar el orden inicialmente planteado.

Nuestra prioridad será terminar Programación utilizando los datos de prueba actuales de SQL Server.

No queremos dedicar las primeras sesiones a generar cientos de registros definitivos de Base de Datos ni a perfeccionar la apariencia gráfica.

La estrategia será:

1. Revisar las reglas y la retroalimentación.
2. Realizar únicamente las correcciones estructurales indispensables.
3. Implementar todas las funcionalidades Java pendientes utilizando los datos de prueba actuales.
4. Realizar pruebas por cada módulo.
5. Completar y validar los procesos comerciales.
6. Perfeccionar exclusivamente la apariencia gráfica cuando todas las funcionalidades estén listas.
7. Preparar la carga inicial definitiva de la base de datos.
8. Completar los modelos, diccionario, normalización y consultas JOIN.
9. Validar la aplicación con la base definitiva creada desde cero.
10. Elaborar los informes finales.
11. Preparar los entregables y la defensa.

Si durante la programación se necesita modificar la estructura de SQL Server, deberemos modificar también el DDL oficial y registrar el cambio.

No debemos esperar hasta el final para resolver incompatibilidades estructurales.

Sin embargo, el DML masivo y definitivo, los modelos finales, las consultas finales y la documentación de Base de Datos se completarán después de terminar las funcionalidades.

Mantendremos separados los datos temporales de desarrollo de la carga inicial oficial.

La aplicación deberá funcionar correctamente tanto con los datos de prueba actuales como con los datos definitivos.

## 10. Reglas importantes sobre la interfaz gráfica

Esta es una decisión expresa que quiero que respetes durante todo el desarrollo.

La incorporación de nuevas bibliotecas gráficas de Swing y el perfeccionamiento visual general se realizarán al final.

Durante las primeras etapas:

- Conservaremos Swing y FlatLaf.
- Utilizaremos los componentes existentes.
- Crearemos interfaces funcionales para las nuevas operaciones.
- Mantendremos una distribución razonable y consistente.
- Corregiremos únicamente problemas visuales que impidan utilizar una funcionalidad.

No quiero dedicar tiempo prematuramente a animaciones, efectos, personalización avanzada, iconos, fotografías o rediseños completos.

Una vez que toda la aplicación funcione correctamente, evaluaremos bibliotecas adicionales compatibles con Swing y perfeccionaremos:

- Formularios.
- Tablas.
- Botones.
- Iconos.
- Menús.
- Tarjetas.
- Indicadores.
- Colores y tipografías.
- Imágenes de productos.
- Distribución de componentes.
- Adaptación a diferentes resoluciones.
- Mensajes y cuadros de diálogo.
- Pantallas vacías y estados de carga.

En esa etapa solo se deberá modificar la presentación visual, procurando no alterar los DAO, las consultas SQL, las transacciones ni las reglas del negocio.

Por esta razón, durante todo el desarrollo debemos separar adecuadamente la presentación de la lógica funcional.

Después del rediseño visual volveremos a ejecutar las pruebas para comprobar que ninguna operación haya dejado de funcionar.

## 11. Plan de implementación de Programación

### Etapa 1. Revisión inicial

Antes de escribir código:

- Analiza el último ZIP.
- Lee las reglas oficiales del programa.
- Revisa el informe de la Fase 3 de Programación.
- Revisa los informes y modelos de Base de Datos.
- Comprueba el UML.
- Revisa las retroalimentaciones disponibles.
- Identifica las incompatibilidades reales.
- Determina qué operaciones están terminadas y cuáles faltan.
- Identifica los cambios estructurales indispensables.
- Actualiza las reglas cuando corresponda, sin modificar arbitrariamente el escenario.

Debemos crear un registro de cambios con la observación, situación anterior, solución aplicada y archivos afectados.

No confundas las propuestas de mejora con requisitos obligatorios.

### Etapa 2. Autenticación y seguridad

Implementaremos la autenticación mediante correo electrónico y contraseña, reemplazando el acceso actual mediante cédula.

La cédula continuará utilizándose como identificador para las operaciones de búsqueda y registro correspondientes.

Según la revisión anterior, PERSONA ya contiene el correo electrónico y las tablas de empleados y clientes online disponen de campos que podrían almacenar hashes de contraseñas. Verifica estos detalles en el DDL real.

Deberemos:

- Modificar los DAO de autenticación.
- Adaptar VentanaLogin.
- Mantener la diferenciación entre Cliente online y Empleado.
- Comprobar cuentas activas.
- Proteger las contraseñas mediante hashing con salt.
- Seleccionar un algoritmo especializado, como Argon2id o BCrypt, después de investigar las alternativas compatibles con Java 17.
- Adaptar el registro y cambio de contraseñas.
- Preparar un mecanismo de recuperación simulada que respete las reglas del programa.
- Actualizar los datos de prueba para permitir el inicio de sesión con contraseñas protegidas.
- Mantener separadas las credenciales de empleado y cliente online cuando una misma Persona tenga ambas condiciones.
- Evitar almacenar contraseñas reales en el código o en registros de depuración.

No utilices SHA-256 directamente como mecanismo de almacenamiento de contraseñas.

La elección definitiva del algoritmo y su biblioteca todavía no se ha realizado.

### Etapa 3. Roles, permisos y navegación

El sistema contempla cinco roles de empleados:

- Ventas y Pedidos.
- Inventario y Compras.
- Personal.
- Finanzas.
- Empleado Admin.

Comprueba sus denominaciones exactas y permisos en las reglas y el DML.

Debemos habilitar los módulos correspondientes a cada rol.

No quiero cinco aplicaciones independientes. Debemos reutilizar VentanaEmpleado, sus componentes y los paneles comunes.

El menú lateral y las opciones disponibles deberán adaptarse al empleado autenticado.

Asimismo, las operaciones sensibles deberán comprobar los permisos correspondientes. No es suficiente ocultar botones o elementos del menú.

El administrador dispondrá de las funcionalidades autorizadas por las reglas, sin inventar permisos adicionales.

### Etapa 4. Inventario, categorías y marcas

Completaremos los módulos existentes mediante:

- Consulta general del inventario.
- Búsqueda y filtrado.
- Consulta detallada.
- Actualización de datos de productos.
- Gestión del precio de venta.
- Gestión del stock mínimo.
- Descontinuación de productos.
- Registro, consulta y actualización de categorías.
- Registro, consulta y actualización de marcas.
- Activación y desactivación según las reglas.
- Validaciones de asociaciones y restricciones.

No se permitirá modificar directamente el stock mediante un campo editable.

Las existencias únicamente se actualizarán como consecuencia de las operaciones comerciales autorizadas.

No se eliminarán físicamente entidades cuya información histórica deba conservarse.

### Etapa 5. Proveedores y suministros

Implementaremos un módulo completo de Proveedores.

Debe permitir:

- Registrar nuevos proveedores directamente desde la aplicación.
- Consultar y buscar proveedores existentes.
- Actualizar información.
- Activar y desactivar proveedores.
- Consultar los productos que ofrece cada proveedor.
- Asociar proveedores a productos existentes.
- Actualizar los precios de compra ofrecidos.
- Consultar y comparar ofertas de distintos proveedores.
- Iniciar compras de abastecimiento.

Hay dos decisiones de interfaz que ya fueron acordadas.

Primera decisión:

El formulario actual PanelRegistroProducto deberá trasladarse desde Inventario hacia Proveedores.

Se eliminará el botón temporal “Nuevo producto” del módulo de Inventario.

En Proveedores existirán dos botones generales:

- Registrar proveedor.
- Registrar producto ofrecido.

El botón “Registrar producto ofrecido” será independiente de cualquier proveedor específico.

No deberá preseleccionar obligatoriamente ningún proveedor, puesto que el producto puede registrarse con uno o varios proveedores seleccionados libremente.

Segunda decisión:

Cada proveedor activo deberá disponer de un botón individual “Comprar”.

Este botón permitirá comenzar una compra de abastecimiento correspondiente exclusivamente a ese proveedor.

Además, debemos prevenir registros duplicados de productos.

Cuando un nuevo proveedor ofrezca un producto que ya existe en el sistema, deberá reutilizarse el producto existente y crearse o actualizarse su asociación de suministro, en lugar de crear un producto duplicado.

Comprueba los criterios de identificación y las restricciones exactas en las reglas oficiales.

### Etapa 6. Compras de abastecimiento

Implementaremos el proceso completo de adquisición de productos desde proveedores.

El flujo general será:

1. Seleccionar un proveedor activo.
2. Consultar los productos suministrados por dicho proveedor.
3. Seleccionar los artículos.
4. Recuperar los precios de compra ofrecidos.
5. Establecer cantidades.
6. Comprobar las condiciones de los productos pendientes.
7. Establecer precio de venta y stock mínimo cuando corresponda a la primera compra.
8. Calcular subtotal, IVA y total conforme a las reglas.
9. Confirmar la operación.
10. Registrar la compra y sus detalles.
11. Actualizar automáticamente las existencias.
12. Activar los productos pendientes adquiridos por primera vez.

El registro inicial de un producto ofrecido no lo convierte automáticamente en un producto disponible para la venta.

Su primera compra confirmada deberá activar el producto, incrementar sus existencias y comprobar que cuenta con los valores comerciales necesarios.

Todas las modificaciones relacionadas deberán ejecutarse dentro de una misma transacción.

Si ocurre un error, se deberá realizar rollback para evitar compras incompletas, actualizaciones parciales de stock o registros inconsistentes.

Debemos comprobar el uso de una misma conexión JDBC para las operaciones de una transacción. No basta con llamar a varios DAO que abren y confirman conexiones independientes.

### Etapa 7. Clientes, empleados y gestión de cuentas

Implementaremos las funcionalidades restantes relacionadas con personas.

Para clientes:

- Búsqueda por los identificadores previstos.
- Registro de nuevos clientes.
- Reutilización de personas existentes.
- Actualización de información personal.
- Consulta del historial comercial.
- Registro de cuentas online.
- Gestión de direcciones de entrega.
- Activación, desactivación y gestión de credenciales conforme a las reglas.

Para empleados:

- Registro de empleados.
- Consulta y búsqueda.
- Actualización de información.
- Asignación y modificación de roles.
- Activación y desactivación.
- Gestión de credenciales.
- Restricciones correspondientes al administrador y al personal autorizado.

No debemos duplicar registros de PERSONA innecesariamente.

Debemos comprobar las restricciones exactas de cada operación, incluyendo aquellos casos donde una misma persona puede desempeñar diferentes funciones en el sistema.

### Etapa 8. Ventas presenciales

Implementaremos el proceso completo de venta local.

El flujo deberá contemplar:

- Identificar o registrar al cliente según corresponda.
- Seleccionar productos comercializables.
- Comprobar existencias.
- Establecer cantidades.
- Calcular subtotales.
- Recuperar la tasa de IVA correspondiente.
- Calcular el importe total.
- Seleccionar un método de pago permitido.
- Simular el pago.
- Confirmar la venta.
- Registrar la venta y sus detalles.
- Registrar el pago.
- Generar y almacenar la información de la factura.
- Reducir las existencias.

Utilizaremos las tablas y clases correspondientes a VENTA, VENTA_LOCAL, DETALLE_VENTA, PAGO y FACTURA, verificando su estructura real.

Los precios utilizados en la operación deberán conservarse históricamente.

La venta deberá ejecutarse mediante una transacción que garantice la coherencia de todos los registros.

No se permitirá confirmar una venta si los productos no disponen de existencias suficientes.

Para las operaciones monetarias debemos revisar la precisión y el redondeo, aprovechando BigDecimal cuando corresponda y manteniendo la coherencia con los tipos SQL.

No modifiques indiscriminadamente todos los tipos del modelo sin revisar las consecuencias.

### Etapa 9. Cliente online y pedidos

Ampliaremos las funcionalidades existentes del cliente online.

El catálogo y el carrito ya implementados se reutilizarán.

Debemos incorporar:

- Confirmación de la compra.
- Comprobación final de la disponibilidad.
- Selección y gestión de direcciones de entrega.
- Cálculo del IVA.
- Selección de métodos de pago permitidos.
- Simulación del pago.
- Creación del pedido.
- Registro de los detalles de venta.
- Registro del pago y la factura.
- Actualización de existencias.
- Vaciado del carrito cuando corresponda tras una operación satisfactoria.
- Consulta del historial de compras.
- Consulta de ventas presenciales asociadas al cliente.
- Seguimiento del estado del pedido.
- Cancelaciones permitidas.
- Reembolsos simulados.
- Restitución de existencias cuando corresponda.
- Repetición de compras anteriores.
- Consulta y descarga de facturas.
- Actualización del perfil.
- Gestión de credenciales.

La repetición de una compra deberá comprobar nuevamente los productos, precios vigentes y existencias disponibles.

No se deberán recuperar automáticamente precios históricos como si fueran precios actuales.

Los empleados autorizados podrán consultar y gestionar los estados de los pedidos.

Debemos revisar las transiciones exactas permitidas en las reglas y enumeraciones existentes. No inventes nuevos estados ni permitas transiciones inválidas.

La cancelación de pedidos deberá respetar las condiciones del programa, incluyendo sus efectos sobre el pago, el reembolso y las existencias.

Estas operaciones deberán ejecutarse de forma transaccional.

### Etapa 10. Finanzas, pagos, facturación e IVA

Completaremos los módulos relacionados con la información financiera.

Deberán contemplarse, según las reglas del programa:

- Consulta de compras de abastecimiento.
- Consulta de ventas presenciales.
- Consulta de pedidos.
- Consulta de pagos.
- Consulta de reembolsos.
- Consulta de ingresos y gastos.
- Estadísticas comerciales y financieras.
- Gestión de tasas de IVA.
- Control de períodos de vigencia.
- Conservación de los valores históricos.
- Gestión de métodos de pago conforme a su alcance autorizado.

No debemos confundir ingresos comerciales, gastos de abastecimiento, utilidad y otros resultados financieros. Sus cálculos deberán corresponder al significado establecido en las reglas.

### Etapa 11. Generación de facturas PDF

Esta es una mejora adicional acordada durante la Fase 3.

Queremos que el sistema permita generar y guardar en formato PDF las facturas correspondientes a:

- Ventas presenciales.
- Pedidos online simulados.

No se generarán facturas de clientes para las compras de abastecimiento realizadas a proveedores.

La factura está asociada a Venta y debe funcionar con ambas subclases.

El PDF deberá incluir los datos pertinentes:

- Identificación de la tienda.
- Identificador o número de factura.
- Fecha.
- Información del cliente.
- Modalidad de venta.
- Productos.
- Cantidades.
- Precios unitarios.
- Subtotales.
- IVA.
- Total.
- Información adicional correspondiente al modelo y las reglas.

Los datos deberán recuperarse de los registros históricos almacenados en SQL Server.

No se utilizarán los precios de venta actuales ni la tasa de IVA actual para reconstruir una factura de una operación antigua.

La biblioteca Java para generar PDF todavía no ha sido seleccionada.

La investigaremos cuando lleguemos a esta etapa.

Se deberá indicar que las facturas corresponden a una simulación académica, sin integración con sistemas externos de facturación electrónica.

### Etapa 12. Validación funcional antes del rediseño

Cuando todas las funcionalidades estén implementadas, realizaremos una revisión de los procesos completos.

El programa deberá poder ejecutar las operaciones comerciales y administrativas previstas sin depender de modificaciones manuales en SQL Server para completar tareas ordinarias.

Utilizaremos SQL Server Management Studio para verificar los resultados de las operaciones y realizar pruebas técnicas, no como sustituto de las funcionalidades que deberían existir en Java.

No consideraremos terminado el desarrollo funcional hasta haber comprobado las reglas principales, las transacciones, los permisos y los resultados de las operaciones.

### Etapa 13. Perfeccionamiento exclusivamente visual

Una vez terminada la lógica, evaluaremos bibliotecas gráficas adicionales compatibles con Swing y mejoraremos toda la interfaz.

Esta será una etapa independiente.

No deberán modificarse innecesariamente las clases del negocio, las consultas SQL, los DAO ni las operaciones transaccionales.

Incorporaremos las imágenes definitivas y los recursos gráficos necesarios.

Comprobaremos que las interfaces sean uniformes, comprensibles, legibles y funcionales.

Después repetiremos las pruebas para detectar posibles regresiones.

## 12. Desarrollo definitivo de Base de Datos

Cuando el desarrollo funcional esté estabilizado, completaremos la entrega de Base de Datos.

Esto no significa que ignoremos el DDL durante la programación. Cualquier modificación estructural necesaria deberá registrarse y mantenerse sincronizada desde el principio.

### 12.1. DDL definitivo

Revisaremos:

- Tablas.
- Columnas.
- Tipos de datos.
- Claves primarias.
- Claves foráneas.
- Restricciones NOT NULL.
- Restricciones UNIQUE.
- Restricciones CHECK.
- Valores predeterminados.
- Integridad referencial.
- Reglas que relacionan estados y valores comerciales.
- Correspondencia con Java.

El script deberá permitir crear la estructura definitiva desde cero.

No deberá depender de modificaciones manuales que no se encuentren documentadas.

### 12.2. DML definitivo

La instrucción del docente establece un mínimo de 30 filas coherentes en cada tabla.

No debemos generar los datos de forma arbitraria.

Los registros deberán guardar coherencia entre:

- Personas y clientes.
- Empleados y roles.
- Ciudades y direcciones.
- Productos, categorías y marcas.
- Proveedores y suministros.
- Compras y detalles.
- Ventas y detalles.
- Pedidos y ventas presenciales.
- Pagos y facturas.
- Tasas de IVA.
- Estados.
- Fechas.
- Precios.
- Cantidades.
- Existencias.

Debemos comprobar que los movimientos históricos y el stock inicial sean compatibles con las reglas del negocio.

Existen tablas de referencia cuyo contenido puede estar limitado por el escenario, como ROL_EMPLEADO, METODO_PAGO y TASA_IVA.

En la revisión anterior se identificaron cinco roles definidos, seis métodos de pago y cinco registros de IVA en la carga de prueba.

Debes verificar estas cantidades.

No inventaremos roles, métodos de pago o tasas de IVA incoherentes únicamente para alcanzar las 30 filas.

Consultaremos al docente sobre las posibles excepciones. No asumiremos que están autorizadas hasta contar con su confirmación.

También debemos considerar que las tablas relacionadas pueden requerir más de 30 registros. Por ejemplo, 30 pedidos y 30 ventas presenciales independientes requieren al menos 60 ventas.

Prepararemos los datos definitivos después de completar las funcionalidades, para evitar modificar repetidamente una carga masiva mientras cambia el sistema.

Los datos de prueba deberán ser ficticios o apropiados para un entorno académico.

No incorporaremos información personal innecesaria ni credenciales reales.

### 12.3. Consultas SQL

Debemos conservar y corregir las consultas de la Fase 3.

Asimismo, debemos implementar al menos tres consultas nuevas utilizando JOIN entre dos o más tablas.

Estas consultas deberán responder a necesidades de información establecidas en la Fase 1, no a preguntas arbitrarias.

Algunas posibilidades que revisaremos son:

- Productos y proveedores asociados.
- Historial de compras de abastecimiento.
- Historial comercial de clientes.
- Detalle de ventas y facturación.
- Pedidos y sus pagos.
- Información sobre existencias y reabastecimiento.
- Estadísticas comerciales.

Seleccionaremos las consultas definitivas después de revisar las necesidades originales y las retroalimentaciones.

Todas deberán devolver resultados coherentes con el DML final.

### 12.4. Pruebas de restricciones

Deberemos conservar y corregir las pruebas de restricciones realizadas en la Fase 3.

Estas pruebas deberán provocar errores por las razones esperadas.

Comprobaremos que:

- Los registros inválidos no se almacenen.
- Las transacciones de prueba no dejen modificaciones inconsistentes.
- Los errores esperados no impidan ejecutar las demás consultas.
- Los errores inesperados se diferencien claramente de aquellos provocados intencionalmente.

Podemos utilizar bloques TRY/CATCH y transacciones de prueba cuando corresponda.

### 12.5. Modelos y diccionario de datos

Una vez estabilizada la estructura, actualizaremos:

- Modelo conceptual.
- Modelo lógico.
- Diccionario de datos.
- Normalización hasta la tercera forma normal.
- Necesidades de información.
- Tabla de cambios respecto a las fases anteriores.

El archivo drawio deberá contener las páginas denominadas “Conceptual” y “Lógico”, con los modelos en su versión final y editable.

El diccionario de datos deberá coincidir exactamente con el DDL.

No debe haber diferencias en los nombres de tablas, columnas, tipos, restricciones o relaciones.

La documentación de la normalización deberá explicar las decisiones tomadas y no limitarse a afirmar que la base se encuentra en tercera forma normal.

### 12.6. Validación definitiva

Antes de entregar:

1. Respaldaremos cualquier información que sea necesario conservar.
2. Utilizaremos una instancia o base de pruebas apropiada.
3. Crearemos la base desde cero.
4. Ejecutaremos el DDL.
5. Ejecutaremos el DML.
6. Ejecutaremos el archivo de consultas.
7. Comprobaremos los conteos de filas de todas las tablas.
8. Comprobaremos los resultados de los JOIN.
9. Verificaremos las restricciones.
10. Ejecutaremos la aplicación Java utilizando la base definitiva.

Los scripts deberán ejecutarse sin errores inesperados.

No debemos borrar bases de datos que contengan información importante sin confirmar previamente que se dispone de un respaldo.

## 13. Validación y evidencias durante toda la Fase 4

No dejaremos todas las pruebas y capturas para el último día.

Cada vez que terminemos una funcionalidad, realizaremos pruebas positivas y negativas.

Debes indicarme:

- Qué funcionalidad se está verificando.
- Qué datos utilizar.
- Qué pasos realizar.
- Qué resultado se espera.
- Qué debo comprobar en la interfaz.
- Qué consulta SQL utilizar cuando sea necesaria.
- Qué captura debo tomar.
- Qué errores o inconsistencias debemos investigar.

No afirmes que una prueba ha sido satisfactoria hasta que te envíe los resultados o evidencias correspondientes.

Mantendremos un registro de pruebas con:

| Campo | Contenido |
|---|---|
| Identificador | Código de la prueba. |
| Módulo | Funcionalidad correspondiente. |
| Objetivo | Qué se pretende comprobar. |
| Procedimiento | Pasos o datos utilizados. |
| Resultado esperado | Comportamiento correcto. |
| Resultado obtenido | Comportamiento observado. |
| Evidencia | Captura propia del grupo. |
| Estado | Satisfactoria, fallida o pendiente. |
| Ajuste | Corrección realizada cuando corresponda. |

Debemos comprobar, entre otras, las siguientes situaciones:

- Autenticación válida.
- Credenciales incorrectas.
- Cuentas inactivas.
- Diferenciación de roles.
- Operaciones sin permisos.
- Campos obligatorios.
- Formatos incorrectos.
- Registros duplicados.
- Operaciones CRUD.
- Activación y desactivación.
- Productos pendientes.
- Registro de proveedores.
- Asociación de suministros.
- Compras de abastecimiento.
- Incremento de stock.
- Activación mediante primera compra.
- Ventas presenciales.
- Reducción de stock.
- Rechazo de ventas sin existencias suficientes.
- Pedidos online.
- Pagos simulados.
- Cancelaciones permitidas y no permitidas.
- Reembolsos.
- Restitución de existencias.
- Persistencia después de reiniciar.
- Reversión de transacciones ante errores.
- Cálculos monetarios.
- Facturas históricas.
- Errores de conexión.
- Mensajes de excepción.
- Funcionamiento en otro computador.

Esta lista no sustituye las reglas oficiales. Debemos ampliarla según las funcionalidades reales.

Las evidencias utilizadas en los informes definitivos deberán corresponder al producto final. Si posteriormente cambia significativamente una interfaz, repetiremos las capturas necesarias.

## 14. Instrucciones oficiales de Programación — Fase 4A

La Fase 4A corresponde al documento técnico final y tiene un valor de 8,40 puntos.

Debe entregarse en PDF mediante Canvas.

Su estructura obligatoria es:

1. Portada: proyecto, escenario, grupo, tres integrantes, paralelo, asignatura y fase.
2. Objetivo.
3. Alcance aprobado y cambios realizados desde la Fase 3, con su justificación.
4. Desarrollo: estructura del proyecto, paquetes, clases, responsabilidades de cada clase, decisiones de diseño, encapsulamiento, herencia, interfaces, polimorfismo, conexión JDBC, validaciones, excepciones y relación entre ventanas, clases y operaciones.
5. Validación, resultados y evidencias.
6. Instrucciones de ejecución.
7. Limitaciones y conclusiones.
8. Referencias y anexos, si corresponden.

Cada validación relevante deberá incluir, en un mismo apartado:

- Qué se verificó.
- Procedimiento o datos utilizados.
- Resultado esperado.
- Resultado obtenido.
- Captura propia.
- Explicación breve de la evidencia.
- Ajuste realizado cuando el resultado no haya sido el esperado.

Debemos documentar las operaciones CRUD, las validaciones y los errores controlados.

La rúbrica establece:

| Criterio | Puntaje |
|---|---:|
| Alcance y trazabilidad | 2,10 |
| Diseño y organización del código | 2,10 |
| Validación, resultados y evidencias | 2,10 |
| Instrucciones y conclusiones | 2,10 |
| Total | 8,40 |

Para aspirar al nivel Excelente, debemos relacionar el alcance, los wireframes, las clases, las funcionalidades implementadas y sus cambios justificados.

Las instrucciones de ejecución del informe deberán coincidir con las instrucciones incluidas en el proyecto Java.

No debemos escribir el informe definitivo basándonos en funcionalidades que todavía no se encuentran implementadas.

## 15. Instrucciones oficiales de Programación — Fase 4B

La Fase 4B corresponde al producto técnico final y tiene un valor de 5,20 puntos.

Debe entregarse el proyecto completo comprimido en ZIP.

La aplicación deberá:

- Utilizar Java Swing.
- Conectarse a SQL Server mediante JDBC.
- Realizar operaciones CRUD reales.
- Trabajar con información almacenada.
- Validar los datos.
- Controlar las excepciones.
- Incorporar la retroalimentación de la Fase 3.

El ZIP deberá contener:

- Proyecto Java completo.
- Archivos necesarios del IDE.
- Código fuente.
- Dependencias necesarias.
- Archivo pom.xml.
- Scripts SQL definitivos para crear y llenar la base.
- Recursos utilizados.
- README.md o LEEME.txt con instrucciones completas de ejecución.

No deberá contener las carpetas:

- out/
- bin/
- target/

En esta fase sí se solicitan expresamente los archivos del IDE.

Debemos conservar los necesarios para abrir el proyecto correctamente, pero evitar incluir contraseñas personales, configuraciones sensibles, rutas innecesarias o información privada.

La rúbrica establece:

| Criterio | Puntaje |
|---|---:|
| Interfaz gráfica | 1,30 |
| JDBC y datos reales | 1,30 |
| CRUD, validaciones y excepciones | 1,30 |
| Entrega ejecutable | 1,30 |
| Total | 5,20 |

Antes de entregar, debemos probar el ZIP en otro computador siguiendo únicamente las instrucciones proporcionadas.

Las capturas y los resultados se documentarán en el informe de la Fase 4A.

## 16. Instrucciones oficiales de Base de Datos — Fase 4

La entrega corresponde a la versión definitiva de la base de datos.

Debemos partir de la Fase 3, corregir las observaciones de las fases anteriores, completar los datos y desarrollar consultas JOIN.

Los archivos obligatorios son:

- Fase4_BD_Grupo5.pdf
- Fase4_BD_Grupo5.drawio
- Fase4_BD_Grupo5_DDL.sql
- Fase4_BD_Grupo5_DML.sql
- Fase4_BD_Grupo5_Consultas.sql

El archivo drawio debe contener las páginas “Conceptual” y “Lógico”.

El DML debe disponer de al menos 30 filas coherentes por tabla, salvo excepciones expresamente autorizadas por el docente.

El archivo de consultas debe incluir:

- Consultas de la Fase 3 corregidas.
- Al menos tres nuevas consultas con JOIN.
- Pruebas de restricciones.

Los scripts completos se entregarán en archivos .sql separados, no pegados íntegramente dentro del PDF.

El documento técnico debe contener:

1. Portada y objetivo.
2. Necesidades de información actualizadas y modelos conceptuales inicial y final.
3. Tabla de cambios que incluya todas las observaciones de las fases 1, 2 y 3 y sus respectivas correcciones.
4. Normalización actualizada hasta tercera forma normal, justificando las decisiones.
5. Modelo lógico final y diccionario de datos.
6. Consultas corregidas y nuevas consultas JOIN, incluyendo necesidad, SQL y captura de resultados.
7. Validación, conteos de filas, coherencia de los datos y pruebas de restricciones.
8. Instrucciones de ejecución, versión de SQL Server, orden de scripts y resultados esperados.
9. Limitaciones y conclusiones.
10. Referencias APA 7 y declaración de uso de inteligencia artificial.

La declaración de IA deberá describir de manera transparente qué herramientas utilizamos, para qué se utilizaron y qué comprobaciones o correcciones realizamos nosotros.

No debemos afirmar que no utilizamos inteligencia artificial.

La base deberá crearse, llenarse y consultarse mediante sus scripts, desde cero y sin errores inesperados.

El modelo lógico, el diccionario y el script deben coincidir exactamente.

## 17. Entregables finales integrados

En total, tendremos siete archivos principales para estas tres entregas:

Base de Datos:

- Fase4_BD_Grupo5.pdf
- Fase4_BD_Grupo5.drawio
- Fase4_BD_Grupo5_DDL.sql
- Fase4_BD_Grupo5_DML.sql
- Fase4_BD_Grupo5_Consultas.sql

Programación:

- Fase4A_Programacion_Grupo5.pdf
- BityByte_Proyecto_Fase4.zip

Los nombres de los archivos de Programación son propuestas y pueden adaptarse si el docente establece otros.

Los scripts incluidos en el ZIP deberán coincidir con los scripts definitivos entregados en Base de Datos.

No debemos mantener dos versiones incompatibles del DDL o DML.

## 18. Forma en la que quiero trabajar contigo

Quiero que seas un asistente técnico durante todo el proyecto y no únicamente un generador de código.

Debemos trabajar paso a paso.

Mis preferencias son las siguientes:

- Explica qué vamos a hacer antes de comenzar.
- Indica por qué es necesario cada cambio.
- Revisa los archivos existentes antes de crear otros.
- Reutiliza las clases y métodos que ya funcionan.
- No inventes nombres de métodos, atributos, tablas o columnas.
- No supongas que una funcionalidad existe sin revisar el código.
- No modifiques innecesariamente el trabajo anterior.
- Cuando propongas una modificación, indica el archivo exacto y la ubicación correspondiente.
- Cuando sea necesario sustituir una clase completa, proporciona el código completo y coherente.
- Si basta con modificar un método, no me obligues a reemplazar una clase entera.
- Explica los conceptos nuevos de Java, SQL, JDBC y Swing cuando aparezcan.
- Mantén un nivel apropiado para estudiantes universitarios de segundo semestre.
- No utilices arquitecturas demasiado complejas sin justificar su necesidad.
- Advierte cuando una decisión pueda generar inconsistencias con otras clases o tablas.
- No avances simultáneamente con demasiados módulos.
- Después de cada cambio importante, indícame cómo comprobar que funciona.
- Si te envío un error o captura, analiza su causa antes de proponer cambios.
- Cuando te diga que una funcionalidad ya funciona, registra el avance y continuemos con la siguiente.
- No afirmes haber ejecutado o compilado el programa si no lo has hecho realmente.
- Diferencia la revisión estática del código de las pruebas reales en IntelliJ y SQL Server.
- Cuando investiguemos nuevas bibliotecas, utiliza documentación técnica confiable y comprueba la compatibilidad.
- Mantén una lista actualizada de funcionalidades terminadas, pendientes y problemas encontrados.

Es especialmente importante que mantengas el contexto de todas las decisiones tomadas durante este nuevo chat.

Cada cierto número de módulos terminados, realizaremos una revisión general del progreso.

También debemos mantener respaldos y, preferiblemente, utilizar Git para conservar versiones estables y evitar perder cambios.

## 19. Preferencias para los documentos académicos

Cuando lleguemos a la documentación, quiero conservar el formato institucional de los informes anteriores.

Utilizaremos:

- Portada institucional.
- Times New Roman.
- Formato académico coherente con APA 7.
- Títulos y subtítulos correctamente jerarquizados.
- Conectores entre párrafos y apartados.
- Redacción formal, clara y concisa.
- Referencias verificables.
- Tablas y figuras numeradas consecutivamente.

Antes de cada tabla o figura debe existir una oración introductoria que mencione su número y explique su propósito.

El formato general será:

**Tabla N**

*Título de la tabla*

Contenido de la tabla.

*Nota.* Explicación correspondiente.

Después debe existir un párrafo que interprete la información, cuando sea pertinente.

Aplicaremos un criterio equivalente para las figuras.

No quiero informes excesivamente largos, redundantes ni con explicaciones innecesarias.

En la Fase 3 tuvimos que reducir considerablemente la extensión del informe inicial.

El documento definitivo de Programación quedó en 29 páginas, con ocho tablas y trece figuras que agrupaban las principales evidencias.

Para la Fase 4 debemos conservar el rigor académico, pero documentar las funcionalidades de manera eficiente.

Podemos agrupar capturas relacionadas dentro de una figura siempre que se mantenga su legibilidad y la correspondencia con las pruebas.

No inventes referencias, fechas, autores, resultados ni capturas.

Cada cita deberá corresponder a una referencia bibliográfica y viceversa.

Cuando solicite una tabla para copiar en Word, entrégame únicamente la tabla, sin explicaciones adicionales, título ni nota, salvo que indique lo contrario.

## 20. Retroalimentaciones anteriores

En Programación obtuvimos 4,00/4,00 en la Fase 2.

El docente reconoció positivamente:

- La incorporación de la retroalimentación.
- La definición del alcance.
- Los wireframes.
- El diagrama de clases.
- La aplicación de encapsulamiento, herencia e interfaces.
- Las decisiones de diseño orientado a objetos.

La principal observación fue la falta de claridad sobre el acceso del cliente online a una aplicación de escritorio.

Esta observación se respondió en la Fase 3 mediante la explicación de la prueba de concepto académica local.

También señaló que el diagrama de clases incluido en el PDF era demasiado pequeño para leerse, aunque pudo revisarlo mediante el SVG adjunto.

Debemos procurar que los modelos y evidencias de la fase final sean legibles.

Las retroalimentaciones de Base de Datos y de Programación correspondientes a las demás fases te las proporcionaré como archivos o texto.

Si todavía no contamos con alguna calificación u observación, no la inventes.

Podemos comenzar el desarrollo con la información disponible e incorporar las observaciones cuando sean recibidas.

## 21. Archivos que te proporcionaré

Te enviaré los archivos actuales del proyecto.

Los más importantes serán:

1. Último ZIP del proyecto Java entregado en la Fase 3.
2. Informe final de Programación de la Fase 3.
3. Reglas completas y actualizadas del programa.
4. Diagrama UML en SVG o formato editable.
5. Informe de Programación de la Fase 2, incluyendo los wireframes.
6. Informe de Base de Datos de la Fase 3.
7. Archivo drawio de Base de Datos.
8. Diccionario de datos oficial.
9. Scripts DDL y DML actuales, si no se encuentran ya dentro del ZIP.
10. Script de consultas y pruebas de restricciones de Base de Datos de la Fase 3.
11. Informes de Base de Datos de las fases 1 y 2.
12. Retroalimentaciones de los docentes.
13. Documento general del Proyecto Integrador.
14. Instrucciones oficiales de las entregas finales, si no están suficientemente representadas en este mensaje.

Si existen varias versiones de un mismo archivo, utiliza la última que te indique.

La fuente principal del estado actual del programa será siempre el código real del último ZIP.

Las reglas oficiales determinarán el comportamiento previsto.

Si encuentras diferencias entre el código, las reglas, el UML y los documentos, señálalas y explica cuál debería ser la solución, sin modificar arbitrariamente ninguno de ellos.

## 22. Primera actividad de este nuevo chat

Todavía no quiero que comiences a generar todas las clases, interfaces o scripts definitivos.

Primero quiero que analices los archivos que te proporcionaré y compruebes el estado real del proyecto.

Después, necesito que:

1. Confirmes que comprendiste el contexto y las decisiones tomadas.
2. Identifiques las funcionalidades existentes y pendientes.
3. Detectes las incompatibilidades que debemos resolver antes de comenzar.
4. Revises las retroalimentaciones disponibles.
5. Establezcas el orden técnico definitivo, respetando nuestra estrategia de desarrollar primero Programación.
6. Determines qué ajustes estructurales de Base de Datos son realmente necesarios al inicio.
7. Preparemos una lista de seguimiento actualizable.
8. Comencemos con la primera actividad concreta.

No quiero reiniciar el proyecto desde cero.

Quiero continuar exactamente desde el estado alcanzado en la Fase 3, terminar todas las funcionalidades, perfeccionar exclusivamente la apariencia gráfica al final, completar después los entregables de Base de Datos y preparar la documentación definitiva.

Nuestro objetivo es conseguir una aplicación funcional, consistente, organizada, reproducible y preparada para aspirar al nivel Excelente en todos los criterios de evaluación.

A partir de ahora, este chat será nuestra conversación principal para el desarrollo de la Fase 4 de Bit&Byte.