package bitybyte.vista;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.vista.paneles.PanelClasificaciones;
import bitybyte.vista.paneles.PanelClientes;
import bitybyte.vista.paneles.PanelEmpleados;
import bitybyte.vista.paneles.PanelPedidos;
import bitybyte.vista.paneles.PanelFinanzas;
import bitybyte.vista.paneles.PanelEstadisticas;
import bitybyte.vista.paneles.PanelTasasIVA;
import bitybyte.vista.paneles.PanelProveedores;
import bitybyte.vista.paneles.PanelResumenInventario;
import bitybyte.vista.paneles.PanelInventario;

import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BarraSuperior;
import bitybyte.vista.componentes.MenuLateral;
import bitybyte.vista.componentes.DialogoContrasena;
import bitybyte.vista.componentes.PanelMarcaAcceso;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;

public class VentanaEmpleado extends JFrame {
    private PanelInventario panelInventario;
    private PanelResumenInventario panelResumenInventario;
    private PanelClasificaciones panelCategorias;
    private PanelClasificaciones panelMarcas;
    private PanelProveedores panelProveedores;
    private PanelClientes panelClientes;
    private PanelEmpleados panelEmpleados;
    private PanelPedidos panelPedidos;
    private PanelFinanzas panelFinanzas;
    private PanelEstadisticas panelEstadisticas;
    private PanelTasasIVA panelTasasIVA;
    private final Sesion sesion;
    private final Runnable alCerrarSesion;

    private final CardLayout layoutContenido =
            new CardLayout();

    private final JPanel contenido =
            new JPanel(layoutContenido);

    private BarraSuperior barraSuperior;
    private MenuLateral menuLateral;

    public VentanaEmpleado(Sesion sesion,
                           Runnable alCerrarSesion) {

        if (sesion == null || !sesion.esEmpleado()) {

            throw new IllegalArgumentException(
                    "Se requiere una sesión de empleado.");
        }

        this.sesion = sesion;

        this.alCerrarSesion =
                Objects.requireNonNull(alCerrarSesion);

        configurarVentana();
        inicializarComponentes();
    }

    private void configurarVentana() {

        setTitle("Bit&Byte | Empleados");
        setIconImage(PanelMarcaAcceso.iconoVentana());

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setMinimumSize(new Dimension(800, 500));

        Rectangle pantalla = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        setSize(
                Math.min(1190, pantalla.width),
                Math.min(750, pantalla.height)
        );

        setLocationRelativeTo(null);
    }

    private void inicializarComponentes() {

        JPanel contenedor = new JPanel(new BorderLayout());

        barraSuperior = new BarraSuperior(
                "Inicio",
                sesion.getNombreCompleto(),
                sesion.getRol().getNombre()
        );

        menuLateral = new MenuLateral(
                "EMPLEADOS",
                this::cerrarSesion
        );

        inicializarNavegacion();
        menuLateral.agregarAccion("cambiarContrasena", "Cambiar contraseña",
                () -> DialogoContrasena.cambiar(this, sesion));

        JPanel principal = new JPanel(new BorderLayout());

        principal.add(barraSuperior, BorderLayout.NORTH);
        principal.add(contenido, BorderLayout.CENTER);

        contenedor.add(menuLateral, BorderLayout.WEST);
        contenedor.add(principal, BorderLayout.CENTER);

        setContentPane(contenedor);

    }

    private void inicializarNavegacion() {

        if (!sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)) {

            JLabel bienvenida = new JLabel(
                    "Bienvenido a Bit&Byte, " + sesion.getNombreCompleto(),
                    SwingConstants.CENTER);
            bienvenida.setFont(Tema.FUENTE_SUBTITULO);
            bienvenida.setForeground(Tema.TEXTO_PRINCIPAL);

            JPanel inicio = new JPanel(new BorderLayout());
            inicio.setBackground(Tema.FONDO);
            inicio.add(bienvenida, BorderLayout.CENTER);

            contenido.add(inicio, "inicio");
            menuLateral.agregarOpcion("inicio", "Inicio",
                    () -> mostrarPanel("inicio", "Inicio"));
            agregarClientes();
            agregarPedidos();
            agregarEmpleados();
            agregarFinanzas();
            mostrarPanel("inicio", "Inicio");
            return;
        }

        panelResumenInventario =
                new PanelResumenInventario(sesion);

        panelInventario = new PanelInventario(sesion);

        contenido.add(
                panelResumenInventario,
                "resumen"
        );

        contenido.add(
                panelInventario,
                "inventario"
        );

        menuLateral.agregarOpcion(
                "resumen",
                "Resumen",
                () -> mostrarPanel("resumen", "Resumen")
        );

