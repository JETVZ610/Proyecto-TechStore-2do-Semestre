package bitybyte.vista;

import bitybyte.sesion.Sesion;
import bitybyte.modelo.inventario.Producto;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BarraTienda;
import bitybyte.vista.componentes.PanelMarcaAcceso;
import bitybyte.vista.componentes.DialogoContrasena;

import bitybyte.vista.paneles.PanelCarrito;
import bitybyte.vista.paneles.PanelCatalogo;
import bitybyte.vista.paneles.PanelPerfilCliente;
import bitybyte.vista.paneles.PanelHistorialCliente;
import bitybyte.vista.paneles.PanelInicioCliente;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;

public class VentanaClienteOnline extends JFrame {
    private PanelCarrito panelCarrito;
    private PanelCatalogo panelCatalogo;
    private PanelPerfilCliente panelPerfil;
    private PanelHistorialCliente panelHistorial;
    private final Sesion sesion;
    private final Runnable alCerrarSesion;

    private final CardLayout layoutContenido = new CardLayout();

    private final JPanel contenido =
            new JPanel(layoutContenido);

    private BarraTienda barraSuperior;
    private PanelInicioCliente panelInicio;
    private final PanelInicioCliente.Degradado barraInterior = new PanelInicioCliente.Degradado(true);
    private String nombreCliente;
    private boolean oscuro = Tema.leerModoOscuro();

    public VentanaClienteOnline(Sesion sesion,
                                Runnable alCerrarSesion) {

        if (sesion == null || !sesion.esClienteOnline()) {

            throw new IllegalArgumentException(
                    "Se requiere una sesión de cliente online.");
        }

        this.sesion = sesion;
        nombreCliente = sesion.getNombreCompleto();
        this.alCerrarSesion = Objects.requireNonNull(alCerrarSesion);

        configurarVentana();
        inicializarComponentes();
    }

    private void configurarVentana() {

        setTitle("Bit&Byte | Tienda online");
        setIconImage(PanelMarcaAcceso.iconoVentana());

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setMinimumSize(new Dimension(800, 500));

        Rectangle pantalla = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        setSize(
                Math.min(1190, pantalla.width),
                Math.min(900, pantalla.height)
        );

        setLocationRelativeTo(null);
    }

    private void inicializarComponentes() {

        JPanel contenedor = new JPanel(new BorderLayout());

        inicializarPaneles();
        barraSuperior = new BarraTienda(
                () -> mostrarPanel("inicio"), () -> abrirCatalogo(null, ""),
                () -> mostrarPanel("categorias"), texto -> abrirCatalogo(null, texto),
                () -> mostrarPanel("carrito"), () -> mostrarPanel("perfil"),
                () -> mostrarPanel("historial"), () -> DialogoContrasena.cambiar(this, sesion),
                this::cerrarSesion, () -> nombreCliente, () -> oscuro, this::cambiarTema);
        barraInterior.setLayout(new BorderLayout());
        contenedor.add(barraInterior, BorderLayout.NORTH);
        contenedor.add(contenido, BorderLayout.CENTER);
        setContentPane(contenedor);
        mostrarPanel("inicio");
    }

    private void inicializarPaneles() {

        panelCatalogo = new PanelCatalogo(sesion);
        panelCatalogo.setAlComprar(() -> mostrarPanel("carrito"));

        panelCarrito = new PanelCarrito(sesion, oscuro, this::abrirProductoDelCarrito);
        panelPerfil = new PanelPerfilCliente(sesion, oscuro,
                persona -> nombreCliente = persona.obtenerNombreCompleto());
        panelInicio = new PanelInicioCliente(oscuro,
                categoria -> abrirCatalogo(categoria.getNombre(), ""), this::abrirDestacado,
                () -> abrirCatalogo(null, ""), () -> mostrarPanel("categorias"));

        panelCatalogo.setAlCambiarCarrito(() -> {

            if (panelCarrito.isShowing()) {

                panelCarrito.cargarCarrito();
            }
        });

        contenido.add(panelCatalogo, "catalogo");

        contenido.add(panelCarrito, "carrito");
        contenido.add(panelPerfil, "perfil");
        panelHistorial = new PanelHistorialCliente(sesion, oscuro, () -> mostrarPanel("carrito"));
        contenido.add(panelHistorial, "historial");
        contenido.add(panelInicio, "inicio");
        contenido.add(panelInicio.crearListadoCategorias(), "categorias");
    }

    private void abrirCatalogo(String categoria, String busqueda) {
        mostrarPanel("catalogo");
        panelCatalogo.abrirDesdeInicio(categoria, busqueda);
    }

    private void abrirDestacado(Producto producto, ImageIcon imagen) {
        if (panelCatalogo.abrirDestacado(producto, imagen)) {
            mostrarPanel("catalogo");
        }
    }

    private void abrirProductoDelCarrito(Producto producto, ImageIcon imagen) {
        if (panelCatalogo.abrirDetalle(producto, imagen, () -> mostrarPanel("carrito"))) {
            mostrarPanel("catalogo");
        }
    }

    private void cambiarTema() {
        oscuro = !oscuro;
        Tema.guardarModoOscuro(oscuro);
        panelInicio.aplicarTema(oscuro);
        panelCatalogo.aplicarTema(oscuro);
        panelCarrito.aplicarTema(oscuro);
        panelPerfil.aplicarTema(oscuro);
        panelHistorial.aplicarTema(oscuro);
    }

    private void mostrarPanel(String id) {
        boolean inicio = "inicio".equals(id);
        barraSuperior.cerrarBusqueda();
        if (inicio && panelInicio.isShowing()) {
            panelInicio.volverArriba();
            return;
        }
        if (inicio) {
            panelInicio.integrarBarra(barraSuperior);
        } else {
            barraInterior.add(barraSuperior, BorderLayout.CENTER);
        }
        barraInterior.setVisible(!inicio);
        barraSuperior.seleccionar(id);
        layoutContenido.show(contenido, id);

        switch (id) {
            case "inicio" -> panelInicio.cargarInicio();
            case "categorias" -> panelInicio.cargarCategorias();
            case "carrito" -> panelCarrito.abrirCarrito();
            case "perfil" -> panelPerfil.abrir();
            case "historial" -> panelHistorial.cargar();
        }
        getContentPane().revalidate();
        getContentPane().repaint();
    }


    private void cerrarSesion() {

        if (panelHistorial.estaGuardando()) {
            JOptionPane.showMessageDialog(this, "Espera a que termine la operación del pedido.",
                    "Cerrar sesión", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (panelPerfil.estaGuardando()) {
            JOptionPane.showMessageDialog(this, "Espera a que termine el guardado del perfil.",
                    "Cerrar sesión", JOptionPane.WARNING_MESSAGE);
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
