# Progreso del rediseño gráfico · Bit&Byte · Fase 4

## 4 de diciembre de 2026 · Planificación inicial

- El usuario confirmó que completó la revisión funcional y que sus observaciones corresponden a la presentación. El cierre del módulo 11 consta en [PROGRESO_FASE4.md](PROGRESO_FASE4.md). Alcance, paletas iniciales, tecnologías y orden de trabajo registrados en [PLAN_FRONTEND.md](PLAN_FRONTEND.md).
- Maven declara FlatLaf 3.6.2. `Main` llama a `Tema.configurar()`, que inicializa `FlatLightLaf` y establece colores y estilos mediante `UIManager`. La fuente actual es `Font.SANS_SERIF`. En esa clase todavía no hay selector ni persistencia de tema.
- Algunas pantallas y componentes, como `VentanaLogin` y `BarraSuperior`, aplican colores fijos de `Tema` directamente. Al adaptar cada sección habrá que actualizar también esos colores y sus componentes personalizados al alternar el tema.
- `VentanaEmpleado` y `VentanaClienteOnline` ya usan `CardLayout`. `MenuLateral`, `BarraSuperior` y las tarjetas existentes ofrecen puntos de reutilización. `CargadorImagenes` y `SelectorImagenProducto` cubren las fotos de productos, con carga desde los recursos del proyecto o el classpath.
- Esta revisión fue documental y de lectura. Compilación y comprobación desde `Main` se harán cuando se implemente la primera sección.

## 5 de diciembre de 2026 · Inicio de sesión