        menuLateral.agregarOpcion(
                "inventario",
                "Inventario",
                () -> mostrarPanel("inventario", "Inventario")
        );

        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_CATEGORIAS_Y_MARCAS)) {
            panelCategorias = new PanelClasificaciones(sesion, PanelClasificaciones.Tipo.CATEGORIAS);
            contenido.add(panelCategorias, "categorias");
            menuLateral.agregarOpcion("categorias", "Categorías",
                    () -> mostrarPanel("categorias", "Categorías"));

            panelMarcas = new PanelClasificaciones(sesion, PanelClasificaciones.Tipo.MARCAS);
            contenido.add(panelMarcas, "marcas");
            menuLateral.agregarOpcion("marcas", "Marcas",
                    () -> mostrarPanel("marcas", "Marcas"));
        }

        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PROVEEDORES)) {
            panelProveedores = new PanelProveedores(sesion);
            contenido.add(panelProveedores, "proveedores");
            menuLateral.agregarOpcion("proveedores", "Proveedores",
                    () -> mostrarPanel("proveedores", "Proveedores"));
        }

        agregarClientes();
        agregarPedidos();
        agregarEmpleados();
        agregarFinanzas();
        mostrarPanel("resumen", "Resumen");
    }

    private void agregarClientes() {
        if (sesion.puedeRealizar(OperacionEmpleado.REGISTRAR_VENTA_LOCAL)) {
            panelClientes = new PanelClientes(sesion);
            contenido.add(panelClientes, "clientes");
            menuLateral.agregarOpcion("clientes", "Clientes",
                    () -> mostrarPanel("clientes", "Clientes"));
        }
    }

    private void agregarPedidos() {
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PEDIDOS)) {
            panelPedidos = new PanelPedidos(sesion);
            contenido.add(panelPedidos, "pedidos");
            menuLateral.agregarOpcion("pedidos", "Pedidos", () -> mostrarPanel("pedidos", "Pedidos"));
        }
    }

    private void agregarFinanzas() {
        if (sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_FINANZAS)) {
            panelFinanzas = new PanelFinanzas(sesion);
            contenido.add(panelFinanzas, "finanzas");
            menuLateral.agregarOpcion("finanzas", "Finanzas", () -> mostrarPanel("finanzas", "Finanzas"));
        }
        if (sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_ESTADISTICAS_FINANCIERAS)) {
            panelEstadisticas = new PanelEstadisticas(sesion);
            contenido.add(panelEstadisticas, "estadisticas");
            menuLateral.agregarOpcion("estadisticas", "Estadísticas",
                    () -> mostrarPanel("estadisticas", "Estadísticas"));
        }
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_TASA_IVA)) {
            panelTasasIVA = new PanelTasasIVA(sesion);
            contenido.add(panelTasasIVA, "tasasIVA");
            menuLateral.agregarOpcion("tasasIVA", "Tasas de IVA", () -> mostrarPanel("tasasIVA", "Tasas de IVA"));
        }
    }

    private void mostrarPanel(String id, String titulo) {

        OperacionEmpleado permiso = switch (id) {
            case "resumen", "inventario" -> OperacionEmpleado.GESTIONAR_PRODUCTOS;
            case "categorias", "marcas" -> OperacionEmpleado.GESTIONAR_CATEGORIAS_Y_MARCAS;
            case "proveedores" -> OperacionEmpleado.GESTIONAR_PROVEEDORES;
            case "clientes" -> OperacionEmpleado.REGISTRAR_VENTA_LOCAL;
            case "empleados" -> OperacionEmpleado.GESTIONAR_EMPLEADOS;
            case "pedidos" -> OperacionEmpleado.GESTIONAR_PEDIDOS;
            case "finanzas" -> OperacionEmpleado.CONSULTAR_FINANZAS;
            case "estadisticas" -> OperacionEmpleado.CONSULTAR_ESTADISTICAS_FINANCIERAS;
            case "tasasIVA" -> OperacionEmpleado.GESTIONAR_TASA_IVA;
            default -> null;
        };
        if (permiso != null && !sesion.puedeRealizar(permiso)) {
            return;
        }

        layoutContenido.show(contenido, id);
        menuLateral.seleccionar(id);
        barraSuperior.cambiarTitulo(titulo);

        if ("resumen".equals(id)) {

            panelResumenInventario.cargarResumen();

        } else if ("inventario".equals(id)) {

            panelInventario.abrirInventario();
        } else if ("categorias".equals(id)) {

            panelCategorias.cargarClasificaciones();

        } else if ("marcas".equals(id)) {

            panelMarcas.cargarClasificaciones();

        } else if ("proveedores".equals(id)) {

            panelProveedores.cargarProveedores();

        } else if ("empleados".equals(id)) {

            panelEmpleados.cargar();

        } else if ("pedidos".equals(id)) {

            panelPedidos.cargar();

        } else if ("finanzas".equals(id)) {

            panelFinanzas.consultar();

        } else if ("estadisticas".equals(id)) {

            panelEstadisticas.consultar();

        } else if ("tasasIVA".equals(id)) {

            panelTasasIVA.cargar();
        }
    }


    private void agregarEmpleados() {
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_EMPLEADOS)) {
            panelEmpleados = new PanelEmpleados(sesion, this::volverAlLogin);
            contenido.add(panelEmpleados, "empleados");
            menuLateral.agregarOpcion("empleados", "Empleados",
                    () -> mostrarPanel("empleados", "Empleados"));
        }
    }

    private void volverAlLogin() {
        alCerrarSesion.run();
        dispose();
    }

    private void cerrarSesion() {
        if ((panelCategorias != null && panelCategorias.estaGuardando())
                || (panelMarcas != null && panelMarcas.estaGuardando())
                || (panelProveedores != null && panelProveedores.estaGuardando())
                || (panelClientes != null && panelClientes.estaGuardando())
                || (panelEmpleados != null && panelEmpleados.estaGuardando())
                || (panelPedidos != null && panelPedidos.estaGuardando())
                || (panelTasasIVA != null && panelTasasIVA.estaGuardando())) {

            JOptionPane.showMessageDialog(
                    this,
                    "Espera a que finalice el guardado.",
                    "Bit&Byte",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        int respuesta = JOptionPane.showConfirmDialog(
                this,
                "¿Estás seguro de que deseas cerrar sesión?",
                "Cerrar sesión",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (respuesta == JOptionPane.YES_OPTION) {

            volverAlLogin();
        }
    }
}
