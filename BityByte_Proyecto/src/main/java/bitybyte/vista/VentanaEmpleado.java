package bitybyte.vista;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.vista.paneles.PanelClasificaciones;
import bitybyte.vista.paneles.PanelProveedores;
import bitybyte.vista.paneles.PanelResumenInventario;
import bitybyte.vista.paneles.PanelInventario;

import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BarraSuperior;
import bitybyte.vista.componentes.MenuLateral;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;

public class VentanaEmpleado extends JFrame {
    private PanelInventario panelInventario;
    private PanelResumenInventario panelResumenInventario;
    private PanelClasificaciones panelCategorias;
    private PanelClasificaciones panelMarcas;
    private PanelProveedores panelProveedores;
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

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setMinimumSize(new Dimension(800, 500));

        Rectangle pantalla = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        setSize(
                Math.min(1200, pantalla.width),
                Math.min(760, pantalla.height)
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

        mostrarPanel("resumen", "Resumen");
    }

    private void mostrarPanel(String id, String titulo) {

        OperacionEmpleado permiso = switch (id) {
            case "resumen", "inventario" -> OperacionEmpleado.GESTIONAR_PRODUCTOS;
            case "categorias", "marcas" -> OperacionEmpleado.GESTIONAR_CATEGORIAS_Y_MARCAS;
            case "proveedores" -> OperacionEmpleado.GESTIONAR_PROVEEDORES;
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
        }
    }


    private void cerrarSesion() {
        if ((panelInventario != null && panelInventario.estaGuardando())
                || (panelCategorias != null && panelCategorias.estaGuardando())
                || (panelMarcas != null && panelMarcas.estaGuardando())
                || (panelProveedores != null && panelProveedores.estaGuardando())) {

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

            alCerrarSesion.run();

            dispose();
        }
    }
}
