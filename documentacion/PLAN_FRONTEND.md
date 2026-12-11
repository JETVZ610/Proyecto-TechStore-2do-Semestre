# Plan de rediseño gráfico · Bit&Byte · Fase 4

El usuario confirmó el cierre funcional y dirige el diseño de cada pantalla. El trabajo avanza por secciones, a partir de una captura, un mockup o una especificación aprobada. El 5 de diciembre de 2026 entregó la marca y autorizó comenzar por el inicio de sesión, incorporando en esa sección la base de temas y los componentes que necesita. La dirección visual toma como referencia el comercio electrónico tecnológico, con fotografías protagonistas, banners, tarjetas, navegación minimalista y una administración limpia.

## Identidad y temas

| Elemento | Valor inicial |
|---|---|
| Azul oscuro principal | `#18243D` |
| Cian tecnológico | `#0891B2` |
| Magenta secundario | `#D9468A` |
| Acción principal | `#087C99` |
| Tipografía | Inter. El título de inicio de sesión usa Technoma instalada en el sistema. |

| Uso | Claro | Oscuro |
|---|---|---|
| Fondo | `#F5F7FA` | `#111827` |
| Superficie | `#FFFFFF` | `#1F2937` |
| Encabezado oscuro | Según la especificación aprobada | `#18243D` |
| Texto principal | `#172033` | `#F1F5F9` |
| Texto secundario | `#64748B` | `#94A3B8` |
| Bordes | `#DCE3EC` | `#374151` |

Centralizar ambos temas en `Tema`, las propiedades de FlatLaf y los componentes compartidos. Recordar la preferencia local entre ejecuciones. Al cambiar de tema, actualizar las ventanas y sus controles, diálogos, tablas, iconos y componentes personalizados manteniendo la sesión, los datos introducidos y el estado de la vista. Compartir las mismas clases en ambos modos. Mantener iconos lineales, bordes moderadamente redondeados, espaciado uniforme y animaciones breves solo cuando tengan una función.

## Tecnologías y recursos

- Java 17, Swing/AWT y FlatLaf son la base. Se autorizan FlatLaf Extras, FlatLaf Fonts Inter, MigLayout Swing, Java 2D, Graphics2D e iconos Lucide SVG. XChart se reserva para gráficos financieros cuando corresponda. Swing Toast Notifications, Swing Modal Dialog y Swing Datetime Picker se considerarán si una sección justifica su uso.
- Antes de incorporar una dependencia, verificar en fuentes oficiales su disponibilidad, versión, licencia, compatibilidad con Java 17 y FlatLaf, y necesidad para el diseño aprobado. Implementar la interfaz principal con Swing y excluir JavaFX, HTML/CSS web, JavaScript, Electron, WebView y frameworks web.
- Usar logotipos, isotipos, iconos propios, fotografías e ilustraciones proporcionados o aprobados por el usuario. Guardar los recursos nuevos en `src/main/resources` y cargarlos desde el classpath o mediante rutas relativas. Usar `FlatSVGIcon` para SVG compatibles e `ImageIO` o `ImageIcon` para PNG y JPG.
- Separar los recursos decorativos de las fotografías de productos. Conservar el mecanismo de selección, guardado y visualización de fotografías y las referencias existentes en SQL Server. Los banners pueden incorporar fotografías prediseñadas. Textos funcionales, controles y enlaces se construyen como componentes Swing.

## Orden de implementación

| Orden | Sección | Punto de partida en el código |
|---|---|---|
| 1 | Identidad visual, recursos y temas | `Tema` y recursos gráficos |
| 2 | Componentes reutilizables | Botones, formularios, tablas, tarjetas, notificaciones, diálogos y estados |
| 3 | Inicio de sesión | `VentanaLogin` |
| 4 | Registro y recuperación de cuentas | `DialogoRegistroClienteOnline`, `FormularioPersona` y `DialogoContrasena` |
| 5 | Navegación administrativa | `VentanaEmpleado`, `MenuLateral`, `BarraSuperior` y resumen |
| 6 | Inventario, categorías y marcas | Paneles de inventario, registro y clasificaciones |
| 7 | Proveedores y compras | `PanelProveedores` y diálogos de ofertas, compra e historial |
| 8 | Clientes y empleados | `PanelClientes` y `PanelEmpleados` |
| 9 | Ventas presenciales | `DialogoVentaLocal` y comprobantes |
| 10 | Gestión de pedidos | `PanelPedidos` |
| 11 | Finanzas | `PanelFinanzas`, `PanelEstadisticas` y `PanelTasasIVA` |
| 12 | Inicio y navegación del cliente online | `VentanaClienteOnline` y navegación compartida |
| 13 | Catálogo y detalle de productos | `PanelCatalogo`, `TarjetaProducto` y `PanelDetalleProducto` |
| 14 | Carrito y confirmación | `PanelCarrito` y `DialogoConfirmarPedido` |
| 15 | Historial, facturas y perfil | `PanelHistorialCliente`, exportación y `PanelPerfilCliente` |
| 16 | Validación visual y funcional | Ambos temas desde `bitybyte.Main` |

## Implementación y aceptación por sección

1. Partir de la referencia aprobada por el usuario. Consultar antes de resolver decisiones visuales importantes. Si un detalle requiere una alternativa, explicarla y acordarla antes de implementarla.
2. Mantener los listeners, eventos, operaciones, validaciones y datos reales de las pantallas. Conservar `CardLayout` y `SwingWorker` donde se usan. Cualquier excepción fuera de presentación requiere aprobación previa. Los DAO, SQL, transacciones, cálculos, autenticación y permisos quedan fuera del alcance. Durante el rediseño se usa la base de prueba existente.
3. Usar administradores de distribución adecuados, incluido MigLayout donde aporte valor, y mantener el EDT libre de operaciones lentas. Revisar ambos temas a 1440 × 900 y 1366 × 768 y con escalado de Windows. Comprobar contraste, legibilidad, foco visible, navegación por teclado y estados deshabilitados, de carga, vacío y error según corresponda.
4. Compilar cuando sea posible, registrar cambios en [PROGRESO_FRONTEND.md](PROGRESO_FRONTEND.md) y dejar pasos de comprobación desde `Main`. El usuario revisa ambos temas, aprueba los resultados y controla Git. La siguiente sección comienza con su autorización.