- Se implementó el diseño de las dos capturas aprobadas. La ventana combina el logotipo central PNG sobre un degradado con el formulario Swing en dos temas. Usa el isotipo como icono de ventana y los otros PNG quedan disponibles en `src/main/resources/marca`. Ambos diseños usan el logotipo de letras blancas, porque el panel de marca es oscuro en los dos temas.
- El selector arriba a la derecha cambia el tema sin recrear los campos y guarda la preferencia local para futuras ejecuciones. La paleta y la preferencia se centralizan en `Tema`. En esta unidad la nueva paleta se aplica al inicio de sesión.
- Se conservaron el acceso inicial de cliente, el registro visible solo para cliente y los flujos de autenticación y recuperación. El ojo de contraseña usa el control de FlatLaf.
- El título usa Technoma del sistema. Se instaló para el usuario de Windows y Java confirmó que puede cargarla. En otro equipo se necesita la misma fuente instalada para mostrar el título. [Publicación de Technoma por Chequered Ink](https://www.fontspace.com/technoma-font-f27827).
- Se añadieron MigLayout Swing 11.4.2 (BSD) y FlatLaf Fonts Inter 4.1 (Inter con SIL OFL 1.1). Se conserva FlatLaf 3.6.2. [MigLayout Swing](https://www.formdev.com/jformdesigner/doc/layouts/miglayout/) · [FlatLaf Fonts Inter](https://central.sonatype.com/artifact/com.formdev/flatlaf-fonts-inter).
- Archivos modificados en la aplicación. `pom.xml`, `utilidades/Tema.java` y `vista/VentanaLogin.java`. Se añadieron `vista/componentes/PanelMarcaAcceso.java` y los nueve PNG de marca.
- Maven compiló 93 archivos con Java 17 y devolvió `BUILD SUCCESS`. Se revisó el renderizado de ambos temas a 1000 × 670 y de la vista oscura compacta a 1092 × 560. Se verificaron las familias Technoma e Inter y la visibilidad del registro según el tipo de acceso. La aprobación desde `Main` queda pendiente.

**Comprobación desde `bitybyte.Main`**

1. Ejecutar `Main`, alternar entre claro y oscuro después de escribir en el formulario y reabrir la aplicación para comprobar que recuerda el tema.
2. Alternar **Cliente** y **Empleado**. Revisar el subrayado de la opción activa, el ojo de contraseña y la visibilidad de **Crear cuenta**.
3. Probar el acceso y abrir **Olvidé mi contraseña** con una cuenta de prueba. Revisar que el formulario siga accesible con el tamaño y escalado habitual de Windows.

### 5 de diciembre de 2026 · Respuesta visual del inicio de sesión

- Se añadieron efectos al pasar el puntero sobre **Cliente**, **Empleado**, el selector de tema, ambos campos, el ojo de contraseña, **Olvidé mi contraseña** y **Crear cuenta de cliente online**. La opción activa conserva el subrayado y el foco de teclado mantiene su indicador.
- **Ingresar** cambia a un degradado cian y azul en el modo claro y a un magenta más vivo en el oscuro. Se actualizaron `vista/VentanaLogin.java` y `utilidades/Tema.java`.
- Maven compiló con Java 17. La comprobación del renderizado confirmó que cada control cambia al entrar el puntero y recupera su aspecto al salir en ambos temas. También se comprobó que el ojo muestra y vuelve a ocultar la contraseña.
- Desde `Main`, recorrer los controles en ambos temas y revisar la transición de **Ingresar**. Seleccionar **Cliente** para ver el efecto de **Crear cuenta de cliente online** y usar **Tab** para revisar el foco.

### 5 de diciembre de 2026 · Ajuste del hover y texto de registro

- En `VentanaLogin.java` y `Tema.java`, el efecto de **Cliente**, **Empleado**, el selector de tema, **Olvidé mi contraseña** y **Crear cuenta** pasa a ser un cambio de color del texto. Al retirar el puntero se recupera el color original. La selección y el foco de teclado se indican con subrayado.
- Los campos de correo y contraseña mantienen su fondo al pasar el puntero. **Ingresar** conserva el efecto en todo el botón. El ojo usa un resaltado gris. El acceso de Cliente muestra **Crear cuenta** debajo de **Ingresar**.
- Maven compiló con Java 17. La comprobación del renderizado verificó en ambos temas el retorno al color anterior, incluso para el acceso seleccionado, y que los campos conservan su aspecto con el puntero encima. Verificar desde `Main` haciendo clic en un enlace o selector y retirando el puntero.

## 6 de diciembre de 2026 · Inicio de Cliente y categorías con imagen

- El usuario confirmó **Cliente** como destino de la maqueta. El inicio usa el banner suministrado, los temas claro y oscuro, navegación superior y desplazamiento vertical. La barra se integra al banner en Inicio y usa otro degradado en los demás paneles. La ventana abre a 1190 × 750 si el escritorio lo permite. La ventana de Empleado recibe únicamente ese tamaño inicial y el formulario de imagen en la sección Categorías.
- El menú del perfil abre con clic y muestra el nombre, «Cliente», los accesos existentes y Cerrar sesión. Las tarjetas abren el catálogo con la categoría seleccionada o el detalle del producto. **Ver todos** lleva al listado de categorías o al catálogo sin filtros. El listado de categorías y el catálogo usan su estilo funcional habitual.
- Las novedades se ordenan por ID de alta descendente, ya que Producto carece de una fecha de registro. Popular se ordena por unidades con pago vigente. Se muestran hasta dos por grupo según los datos disponibles. Una referencia puede pertenecer a ambos grupos. Las imágenes de producto se toman de sus rutas actuales y se muestra «Sin imagen» cuando no están disponibles.
- En Categorías de Empleado se puede elegir y reemplazar un PNG con vista previa. Se conserva la selección JPG/JPEG/PNG para Producto. SQL guarda una ruta relativa en `CATEGORIA.Imagen_Categoria`. Se modificaron los scripts de instalación y se añadió [Agregar_Imagen_Categoria.sql](../base_datos/Agregar_Imagen_Categoria.sql) para una base existente. La columna queda opcional para categorías sin foto. La migración también registra las cuatro imágenes suministradas en las filas de prueba correspondientes que aún no tienen imagen.
- Archivos Java. Se añadieron `InicioClienteDAO`, `BarraTienda`, `BotonVisual` y `PanelInicioCliente`. Se modificaron `CategoriaDAO`, `Categoria`, `CargadorImagenes`, `VentanaClienteOnline`, `VentanaEmpleado`, `VentanaLogin`, `PanelCatalogo`, `PanelClasificaciones` y `SelectorImagenProducto`. Las tarjetas y los botones principales tienen crecimiento al pasar el puntero y una sombra discreta. **Ingresar** usa esquinas redondeadas.
- Maven compiló con Java 17. Se revisó el renderizado del inicio en ambos temas con los PNG suministrados. Quedan para revisión desde Main la migración, los datos reales de prueba y las rutas de navegación.

**Comprobación desde `bitybyte.Main`**

1. Aplicar `Agregar_Imagen_Categoria.sql` en SSMS sobre la base de prueba existente. Entrar como empleado autorizado y crear o editar una categoría con un PNG. Probar que un JPG se rechaza.
2. Entrar como Cliente en claro y en oscuro. Revisar el banner, reducir la ventana y bajar hasta Productos destacados. Abrir el menú de perfil y probar sus accesos.
3. Probar una categoría desde Inicio y otra desde **Ver todos**. Comprobar la categoría seleccionada en el catálogo, incluso si está vacía. Abrir un producto destacado y volver al catálogo completo con **Ver todos**.

### 6 de diciembre de 2026 · Revisión del inicio de Cliente

- Technoma en el mensaje y los títulos. Inter proporciona la i acentuada porque la versión instalada de Technoma dibuja un símbolo en ese carácter. El banner usa un degradado radial más oscuro, una imagen más grande a la derecha y el isotipo separado del nombre ampliado.
- **Ingresar** usa márgenes y esquinas simétricos durante el hover. El menú de perfil usa una sombra discreta e incluye **Modo claro** o **Modo oscuro**. El selector conserva la pantalla y la sesión y guarda la preferencia local.
- Los productos destacados muestran el detalle antes de abrir la vista de catálogo que lo contiene. El botón de volver carga el catálogo completo.
- SQL Server devolvió seis categorías activas y cuatro coincidencias con los PNG adjuntos. Se confirmó que falta `CATEGORIA.Imagen_Categoria`. La lectura admite el esquema anterior y usa los PNG adjuntos para las categorías correspondientes. La migración [Agregar_Imagen_Categoria.sql](../base_datos/Agregar_Imagen_Categoria.sql) se requiere para guardar nuevas imágenes.
- Maven compiló con Java 17. Se revisó el renderizado a 1190 y 800 píxeles de ancho. Queda la comprobación desde `Main` de la navegación y del selector en una sesión real.

### 6 de diciembre de 2026 · Búsqueda y últimos ajustes de Inicio

- La lupa abre un campo en la barra superior. Enter lleva al catálogo con el texto como filtro. Escape o el botón de cierre regresan a la navegación.
- El menú de perfil queda como un cuadro azul sin borde ni sombra. **Cambiar contraseña** va debajo de **Cerrar sesión**. **Comprar ahora** conserva el color de reposo al recibir el foco. Volver a Inicio desde Inicio solo desplaza la vista hacia arriba.
- Las imágenes de categoría son más grandes y las tres ventanas principales usan el isotipo para fondos claros como icono de Windows. Comprobar estos ajustes desde `Main`, incluida la barra de tareas.

## 6 de diciembre de 2026 · Catálogo de Cliente

- Se aplicó la maqueta al listado de catálogo en ambos temas. La barra conserva el degradado de Inicio en claro y oscuro. El listado utiliza scroll y muestra hasta seis productos por página en dos o tres columnas según el ancho. La ficha de detalle usa su presentación existente.
- Las tarjetas muestran imagen, precio, disponibilidad, marca y categoría. El clic en el cuerpo abre la ficha. **Comprar** agrega una unidad mediante el carrito existente y muestra un aviso en el pie. Los productos agotados conservan acceso a la ficha.
- Archivos modificados. `PanelCatalogo.java`, `TarjetaProducto.java`, `VentanaClienteOnline.java` y `PanelInicioCliente.java`.
- Maven compiló con Java 17. Se comprobaron filtros, cambio de página, estado agotado y apertura de detalle con datos ficticios en memoria. Queda pendiente comprobar la escritura en el carrito desde `Main` con la base de prueba.

**Desde Main.** Entra como Cliente, abre **Catálogo**, cambia de página y reduce el ancho de la ventana. Pulsa una tarjeta para abrir su ficha. Después usa **Comprar** y verifica el aviso y la unidad añadida en **Mi carrito**. Repite en modo oscuro desde el menú de perfil.

## 6 de diciembre de 2026 · Detalle de producto

- La ficha usa la imagen de la base, nombre en Technoma con varias líneas, precio, disponibilidad y una descripción ajustada al ancho. **Ver más** aparece cuando la descripción supera el área de lectura y abre el texto completo. La política de reembolsos explica el estado **Empaquetándose** y la devolución del 100 %. El envío se indica como incluido según las reglas del negocio.
- **Comprar** en el catálogo y **Comprar ahora** en la ficha agregan una unidad y abren el carrito después de una operación exitosa. **Agregar al carrito** conserva el selector de cantidad y la ficha abierta. Se reservó espacio para los precios de las tarjetas destacadas de Inicio.
- Archivos modificados. `PanelDetalleProducto.java`, `PanelCatalogo.java`, `PanelInicioCliente.java` y `VentanaClienteOnline.java`.
- Maven compiló con Java 17. Se revisó el renderizado con un nombre largo en ambos temas, la aparición de **Ver más** y los eventos de compra y de cantidad con datos en memoria. Desde `Main`, falta verificar la navegación al carrito tras guardar una unidad y el contenido con los datos de prueba de SQL Server.

### 6 de diciembre de 2026 · Ajuste de la ficha a la maqueta

- En `PanelDetalleProducto.java`, la foto queda a la izquierda y toda la información del producto se alinea a la derecha. La navegación de regreso muestra solo la flecha. El pie presenta los iconos y los textos **Envío Gratis y Seguro** y **Política de Reembolsos**.
- Los botones de compra son más altos y usan sus degradados. El texto adapta su tamaño al ancho disponible y el selector de cantidad tiene una columna reservada. El nombre y la descripción son de solo lectura, sin foco de edición ni cursor de inserción.
- Maven compiló con Java 17. Se revisó el renderizado claro y oscuro a 1060 y 750 píxeles de ancho de contenido. Se comprobó que ambos botones muestran sus textos completos, que el selector queda dentro de la tarjeta y que **Ver más** solo aparece si la descripción excede el área asignada.


## 7 de diciembre de 2026 · Mi Carrito

- La vista de Cliente usa la distribución de la guía en claro y oscuro. La lista de productos y el resumen quedan lado a lado y se apilan con menos espacio. La barra superior mantiene el degradado compartido en todas las secciones de Cliente.
- Solo el nombre y la foto del producto abren su ficha. La flecha vuelve al carrito. Los controles de cantidad y de retirada operan sobre su propia línea. **Vaciar carrito** queda debajo del cuadro de productos, con la misma tipografía Inter de la vista.
- El resumen muestra unidades, subtotal, envío incluido, IVA y total. La tasa se consulta según la fecha de SQL Server y el importe usa el cálculo existente. **Proceder al Pago** abre el diálogo de confirmación habitual.
- Archivos modificados. `PanelCarrito.java`, `VentanaClienteOnline.java`, `PanelInicioCliente.java`, `PanelCatalogo.java`, `PanelDetalleProducto.java` y `TasaIVADAO.java`. Maven compiló las 97 fuentes con Java 17. No se requiere migración ni cambios en el esquema.
- Pendiente desde `bitybyte.Main`. Con un carrito de prueba, abrir y volver de una ficha, cambiar una cantidad y comparar IVA y total con el diálogo de pago. Cerrar el diálogo y reducir la ventana en ambos temas para revisar el desplazamiento.
- Siguiente unidad. Diseño de la confirmación de pago cuando el usuario lo autorice.

### 7 de diciembre de 2026 · Alineación y altura del carrito

- `PanelCarrito.java` centra verticalmente los encabezados, reserva más ancho para el producto y alinea su nombre y disponibilidad. Los nombres largos pasan a varias líneas y la altura de la lista se ajusta a su contenido, con **Vaciar carrito** debajo.
- Maven compiló con Java 17. Desde `bitybyte.Main`, comprobar un nombre largo con la ventana ancha y reducida, y retirar una línea para verificar que el panel se acorte. Sigue pendiente la revisión visual en ambos temas.

### 7 de diciembre de 2026 · Bordes y actualización de cantidades

- `PanelCarrito.java` redondea los dos cuadros y reduce la altura de sus encabezados a 58 píxeles. El nombre del producto conserva el borde de FlatLaf para que la propiedad de estilo `borderWidth` se aplique correctamente.
- Tras confirmar **+** o **−** en SQL Server, se refrescan la fila y los importes usando los precios y la tasa ya cargados. Se recarga el carrito si la operación falla o hay una actualización pendiente. La confirmación del pago sigue consultando los datos vigentes.
- Maven compiló con Java 17. Desde Main, comprobar los bordes en ambos temas y la respuesta de las cantidades con la base de prueba. La siguiente unidad sigue siendo la confirmación de pago cuando el usuario la solicite.

## 7 de diciembre de 2026 · Confirmación de compra

- `DialogoConfirmarPedido.java` incorpora **Ubicación de Envío** y **Método de Pago** en ambos temas. Activar la dirección principal rellena los cuatro campos. Editarlos o cambiar de ciudad desmarca la casilla y activarla vuelve a cargar los valores guardados.
- El pago usa los métodos de la base, con **Efectivo** excluido de la vista online. La opción elegida mantiene el recuadro y los importes se muestran sobre el fondo del diálogo. Los iconos son ilustraciones Swing, con representaciones simplificadas de PayPal y DeUna. Se conserva la confirmación del pago simulado y su registro existente.
- `PanelCarrito.java` centra ambos encabezados a la misma altura. `Tema.java` aplica Inter como fuente común, incluidos los avisos predeterminados. Los títulos de la tienda conservan Technoma.
- Maven compiló con Java 17. Desde `bitybyte.Main`, comprobar el autollenado y la desmarcación, cambiar de pestaña, seleccionar un método y cerrar con la X. Pendiente validar ambos temas y el pago con datos de prueba. La siguiente sección se empieza cuando el usuario indique cuál.

### 7 de diciembre de 2026 · Imágenes y tamaño de la ventana de pago

- `DialogoConfirmarPedido.java` carga los cinco PNG adjuntos desde `src/main/resources/imagenes/pagos`. Para DeUna se usa la copia PNG. Débito, Crédito y Transferencia se centran en la primera fila y PayPal y DeUna en la segunda.
- La ventana calcula su tamaño al abrir, reserva la altura de ambas filas y deshabilita el redimensionamiento. En pantallas con poco espacio queda disponible el desplazamiento.
- Se verificaron las cinco copias y Maven compiló con Java 17. Desde `bitybyte.Main`, queda comprobar la distribución en claro y oscuro e intentar arrastrar un borde de la ventana.

### 7 de diciembre de 2026 · Ajuste del resumen y la confirmación de pago

- `PanelCarrito.java` centra el grupo de encabezados en la altura completa de la barra. `DialogoConfirmarPedido.java` separa las pestañas del texto superior y coloca subtotal, IVA y total en tres líneas junto al botón de compra. La confirmación repite ese formato y muestra **Método de pago**, **Sí** y **No**.
- Maven compiló con Java 17. Queda verificar desde `bitybyte.Main` el centrado del encabezado, el pie de pago y el diálogo emergente en ambos temas.

## 7 de diciembre de 2026 · Categorías de Cliente

- `PanelInicioCliente.java` rediseña el listado de Categorías en claro y oscuro con la barra compartida, título en Technoma y tarjetas en tres columnas dentro de un panel redondeado. Usa las imágenes de las categorías activas y muestra **Sin imagen** cuando no se puede cargar una.
- Se muestran seis categorías por página. Cuando hay más de una página aparecen el contador y las flechas. Cada tarjeta abre el catálogo con la categoría seleccionada.
- Maven compiló con Java 17. Desde `bitybyte.Main`, abrir Categorías desde el menú o **Ver todos**, comparar ambos temas y seleccionar una tarjeta. Con más de seis categorías activas, avanzar y retroceder para confirmar el contador y los límites. La próxima sección queda a elección del usuario.

### 7 de diciembre de 2026 · Corrección del redimensionamiento del carrito

- La captura del usuario mostró un carrito recortado y una excepción en el cálculo de la línea base de un botón HTML. `PanelCarrito.java` dibuja el nombre como texto plano, corta las líneas según el ancho y reserva su altura. Se conserva el acceso a la ficha por el nombre del producto.
- Maven compiló con Java 17. Desde Main queda repetir el caso del Logitech G203 sin imagen, reducir y ampliar la ventana y comprobar que se vea el resumen completo y que el nombre abra la ficha. La próxima sección se inicia cuando el usuario la indique.

## 7 de diciembre de 2026 · Mi perfil de Cliente

- `PanelPerfilCliente.java` presenta **Datos de mi Perfil** en Technoma y el formulario en Inter dentro de una tarjeta redondeada con sombra. **Guardar cambios** usa el degradado rosa y **Recargar datos** el azul oscuro.
- `VentanaClienteOnline.java` aplica el tema elegido a la vista. `FormularioPersona.java` incorpora la paleta del perfil mediante un método que se invoca solo desde este panel. Se mantienen los campos y las operaciones de perfil existentes.
- Maven compiló con Java 17. Desde `bitybyte.Main`, abrir **Mi perfil**, editar un campo y alternar el tema para comprobar que se conserva la edición. Verificar ambos botones con la cuenta de prueba. La próxima sección se inicia cuando el usuario la indique.

## 7 de diciembre de 2026 · Cambio y recuperación de contraseña

- `DialogoContrasena.java` comparte el diseño claro y oscuro y el tamaño fijo para Cliente y Empleado. En sesión aparece **Cambia tu clave**. Desde el login, el título identifica el acceso y el formulario conserva cédula y correo, según la regla 145. Ambos flujos permiten mostrar u ocultar sus campos de contraseña y advierten en rojo cuando las claves nuevas difieren.
- `Tema.java` configura **Sí** y **No** para los diálogos Swing. El estilo de los botones se comparte mediante `BotonDegradado.java` con la ficha, el carrito, el pago y el perfil.
- Maven compiló con Java 17. Desde `bitybyte.Main`, comprobar recuperación en los dos accesos, cambio desde ambos menús, visibilidad, aviso de coincidencia y una confirmación **Sí / No**. Los cambios de credenciales se comprueban con cuentas de prueba. La próxima sección se inicia cuando el usuario la indique.

## 7 de diciembre de 2026 · Crear cuenta de Cliente

- `DialogoRegistroClienteOnline.java` adapta los dos pasos a la guía en claro y oscuro. El primer botón dice **Continuar** porque comprueba la cédula y el correo. El formulario de dos columnas se habilita para una cédula nueva. Si existe una persona elegible, muestra sus datos bloqueados y permite definir la contraseña.
- `ClienteOnlineDAO.java` devuelve la ficha desde la consulta que ya comprobaba la coincidencia de cédula y correo y la ausencia de cuenta online. El guardado usa la transacción existente. `FormularioPersona.java` ofrece la distribución de dos columnas solo para el registro.
- Maven compiló con Java 17. Desde Main, comprobar una cédula nueva, un cliente presencial con el correo correspondiente, un correo incorrecto y una cuenta online existente. La revisión visual y el registro con cuentas de prueba quedan pendientes.

- Ajuste visual del registro. `DialogoRegistroClienteOnline.java` alinea la instrucción con el título y `FormularioPersona.java` distribuye los datos y las contraseñas en la misma cuadrícula de dos columnas, con el borde redondeado en Teléfonos. Compiló con Java 17. Queda revisar ambos pasos en claro y oscuro desde Main.

## 7 de diciembre de 2026 · Mis compras y facturas

- `PanelHistorialCliente.java` adapta el historial a la guía en los dos temas. El encabezado azul tiene esquinas redondeadas. La tabla crece con los resultados y usa desplazamiento a partir de nueve filas visibles. **Ver Detalle y Factura** abre la vista PDF en `DialogoFacturaCompra.java`.
- `FacturaPDF.java` usa la composición de la guía con los recursos de marca, datos históricos, pie con la fecha de descarga y la etiqueta académica. En pedidos muestra entrega y estado del pedido. Para ventas presenciales muestra el empleado que las registró. La fecha de reembolso se incluye cuando el pago está reembolsado y tiene fecha. Los PDFs extensos repiten sus encabezados de tabla.
- `ExportarFactura.java` guarda el mismo PDF que se renderizó en la vista previa cuando se guarda el mismo día. Si cambia la fecha, vuelve a generarlo con la fecha de descarga. `VentaDAO.java` obtiene el empleado desde la venta presencial. Los accesos existentes de Clientes y Pedidos exportan el mismo formato. No se requiere migración.
- Compiló con Java 17. Se renderizaron y revisaron una factura presencial de una página y un pedido reembolsado de tres páginas con datos ficticios. Desde `bitybyte.Main` queda comprobar el filtro, los dos temas y el flujo de vista previa y guardado con registros de prueba. La próxima sección se inicia cuando el usuario la indique.

- Ajuste posterior. El historial ocupa el alto disponible, los botones quedan al pie y la tabla usa solo la altura necesaria o el espacio disponible, con desplazamiento para los pedidos restantes. La factura muestra **Confirmado** o **Cancelado** para pedidos y conserva el número de página en el pie. Se retiró la leyenda «Simulación académica» a petición del usuario. Compiló con Java 17 y se renderizaron y comprobaron los dos estados en PDFs ficticios. Queda revisar el historial desde Main.

## 7 de diciembre de 2026 · Ajustes generales de Cliente

- La ventana de Cliente abre a 1190 × 900 px cuando el área de pantalla lo permite. Sigue siendo redimensionable. La ficha ajusta la foto, los controles y la descripción visible a la altura disponible. Conserva el desplazamiento cuando el contenido lo necesita.
- Los títulos principales de la tienda usan Technoma de 48 px. Inicio emplea el degradado rosa en **Comprar ahora**, aumenta el tamaño de **MEJORES PRECIOS** y sus miniaturas, y reduce el espacio entre renglones del eslogan. El carrito usa el fondo general de la tienda y Teléfonos en el perfil tiene esquinas redondeadas.
- Maven compiló con Java 17. En una comprobación Swing en memoria con un producto ficticio, la ficha entró completa en áreas de contenido de 738 y 580 px de alto y conservó el desplazamiento a 410 px. Desde Main queda revisar Inicio y Mi perfil en ambos temas. La siguiente sección se inicia cuando el usuario indique cuál.

- Se restauró el tamaño adaptable original del nombre del producto en `PanelDetalleProducto.java`. El tamaño común se aplica a los títulos de sección. Compiló con Java 17. La ficha de prueba «g502 pro» entró a 738 y 580 px de alto y mostró desplazamiento a 410 px.

- Categorías calcula el número de columnas a partir del ancho disponible y mantiene seis tarjetas por página. Maven compiló con Java 17. Una prueba en memoria con siete categorías mostró 2, 4 y 5 columnas a 800, 1190 y 1500 px de ancho y conservó la página 2 al reducir la vista.

- `Tema.java` fija Inter para los controles Swing que se crean dentro de los avisos, confirmaciones y el selector de archivos. Se conserva el fondo actual. Maven compiló con Java 17 y se comprobó en memoria la fuente de los controles de un aviso y del selector. Pendiente revisar ambos diálogos desde Main.

- Se corrigió la franja clara que quedaba bajo catálogos cortos en modo oscuro. Catálogo, ficha, Inicio, Categorías y Carrito usan el fondo de su tema en el área de desplazamiento. Las flechas de paginación de Catálogo y Categorías también toman la paleta. Compiló con Java 17 y se verificó en memoria el color bajo el contenido del catálogo en ambos modos.

## 7 de diciembre de 2026 · Cierre de Cliente

El usuario dio por terminado el frontend de Cliente y confirmó que la siguiente etapa será Empleado. La aprobación es global. El registro conserva el alcance de las comprobaciones realizadas y los resultados individuales documentados. El trabajo de Empleado continuará sección por sección, con las guías del usuario, ambos temas y revisión antes de pasar al siguiente apartado.

## 7 de diciembre de 2026 · Resumen de Empleado

- `VentanaEmpleado.java`, `BarraSuperior.java` y `MenuLateral.java` organizan el encabezado empresarial, el menú desplegable y la navegación por permisos. El nombre del rol «Empleado Admin» se muestra como «Administrador». El perfil comparte con Cliente el estilo de `BarraTienda.java` y abre el diálogo existente para cambiar contraseña.
- `PanelResumenEmpleado.java` sustituye el anterior panel de resumen de inventario. El resumen recoloca sus tarjetas al redimensionar y se desplaza verticalmente. Los gráficos se dibujan con Swing y Java2D. Las métricas se leen en segundo plano, según los permisos del rol.
- «Última Semana» y «Compras Recientes» usan los últimos siete días calendario, incluido hoy. «Mensual» va del primer día del mes a hoy. Ventas y gráficos muestran los cobros brutos, de acuerdo con Finanzas. El conteo autorizado de `EstadisticasDAO.java` usa los detalles de ventas y pedidos pagados. Inventario clasifica los productos activos y separa los agotados del stock bajo. Los pedidos pendientes incluyen los que se empaquetan o van en camino.
- `PanelFinanzas.java`, `PanelPedidos.java` y `PanelInventario.java` reciben los filtros de las tarjetas. `PanelCompras.java` presenta compras de abastecimiento, filtros por proveedor y fechas, y el detalle con sus importes históricos. `PanelClientes.java` lista los clientes registrados al entrar y mantiene la búsqueda por cédula y las acciones actuales.
- Maven compiló con Java 17. Pendiente de comprobación humana desde `bitybyte.Main`. No se requiere cambiar el esquema ni ejecutar SQL.

1. Iniciar como Administrador en ambos temas. Cambiar el ancho, desplazar el resumen y revisar el menú lateral y «Cambiar contraseña».
2. Abrir las tarjetas de Ventas, Pedidos e Inventario. Verificar las fechas, «Empaquetándose» y «Requieren reabastecimiento». Confirmar que la tarjeta del gráfico de inventario abre la lista sin filtros.
3. Abrir Compras, aplicar y limpiar los filtros y abrir el detalle de una compra. En Clientes, seleccionar un registro y repetir la búsqueda por cédula.
4. Iniciar con un rol limitado. Comprobar que ni el resumen ni el menú exponen funciones de otros roles.

- Ajuste posterior. El selector del gráfico de ventas resalta en negrita y con el color de texto del tema. Las barras usan el acento celeste. La leyenda de inventario y las líneas guía del pastel muestran porcentajes enteros que suman 100 % cuando hay productos activos. El menú de perfil incorpora el cambio de tema sobre «Cambiar contraseña» y conserva la vista y sus filtros. Maven compiló con Java 17. Pendiente revisar el selector, el pastel y el cambio de tema desde Main.

## 7 de diciembre de 2026 · Gestión de Inventario

- `PanelInventario.java` ajusta las ocho columnas al ancho disponible y la altura de la tabla a los resultados. Tiene esquinas redondeadas, encabezado con degradado y desplazamiento vertical al exceder el espacio. «Editar Producto» queda bajo el listado y se habilita al seleccionar una fila.
- `PanelEdicionProducto.java` reemplaza el diálogo y la ficha de solo lectura. Presenta dos columnas de campos precargados, conserva el encabezado empresarial y usa desplazamiento vertical. `VentanaEmpleado.java` aplica el tema al listado y al editor y protege el guardado frente al cierre de sesión o de la ventana.
- `SelectorImagenProducto.java` y `CargadorImagenes.java` reutilizan la selección de imágenes con una vista previa mayor para el editor. Elegir, cambiar y quitar una imagen solo se aplica al guardar. `ProductoDAO.java` conserva la transacción y guarda la eliminación como ruta vacía en la columna existente. No se requiere cambiar el esquema ni ejecutar SQL.
- Maven compiló con Java 17. Pendiente desde `bitybyte.Main`.

1. Filtrar hasta tener una sola fila y luego quitar los filtros. Comprobar el cambio de altura y reducir el ancho para revisar las ocho columnas.
2. Seleccionar un producto y abrir «Editar Producto». Revisar los campos precargados y el desplazamiento al reducir la altura. Cambiar el tema desde el perfil.
3. Pasar el cursor por una imagen y quitarla. Cancelar y comprobar que se conserva. Repetir, guardar y verificar que al reabrir se muestra «Sin imagen» y el botón dice «Elegir imagen».

- Inventario excluye los productos pendientes antes de construir sus filas, categorías y conteo. Las ofertas del proveedor conservan esos productos y, tras la primera compra, pueden aparecer como activos en Inventario. Pendiente de comprobar desde Main.

## 7 de diciembre de 2026 · Gestión de Categorías

- `PanelClasificaciones.java` añade el listado adaptable de Categorías con búsqueda y filtro de estado combinables, encabezado con degradado y cuadro de esquinas redondeadas. La altura sigue los resultados filtrados y la tabla se desplaza cuando hace falta. El diseño existente de Marcas se conserva.
- El cuadro de alta y edición de Categorías tiene tamaño fijo, vista previa y selector PNG. Conserva las operaciones existentes de registro, edición, activación y desactivación. `PanelInventario.java` comparte el encabezado y el contenedor adaptable. `SelectorImagenProducto.java` reutiliza la vista previa grande. `VentanaEmpleado.java` actualiza el tema del listado.
- Maven compiló con Java 17. Pendiente comprobar desde `bitybyte.Main` que la tabla se ajusta al filtrar y redimensionar, que los dos temas se aplican y que el cuadro de alta conserva sus dimensiones y muestra la imagen elegida antes de guardar.

- «Actualizar» pasó al encabezado en Categorías y Compras. En Categorías se alinearon los nombres a la izquierda y se retiró el mensaje de selección. En Inventario se amplió «Editar Producto». Maven compiló con Java 17. Pendiente la revisión visual desde Main.

## 7 de diciembre de 2026 · Gestión de Marcas

- Marcas reutiliza el listado adaptable, el filtro por estado, la búsqueda por ID o nombre y los botones de Categorías en ambos temas. El cuadro fijo de alta y edición pide solo el nombre. Las operaciones de marcas conservan el DAO existente.
- Maven compiló con Java 17. Desde Main queda comprobar el tamaño de la tabla al filtrar, el cambio de tema y el guardado en el cuadro de nombre.

## 7 de diciembre de 2026 · Gestión de Proveedores

- `PanelProveedores.java` dispone el listado adaptable por RUC, razón social y estado. «Ver Ofertas» se habilita al seleccionar un proveedor. «Realizar Compra» abre la selección de un proveedor activo y luego reutiliza la compra de abastecimiento. El diálogo de historial por proveedor se retiró y la opción «Historial de Compras» de `VentanaEmpleado.java` y `PanelCompras.java` conserva los filtros existentes.
- `PanelComparacionOfertas.java` y `RejillaProductosOfrecidos.java` muestran fichas con imagen, nombre y estado para productos activos y pendientes. Al seleccionar una ficha, la tabla de la derecha ordena los proveedores por precio e identifica los inactivos. La búsqueda y los filtros de categoría y estado se aplican a las fichas.
- `DialogoOfertas.java` lista las ofertas del proveedor seleccionado y permite buscar por nombre, editar el precio o asociar un producto existente por nombre y precio. `SuministraDAO.java` distingue alta y edición dentro de la transacción para evitar sobrescribir una oferta concurrente. Los productos descontinuados pueden consultarse en las ofertas históricas del proveedor y quedan fuera de la comparación y de las operaciones de oferta y compra.
- Los cuadros de proveedores, `PanelRegistroProducto.java` y `DialogoCompra.java` usan el estilo de Empleado en ambos temas. Registrar un producto nuevo conserva la ficha completa, la imagen y sus asociaciones iniciales. Inventario sigue siendo el punto de edición de la ficha de productos del catálogo.
- Maven compiló con Java 17 y la revisión de espacios de Git pasó. No se requiere SQL. Pendiente de comprobación manual desde `bitybyte.Main`.

1. Abrir Proveedores, filtrar la lista, redimensionar y alternar el tema. Seleccionar un producto activo y uno pendiente y comprobar los precios de sus proveedores.
2. En «Ver Ofertas», buscar por nombre, cambiar un precio y agregar un producto existente por nombre y precio. Cerrar el diálogo y comprobar los importes en la comparación.
3. Registrar un producto nuevo con imagen y oferta inicial. Comprobar que figura como pendiente en Proveedores.
4. Abrir «Realizar Compra», elegir un proveedor activo y comprobar el flujo. Consultar la compra mediante «Historial de Compras».

### Ajuste de compra y fichas pendientes

- `DialogoCompra.java` concentra el flujo en una ventana redimensionable. `RejillaProductosOfrecidos.java` reutiliza las tarjetas con imagen, nombre, categoría, precio y cantidad para compras. La selección y el borrador se mantienen durante la ventana por proveedor. Las líneas de productos pendientes contienen precio de venta inicial y stock mínimo. Subtotal, IVA y total se actualizan en filas separadas. La confirmación conserva la transacción original y, ante cambios de datos, recarga y pide revisar los importes en la misma ventana.
- `PanelComparacionOfertas.java` y `PanelProveedores.java` abren «Editar producto ofrecido» solo al seleccionar un pendiente. `PanelEdicionProducto.java` reutiliza el formulario para nombre, categoría, marca, descripción e imagen. `ProductoDAO.java` comprueba permisos y que el producto siga pendiente al guardar. Inventario conserva su edición actual. El formulario de precio en `DialogoOfertas.java` muestra «Guardar».
- Maven compiló con Java 17. No se requiere SQL. Pendiente desde Main.

1. Abrir «Realizar Compra», cambiar el tamaño, elegir proveedor y agregar varias tarjetas. Revisar cantidades, líneas y totales, incluido bajar una cantidad a cero y volver al proveedor tras alternar.
2. Seleccionar un pendiente, completar el precio de venta y stock mínimo en la línea y comprobar que la compra queda en el historial.
3. Seleccionar un activo y un pendiente en «Productos Ofrecidos» y comprobar cuándo se habilita la edición. Guardar un cambio de ficha pendiente y revisar el botón «Guardar» en la edición de precio.

## 7 de diciembre de 2026 · Paginación de Catálogo

`PanelCatalogo.java` muestra hasta diez filas por página. La capacidad es de 20 productos con dos columnas y 30 con tres. Al cambiar de ancho se conserva la página que contiene el primer producto de la vista anterior. Maven compiló con Java 17. Desde Main queda comprobar que un catálogo dentro del límite usa una página con desplazamiento y que al excederlo aparece la siguiente.

## 8 de diciembre de 2026 · Historial de Compras de Empleado

- `PanelCompras.java` reutiliza el título empresarial, el degradado de cabeceras y las superficies redondeadas de Inventario, Categorías y Marcas. La altura del listado se ajusta a los resultados y a la ventana. El botón «Ver Detalle» abre los datos de la compra y la tabla de productos con el subtotal, IVA y total históricos.
- `SelectorFecha.java` incorpora un calendario emergente reutilizable en los filtros «Desde» y «Hasta». Abre en el mes de la fecha escrita o en el actual si el campo está vacío o es inválido. Se puede recorrer meses, elegir hoy o quitar una fecha. La selección aplica el filtro y se conserva la entrada manual AAAA-MM-DD. Ambos componentes usan los colores del modo activo.
- Verificación. `mvn -o -B -ntp verify` compiló 102 archivos con Java 17 y generó el JAR. No se requieren cambios de SQL ni de dependencias. La revisión visual con datos locales está pendiente desde `bitybyte.Main`.

1. En Empleado, abrir «Historial de Compras» en ambos temas y cambiar el ancho y alto de la ventana. Comprobar que la tabla ocupe solo el espacio necesario y se desplace con muchos registros.
2. Filtrar por proveedor y elegir las fechas con ambos calendarios. Cambiar de mes, probar «Hoy», quitar una fecha y verificar el rechazo de un rango invertido. Abrir el historial desde «Compras Recientes» y comprobar que herede el período.
3. Seleccionar una compra y abrir «Ver Detalle». Revisar la cabecera redondeada, el desplazamiento de las líneas y la coincidencia de los importes con el registro histórico.

### Ajustes del historial y acceso directo desde Inventario

- `PanelCompras.java` retira «Filtrar» porque la selección de proveedor, el calendario y Enter en una fecha escrita ya aplican los filtros. «Ver Detalle» muestra el código y el nombre del empleado devuelto por la consulta existente de `CompraDAO.java` con los datos de `PERSONA`.
- `PanelInventario.java` agrega «Descontinuar» junto a «Editar Producto». Se habilita al seleccionar un producto activo y usa el degradado azul con hover rojo de `BotonDegradado.java`. La advertencia tiene «Cancelar» y «Confirmar». La confirmación reutiliza el guardado autorizado de la ficha con el estado descontinuado y recarga el listado.
- Maven verificó la compilación con Java 17. No se necesitan scripts ni cambios de esquema. Desde Main queda revisar el nombre del empleado en una compra, filtrar con el calendario y Enter, y cancelar y luego confirmar con un producto de prueba en Inventario. Comprobar que después de confirmar la fila muestre «Descontinuado» y el botón se deshabilite.

- Se corrigió el repintado de las esquinas en el listado y «Ver Detalle» del Historial de Compras. La superficie compartida aplica el recorte también al repintar sus controles hijos y conserva el recorte durante el desplazamiento. Maven verificó la compilación con Java 17. Queda comprobar desde Main al abrir las dos tablas, seleccionar filas y desplazarse sin redimensionar.

### Respuesta del menú durante la carga de compras

`PanelCompras.java` prepara los totales en el trabajador de fondo, sustituye la lista de proveedores en una operación y actualiza el listado con un solo evento de tabla. Si la sección queda oculta durante la carga, difiere el filtrado y ordenamiento hasta volver a mostrarla. La consulta por proveedor sigue en segundo plano. Clientes, Pedidos, Proveedores y Mis Compras de Cliente todavía insertan filas individualmente y pueden mostrar pausas con muchos resultados. Maven verificó la compilación con Java 17. Queda pendiente medir la navegación desde Main mientras carga un historial con muchos registros y comprobar el detalle después de ordenar por fecha o importe.

## 8 de diciembre de 2026 · Pedidos y Empleados

- Los listados de `PanelPedidos.java` y `PanelEmpleados.java` comparten desde `EstiloGestionEmpleado.java` el encabezado empresarial, la tabla adaptable de esquinas redondeadas, los controles y los botones de acción. Se retiraron los mensajes que pedían seleccionar una fila. Las tablas reciben las filas en una sola actualización y mantienen sus filtros y acciones.
- Pedidos muestra los datos del pedido, el pago y la entrega, la tabla de productos con cabecera de degradado y los importes. Conserva el botón para descargar la factura y usa una confirmación con el estilo empresarial al avanzar el estado.
- Empleados adapta la búsqueda por cédula para el alta, el registro y la edición de datos personales, la asignación de rol y las confirmaciones de activación o desactivación. Los avisos de validación del formulario se muestran dentro del cuadro. `VentanaEmpleado.java` aplica los cambios entre tema claro y oscuro a ambos paneles.
- `mvn -o -B -ntp verify` compiló 103 fuentes con Java 17 y generó el JAR. No se requiere ejecutar SQL. La comprobación visual y funcional con registros de prueba queda pendiente desde `bitybyte.Main`.

1. Desde Resumen, abrir Pedidos pendientes. Cambiar filtros y tamaño en ambos temas. Abrir un detalle, revisar la tabla y guardar un PDF. Con un registro de prueba, cancelar y luego confirmar el avance de estado.
2. En Empleados, verificar el alta con una cédula nueva y con una persona ya registrada, y abrir la edición de una ficha existente. Revisar que los campos y avisos se lean en ambos temas.
3. Con un empleado de prueba, comprobar la asignación de rol y las acciones de desactivar y activar respetando los permisos de la sesión.

Clientes, Finanzas y Estadísticas quedan para la etapa final según el orden indicado por el usuario.

- Se reservó la altura completa de los botones del listado de Pedidos incluso con tablas largas. Se quitaron los textos emergentes de celdas y mensajes inferiores en Pedidos, Empleados e Historial de Compras. Maven verificó Java 17. Queda revisar desde Main la altura de los botones en una ventana baja y dejar el cursor sobre una fila tras abrir o cerrar un cuadro en cada sección.

- El menú lateral muestra, en este orden, Clientes, Empleados, Pedidos en Línea, Movimientos Financieros y Estadísticas. Los textos se ajustan al ancho de la barra; los accesos y permisos usan los mismos identificadores. Maven compiló con Java 17. Queda comprobar el orden y la legibilidad del rótulo más largo desde Main con la ventana al ancho mínimo.

- Se unificó la altura mínima de las acciones bajo las tablas de Empleado, en particular Inventario, Categorías, Marcas, Proveedores e Historial de Compras. Los botones de degradado ajustan su texto al cambiar el ancho o el rótulo. Pedidos usa el título «Gestión de Pedidos en Línea» con una fuente de respaldo si Technoma carece de algún carácter. `mvn -o -B -ntp verify` compiló con Java 17. Pendiente comprobar desde Main los botones y el título con la ventana al tamaño mínimo, especialmente con tablas que tengan desplazamiento.

- Se compactaron los filtros de Inventario, se retiró su subtítulo y se movió el conteo debajo del listado. Los filtros de los listados rediseñados comparten una altura de 38 px y las acciones bajo las tablas de Empleado usan 54 px de alto con anchos propios. Se conservaron las dimensiones de Proveedores. El título «Gestión de Pedidos en Línea» usa Technoma con Inter solo para los caracteres que carecen de glifo en Technoma. Maven verificó Java 17. Desde Main queda comprobar el conteo al filtrar, comparar las filas de botones y revisar las tildes del título en ambos temas.

## Empleado · Ventas y Pedidos

- «Ventas y Pedidos» reúne pedidos en línea y ventas locales por fecha descendente. El título «Gestion de Ventas y Pedidos» usa Technoma. Se añadió el filtro de tipo y el listado muestra un guion para el estado de una venta local. Filtrar por estado aplica solo a los pedidos; al escoger «Local», el control de estado se limpia y se deshabilita. El acceso desde Pedidos Pendientes del Resumen preselecciona «En línea» y «Empaquetándose».
- «Ver Detalle» permite consultar ambas modalidades y guardar la factura en PDF. El detalle local muestra el empleado que registró la operación. El cambio de estado se mantiene disponible para pedidos con una transición permitida. `VentaLocalDAO` verifica el permiso existente `CONSULTAR_INFORMACION_COMERCIAL` para el listado y el detalle y reutiliza la lectura de comprobantes de `VentaDAO`. Se conserva el permiso `GESTIONAR_PEDIDOS` para la consulta y el avance de pedidos. No se requiere ejecutar SQL.
- Maven verificó la compilación con Java 17. Desde Main, comprobar un registro de cada modalidad, el filtro de tipo y estado, la descarga de ambas facturas y el acceso desde Pedidos Pendientes. Confirmar que la venta local muestra «—» y que su botón de estado permanece deshabilitado. La comprobación con datos reales queda pendiente.

## Empleado · Tasas de IVA

- `PanelTasasIVA.java` usa el encabezado Technoma, el botón «Actualizar» en la parte superior, la tabla ajustable y redondeada con cabecera de degradado y «Nueva Tasa» debajo. Mantiene la fecha del servidor y la vigencia de cada registro. El listado actualiza todas sus filas en una sola operación.
- El formulario de tamaño fijo, los avisos de validación y la confirmación siguen el estilo empresarial en ambos temas. El inicio de vigencia reutiliza `SelectorFecha`, acepta entrada manual y conserva como fecha inicial el día siguiente al del servidor. El guardado conserva las validaciones, permisos y transacciones de `TasaIVADAO`.
- Maven verificó con Java 17. Desde Main, revisar el listado al reducir la ventana y alternar el tema. Abrir «Nueva Tasa», elegir una fecha, probar un dato inválido y cancelar la confirmación. En la base de prueba, registrar un período futuro y comprobar el estado «Programada» y los límites de vigencia. No se requiere SQL.

## 9 de diciembre de 2026 · Clientes y Nueva Venta

- `PanelClientes.java` presenta el listado y el detalle en dos columnas con proporción 62/38, sin divisor arrastrable y con desplazamiento de contenido. La búsqueda se ejecuta con Enter solo para una cédula de diez dígitos. Un cliente encontrado queda como única fila seleccionada; si no hay resultados se muestra el mensaje en la tabla y se habilita «Registrar Cliente». «Ver Todos» limpia el campo y carga el listado completo. La selección directa de la tabla habilita historial y venta, y las celdas no tienen cuadros emergentes.
- «Historial de Ventas» abre «Ventas y Pedidos» con un filtro exacto de cédula. «Nueva Venta» está en Clientes y al final de las opciones del menú lateral para los roles con permiso de registrar ventas. El acceso lateral solicita la cédula y abre la venta cuando hay un cliente registrado; de lo contrario, lleva a su registro en Clientes.
- El alta y `DialogoVentaLocal.java` comparten el estilo empresarial en ambos temas. Se conservan los datos precargados del comprador, las líneas, las cantidades, el medio de pago, la confirmación y el guardado de factura. Tras confirmar, se reutiliza la vista previa de PDF. Tasas de IVA muestra «Fecha actual» con el mismo valor de antes.
- Maven verificó Java 17. No se requieren scripts de base de datos. Queda probar desde Main una cédula incompleta, una registrada y una sin cliente, la selección directa y «Ver Todos». Revisar el filtro exacto del historial, el alto y ancho de ambos paneles en claro y oscuro, y realizar una venta de prueba desde el acceso lateral con un rol autorizado.

### Ajuste del diálogo Nueva Venta

- Los datos del cliente y los controles de producto usan filas independientes. Cantidad y «Agregar o Actualizar» tienen columnas propias con separación fija. La tabla cede espacio al reducir la ventana y el resumen de importes queda por debajo de los métodos de pago.
- `OpcionPago.java` comparte las tarjetas de Cliente y Empleado. La venta presencial muestra las seis opciones actuales en una fila con imagen, nombre y selección visible. Efectivo tiene su propio icono. La opción se conserva al actualizar si el método sigue disponible. Cliente conserva su distribución y excluye Efectivo.
- `mvn -o -B -ntp verify` compiló con Java 17. Desde Main queda revisar la separación de cantidad y botón al reducir la ventana, seleccionar distintos métodos y comprobar su retención al actualizar, en ambos temas. No se requieren cambios de SQL.

- Nueva Venta alinea Subtotal, IVA y Total a la izquierda en la misma fila que los botones. El estilo empresarial aplica el color de borde a los controles que lo admiten y al contenedor del selector de cantidad, porque Swing retira el borde de su campo interno. Maven compiló con Java 17. Desde Main queda comprobar el pie de la venta a distintos anchos y revisar la consola al abrir el diálogo en ambos temas.

## 9 de diciembre de 2026 · Ajustes de Nueva Venta y alta de empleados

La cédula del acceso lateral a Nueva Venta acepta hasta diez dígitos numéricos. El código de empleado se muestra automáticamente en modo de solo lectura y se asigna de forma definitiva al guardar. Los campos de contraseña y confirmación del alta se pueden mostrar u ocultar. Maven verificó la compilación con Java 17. Desde Main queda comprobar el filtro, el código definitivo y ambos controles de contraseña.

## 9 de diciembre de 2026 · Movimientos Financieros

- El listado usa el título Technoma, el selector «Ver», dos calendarios reutilizados, los botones de consulta y cuatro tarjetas adaptables. La tabla usa la cabecera empresarial redondeada y permite ordenar por fecha, referencia e importe.
- Entrar desde el menú lateral consulta desde el primer día del mes hasta hoy, con la zona de Guayaquil y «Todos los movimientos». «Limpiar» vuelve a esos valores. El acceso desde Resumen conserva las fechas y «Solo ventas». Las tarjetas calculan el conjunto del período y el filtro de movimiento se aplica a las filas.
- Categorías permite diez filas por página y adapta el texto al ancho de las tarjetas. Inventario, catálogo y comparación de ofertas contienen los selectores para que un nombre largo no invada el control vecino. El cierre de sesión de Empleado está disponible desde el perfil y la barra lateral.
- `mvn -o -B -ntp verify` compiló con Java 17. Desde Main queda abrir Finanzas desde el menú y Resumen para comprobar ambos períodos, usar los calendarios y reducir la ventana en ambos temas. En Inventario y Categorías queda revisar un nombre de categoría largo y la paginación al cambiar el ancho. En Empleado queda comprobar el cierre de sesión desde ambas ubicaciones. No se requiere SQL.

## 9 de diciembre de 2026 · Estadísticas Comerciales y Financieras

- Conserva los reportes «Por mes», «Métodos de pago» y «Productos más vendidos». La pestaña activa tiene texto y subrayado celeste. Las tablas usan la cabecera empresarial, esquinas redondeadas y altura adaptable a las filas, con desplazamiento cuando la ventana es más baja. El diseño responde al tema claro u oscuro del perfil.
- «Limpiar» en Estadísticas y Movimientos Financieros fija el inicio del mes en la zona de Guayaquil, vacía «Hasta» y consulta desde esa fecha sin límite superior. En Finanzas también restablece «Todos los movimientos». Al entrar directamente en Finanzas se sigue consultando hasta hoy y desde Resumen se conserva el intervalo de su tarjeta.
- `mvn -o -B -ntp verify` compiló con Java 17. Desde Main queda cambiar entre los tres reportes en ambos temas, probar una fecha final explícita y después «Limpiar», y reducir y ampliar la ventana para revisar las tablas y la fila de filtros de Finanzas. No se requiere SQL.

## 9 de diciembre de 2026 · Filtros y detalle responsivos

- Empleados incorpora «Todos los estados», «Activos» e «Inactivos». El estado se puede combinar con código, cédula o nombre. La búsqueda y los filtros de Inventario aprovechan el ancho disponible con separaciones constantes.
- El detalle del catálogo aumenta la imagen conservando sus proporciones y escala los textos. El nombre, la marca y la categoría pueden ocupar varias líneas. La página conserva el desplazamiento para las ventanas bajas.
- Historial de Compras reúne las compras de todos los proveedores en una consulta y carga las opciones del filtro de proveedor aparte. Antes se consultaba el historial una vez por proveedor. «Compras Recientes» obtiene desde SQL las compras de los últimos siete días, con el mismo cálculo histórico de los importes.
- Maven verificó con Java 17. Queda probar desde Main el filtro de Empleados combinado con una búsqueda, los filtros de Inventario y el detalle con ventana normal y maximizada. En Historial de Compras queda comparar el tiempo de carga con varios proveedores y verificar el filtro, el detalle y sus totales. No se requieren scripts SQL.

El detalle de producto mide el título y la marca con un ancho estable aunque aparezca la barra vertical, y pinta todas las líneas medidas. Maven verificó con Java 17. Desde Main queda abrir «SteelSeries QcK Medium» y cambiar el ancho cerca del salto de línea para comprobar que el título se vea completo y quede estable al detener el ajuste.

Tras observar nuevos recortes en el detalle, la ficha usa etiquetas Swing por línea para el título, la marca y la descripción. Los nombres largos pasan a otra línea, y la descripción abre el texto completo mediante «Ver más» cuando lo necesita. Maven verificó con Java 17. Desde Main queda abrir las fichas de Lenovo, Logitech y Xiaomi de las capturas y probarlas con la ventana al mínimo y maximizada, en claro y oscuro.

## 9 de diciembre de 2026 · Carga de imágenes

El catálogo, Categorías y las rejillas de proveedores cargan las miniaturas visibles en segundo plano. Se reutilizan las imágenes por ruta y tamaño y se conserva «Sin imagen» como estado de ausencia. Las vistas previas de importación usan una resolución reducida, con el archivo original intacto. Las dimensiones y la distribución de la interfaz se conservan.

Comprobación pendiente desde Main: filtrar y cambiar de categoría mientras se cargan fotos, abrir el detalle y volver, repetir en claro y oscuro y revisar las rejillas de proveedores. Al importar o reemplazar un JPG o PNG grande, comprobar la vista previa y la imagen al volver a entrar en la ficha. El registro de Fase 4 contiene los límites de caché, los archivos modificados y el resultado de compilación.
