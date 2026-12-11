package bitybyte.vista;

import bitybyte.enums.EstadoPedido;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BarraSuperior;
import bitybyte.vista.componentes.DialogoContrasena;
import bitybyte.vista.componentes.MenuLateral;
import bitybyte.vista.componentes.PanelMarcaAcceso;
import bitybyte.vista.paneles.PanelClasificaciones;
import bitybyte.vista.paneles.PanelClientes;
import bitybyte.vista.paneles.PanelCompras;
import bitybyte.vista.paneles.PanelEmpleados;
import bitybyte.vista.paneles.PanelEstadisticas;
import bitybyte.vista.paneles.PanelFinanzas;
import bitybyte.vista.paneles.PanelInventario;
import bitybyte.vista.paneles.PanelPedidos;
import bitybyte.vista.paneles.PanelProveedores;
import bitybyte.vista.paneles.PanelResumenEmpleado;
import bitybyte.vista.paneles.PanelTasasIVA;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import static bitybyte.enums.OperacionEmpleado.*;

public class VentanaEmpleado extends JFrame {
    private record Modulo(OperacionEmpleado permiso, Runnable cargar) {}

    private final Sesion sesion;
    private final Runnable alCerrarSesion;
    private boolean oscuro = Tema.leerModoOscuro();
    private final CardLayout layoutContenido = new CardLayout();
    private final JPanel contenido = new JPanel(layoutContenido);
    private final Map<String, Modulo> modulos = new HashMap<>();
    private final BarraSuperior barraSuperior;
    private final MenuLateral menuLateral;
    private final JPanel velo = new JPanel() {
        @Override protected void paintComponent(Graphics g) {
            g.setColor(new Color(15, 24, 50, 102));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    };
    private PanelInventario panelInventario;
    private PanelClasificaciones panelCategorias;
    private PanelClasificaciones panelMarcas;
    private PanelProveedores panelProveedores;
    private PanelCompras panelCompras;
    private PanelClientes panelClientes;
    private PanelEmpleados panelEmpleados;
    private PanelPedidos panelPedidos;
    private PanelFinanzas panelFinanzas;
    private PanelEstadisticas panelEstadisticas;
    private PanelTasasIVA panelTasasIVA;
    private PanelResumenEmpleado resumen;

    public VentanaEmpleado(Sesion sesion, Runnable alCerrarSesion) {
        if (sesion == null || !sesion.esEmpleado()) {
            throw new IllegalArgumentException("Se requiere una sesión de empleado.");
        }
        this.sesion = sesion;
        this.alCerrarSesion = Objects.requireNonNull(alCerrarSesion);

        setTitle("Bit&Byte | Empleados");
        setIconImage(PanelMarcaAcceso.iconoVentana());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(800, 500));
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1190, pantalla.width), Math.min(750, pantalla.height));
        setLocationRelativeTo(null);

        String rol = sesion.esAdministrador() ? "Administrador" : sesion.getRol().getNombre();
        barraSuperior = new BarraSuperior(sesion.getNombreCompleto(), rol,
                () -> mostrarMenu(!menuAbierto()), () -> DialogoContrasena.cambiar(this, sesion),
                () -> oscuro, this::cambiarTema, this::cerrarSesion);
        menuLateral = new MenuLateral(this::cerrarSesion);
        menuLateral.setFocusCycleRoot(true);
        menuLateral.setFocusTraversalPolicy(new LayoutFocusTraversalPolicy());
        inicializarComponentes();
        inicializarNavegacion();
        mostrarPanel("resumen");
    }

    private void inicializarComponentes() {
        JPanel principal = new JPanel(new BorderLayout());
        contenido.setBackground(Tema.paletaAcceso(oscuro).fondo());
        principal.add(barraSuperior, BorderLayout.NORTH);
        JLayeredPane centro = new JLayeredPane() {
            @Override public void doLayout() {
                contenido.setBounds(0, 0, getWidth(), getHeight());
                velo.setBounds(0, 0, getWidth(), getHeight());
                int ancho = Math.min(380, Math.max(260, getWidth() / 3));
                menuLateral.setBounds(0, 0, ancho, getHeight());
            }
        };
        velo.setOpaque(false);
        velo.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { mostrarMenu(false); }
        });
        velo.addMouseWheelListener(MouseEvent::consume);
        centro.add(contenido, JLayeredPane.DEFAULT_LAYER);
        centro.add(velo, JLayeredPane.PALETTE_LAYER);
        centro.add(menuLateral, JLayeredPane.MODAL_LAYER);
        velo.setVisible(false);
        menuLateral.setVisible(false);
        principal.add(centro, BorderLayout.CENTER);
        setContentPane(principal);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cerrarMenu");
        getRootPane().getActionMap().put("cerrarMenu", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (menuAbierto()) {
                    mostrarMenu(false);
                }
            }
        });
    }

    private void inicializarNavegacion() {
        resumen = new PanelResumenEmpleado(sesion, oscuro, this::abrirVentas,
                this::abrirPedidosPendientes, this::abrirInventario, this::abrirComprasRecientes,
                () -> mostrarPanel("clientes"), this::abrirEmpleadosSinFiltros);
        agregar("resumen", "Resumen", null, resumen, resumen::cargar);

        if (sesion.puedeRealizar(GESTIONAR_PRODUCTOS)) {
            panelInventario = new PanelInventario(sesion, oscuro);
            agregar("inventario", "Inventario", GESTIONAR_PRODUCTOS, panelInventario, panelInventario::abrirInventario);
        }
        if (sesion.puedeRealizar(GESTIONAR_CATEGORIAS_Y_MARCAS)) {
            panelCategorias = new PanelClasificaciones(sesion, PanelClasificaciones.Tipo.CATEGORIAS);
            agregar("categorias", "Categorías", GESTIONAR_CATEGORIAS_Y_MARCAS, panelCategorias,
                    panelCategorias::cargarClasificaciones);
            panelMarcas = new PanelClasificaciones(sesion, PanelClasificaciones.Tipo.MARCAS);
            agregar("marcas", "Marcas", GESTIONAR_CATEGORIAS_Y_MARCAS, panelMarcas, panelMarcas::cargarClasificaciones);
        }
        if (sesion.puedeRealizar(GESTIONAR_PROVEEDORES)) {
            panelProveedores = new PanelProveedores(sesion, oscuro);
            agregar("proveedores", "Proveedores", GESTIONAR_PROVEEDORES, panelProveedores,
                    panelProveedores::cargarProveedores);
        }
        if (sesion.puedeRealizar(GESTIONAR_COMPRAS)) {
            panelCompras = new PanelCompras(sesion, oscuro);
            agregar("compras", "Historial de Compras", GESTIONAR_COMPRAS, panelCompras, panelCompras::cargar);
        }
        if (sesion.puedeRealizar(REGISTRAR_VENTA_LOCAL)) {
            panelClientes = new PanelClientes(sesion, oscuro, this::abrirHistorialCliente);
            agregar("clientes", "Clientes", REGISTRAR_VENTA_LOCAL, panelClientes, panelClientes::abrir);
        }
        if (sesion.puedeRealizar(GESTIONAR_EMPLEADOS)) {
            panelEmpleados = new PanelEmpleados(sesion, this::volverAlLogin, oscuro);
            agregar("empleados", "Empleados", GESTIONAR_EMPLEADOS, panelEmpleados, panelEmpleados::cargar);
        }
        if (sesion.puedeRealizar(GESTIONAR_PEDIDOS)) {
            panelPedidos = new PanelPedidos(sesion, oscuro);
            agregar("pedidos", "Ventas y Pedidos", GESTIONAR_PEDIDOS, panelPedidos, panelPedidos::cargar);
        }
        if (sesion.puedeRealizar(CONSULTAR_FINANZAS)) {
            panelFinanzas = new PanelFinanzas(sesion, oscuro);
            agregar("finanzas", "Movimientos Financieros", CONSULTAR_FINANZAS, panelFinanzas, panelFinanzas::abrir);
        }
        if (sesion.puedeRealizar(CONSULTAR_ESTADISTICAS_FINANCIERAS)) {
            panelEstadisticas = new PanelEstadisticas(sesion, oscuro);
            agregar("estadisticas", "Estadísticas", CONSULTAR_ESTADISTICAS_FINANCIERAS,
                    panelEstadisticas, panelEstadisticas::consultar);
        }
        if (sesion.puedeRealizar(GESTIONAR_TASA_IVA)) {
            panelTasasIVA = new PanelTasasIVA(sesion, oscuro);
            agregar("tasasIVA", "Tasas de IVA", GESTIONAR_TASA_IVA, panelTasasIVA, panelTasasIVA::cargar);
        }
        if (panelClientes != null) {
            menuLateral.agregarAccionNuevaVenta(() -> {
                mostrarMenu(false);
                panelClientes.iniciarVentaDesdeMenu(() -> mostrarPanel("clientes", false));
            });
        }
    }

    private void agregar(String id, String titulo, OperacionEmpleado permiso, JPanel panel, Runnable cargar) {
        modulos.put(id, new Modulo(permiso, cargar));
        contenido.add(panel, id);
        menuLateral.agregarOpcion(id, titulo, () -> mostrarPanel(id));
    }

    private void mostrarPanel(String id) {
        mostrarPanel(id, true);
    }

    private void mostrarPanel(String id, boolean cargar) {
        Modulo modulo = modulos.get(id);
        if (modulo == null || (modulo.permiso() != null && !sesion.puedeRealizar(modulo.permiso()))) {
            return;
        }
        mostrarMenu(false);
        layoutContenido.show(contenido, id);
        menuLateral.seleccionar(id);
        if (cargar) {
            modulo.cargar().run();
        }
    }

    private boolean menuAbierto() {
        return menuLateral.isVisible();
    }

    private void cambiarTema() {
        oscuro = !oscuro;
        Tema.guardarModoOscuro(oscuro);
        contenido.setBackground(Tema.paletaAcceso(oscuro).fondo());
        resumen.aplicarTema(oscuro);
        if (panelCategorias != null) {
            panelCategorias.aplicarTema(oscuro);
        }
        if (panelMarcas != null) {
            panelMarcas.aplicarTema(oscuro);
        }
        if (panelProveedores != null) {
            panelProveedores.aplicarTema(oscuro);
        }
        if (panelInventario != null) {
            panelInventario.aplicarTema(oscuro);
        }
        if (panelCompras != null) {
            panelCompras.aplicarTema(oscuro);
        }
        if (panelClientes != null) {
            panelClientes.aplicarTema(oscuro);
        }
        if (panelPedidos != null) {
            panelPedidos.aplicarTema(oscuro);
        }
        if (panelEmpleados != null) {
            panelEmpleados.aplicarTema(oscuro);
        }
        if (panelTasasIVA != null) {
            panelTasasIVA.aplicarTema(oscuro);
        }
        if (panelFinanzas != null) {
            panelFinanzas.aplicarTema(oscuro);
        }
        if (panelEstadisticas != null) {
            panelEstadisticas.aplicarTema(oscuro);
        }
    }

    private void mostrarMenu(boolean abierto) {
        boolean cambia = menuAbierto() != abierto;
        velo.setVisible(abierto);
        menuLateral.setVisible(abierto);
        barraSuperior.indicarMenuAbierto(abierto);
        if (abierto) {
            menuLateral.enfocarOpcionActual();
        } else if (cambia) {
            barraSuperior.enfocarMenu();
        }
    }

    private void abrirVentas(PanelResumenEmpleado.Periodo periodo) {
        if (panelFinanzas != null) {
            mostrarPanel("finanzas", false);
            panelFinanzas.abrirVentas(periodo.desde(), periodo.hasta());
        }
    }

    private void abrirPedidosPendientes() {
        if (panelPedidos != null) {
            panelPedidos.aplicarEstado(EstadoPedido.EMPAQUETANDOSE);
            mostrarPanel("pedidos");
        }
    }

    private void abrirHistorialCliente(String cedula) {
        if (panelPedidos != null && sesion.puedeRealizar(CONSULTAR_INFORMACION_COMERCIAL)) {
            panelPedidos.aplicarCedulaCliente(cedula);
            mostrarPanel("pedidos");
        }
    }

    private void abrirInventario(boolean reabastecimiento) {
        if (panelInventario != null) {
            panelInventario.aplicarReabastecimiento(reabastecimiento);
            mostrarPanel("inventario");
        }
    }

    private void abrirEmpleadosSinFiltros() {
        if (panelEmpleados != null) {
            panelEmpleados.limpiarFiltros();
            mostrarPanel("empleados");
        }
    }

    private void abrirComprasRecientes(PanelResumenEmpleado.Periodo periodo) {
        if (panelCompras != null) {
            panelCompras.aplicarPeriodo(periodo.desde(), periodo.hasta());
            mostrarPanel("compras");
        }
    }

    private void volverAlLogin() {
        alCerrarSesion.run();
        dispose();
    }

    private void cerrarSesion() {
        if ((panelInventario != null && panelInventario.estaGuardando())
                || (panelCategorias != null && panelCategorias.estaGuardando())
                || (panelMarcas != null && panelMarcas.estaGuardando())
                || (panelProveedores != null && panelProveedores.estaGuardando())
                || (panelClientes != null && panelClientes.estaGuardando())
                || (panelEmpleados != null && panelEmpleados.estaGuardando())
                || (panelPedidos != null && panelPedidos.estaGuardando())
                || (panelTasasIVA != null && panelTasasIVA.estaGuardando())) {
            JOptionPane.showMessageDialog(this, "Espera a que finalice el guardado.",
                    "Bit&Byte", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int respuesta = JOptionPane.showConfirmDialog(this, "¿Estás seguro de que deseas cerrar sesión?",
                "Cerrar sesión", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (respuesta == JOptionPane.YES_OPTION) {
            volverAlLogin();
        }
    }

    @Override
    protected void processWindowEvent(WindowEvent evento) {
        if (evento.getID() == WindowEvent.WINDOW_CLOSING && panelInventario != null && panelInventario.estaGuardando()) {
            JOptionPane.showMessageDialog(this, "Espera a que finalice el guardado.",
                    "Bit&Byte", JOptionPane.WARNING_MESSAGE);
            return;
        }
        super.processWindowEvent(evento);
    }
}
