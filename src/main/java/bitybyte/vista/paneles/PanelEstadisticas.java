package bitybyte.vista.paneles;

import bitybyte.DAO.EstadisticasDAO;
import bitybyte.DAO.EstadisticasDAO.Reporte;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.paneles.EstiloGestionEmpleado.ModeloTabla;
import bitybyte.vista.paneles.FiltroPeriodoEmpleado.Periodo;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class PanelEstadisticas extends JPanel {
    private record TablaReporte(JTable tabla, JScrollPane scroll, JPanel superficie) {}

    private final Sesion sesion;
    private final FiltroPeriodoEmpleado filtroPeriodo = new FiltroPeriodoEmpleado(null, this::consultar);
    private final JTabbedPane reportes = new JTabbedPane();
    private final List<TablaReporte> tablas = new ArrayList<>();
    private final JLabel lblMensaje = new JLabel(" ");
    private final ModeloTabla meses = new ModeloTabla(
            new String[]{"Mes", "Ventas locales", "Pedidos", "Cobros", "Reembolsos", "Compras", "Diferencia"},
            YearMonth.class, Long.class, Long.class, BigDecimal.class, BigDecimal.class, BigDecimal.class,
            BigDecimal.class);
    private final ModeloTabla metodos = new ModeloTabla(
            new String[]{"Método", "Cantidad de pagos", "Total cobrado"},
            String.class, Long.class, BigDecimal.class);
    private final ModeloTabla productos = new ModeloTabla(
            new String[]{"ID", "Producto", "Unidades vendidas", "Subtotal sin IVA"},
            Integer.class, String.class, Long.class, BigDecimal.class);
    private boolean cargando;
    private boolean oscuro;
    private Color tipoMensaje = Tema.TEXTO_SECUNDARIO;

    public PanelEstadisticas(Sesion sesion, boolean oscuro) {
        super(new BorderLayout(0, 14));
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_ESTADISTICAS_FINANCIERAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));
        configurarVista();
        aplicarTema(oscuro);
    }

    private void configurarVista() {
        JPanel encabezado = new JPanel(new BorderLayout(0, 12));
        encabezado.setOpaque(false);
        encabezado.add(PanelInventario.titulo("Estadisticas Comerciales y Financieras", 30), BorderLayout.NORTH);
        encabezado.add(filtroPeriodo, BorderLayout.CENTER);
        add(encabezado, BorderLayout.NORTH);

        reportes.setFont(Tema.fuenteInter(17));
        reportes.addTab("Por mes", crearReporte(meses, "USD · Diferencia = cobros − reembolsos − compras",
                new int[]{100, 140, 100, 135, 135, 135, 135}, 1));
        reportes.addTab("Métodos de pago", crearReporte(metodos, "Cobros originales del período en USD",
                new int[]{360, 180, 180}, 1));
        reportes.addTab("Productos más vendidos", crearReporte(productos,
                "Hasta 20 productos de ventas con pago vigente · Subtotal en USD", new int[]{75, 420, 165, 155}, 2));
        add(reportes, BorderLayout.CENTER);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        add(lblMensaje, BorderLayout.SOUTH);
    }

    private JPanel crearReporte(ModeloTabla modelo, String leyenda, int[] anchos, int primeraCifra) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        JLabel nota = new JLabel(leyenda);
        nota.setFont(Tema.FUENTE_PEQUENA);
        panel.add(nota, BorderLayout.NORTH);
        JTable tabla = new JTable(modelo);
        EstiloGestionEmpleado.configurarTabla(tabla, () -> oscuro, anchos, columna ->
                columna < primeraCifra ? SwingConstants.LEFT : SwingConstants.RIGHT);
        tabla.setAutoCreateRowSorter(true);
        JScrollPane scroll = new JScrollPane(tabla);
        JPanel superficie = PanelInventario.tablaAjustable(tabla, scroll);
        modelo.addTableModelListener(e -> superficie.revalidate());
        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.add(superficie);
        cuerpo.add(Box.createVerticalGlue());
        panel.add(cuerpo, BorderLayout.CENTER);
        tablas.add(new TablaReporte(tabla, scroll, superficie));
        return panel;
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        EstiloGestionEmpleado.aplicarTema(this, oscuro);
        filtroPeriodo.aplicarTema(oscuro);
        reportes.setBackground(paleta.fondo());
        reportes.setForeground(paleta.textoSecundario());
        Color celeste = oscuro ? paleta.textoHover() : Tema.CELESTE;
        reportes.putClientProperty("FlatLaf.style", Map.of(
                "selectedForeground", paleta.textoHover(), "hoverForeground", paleta.textoHover(),
                "focusForeground", paleta.textoHover(), "underlineColor", celeste, "inactiveUnderlineColor", celeste,
                "hoverColor", paleta.fondo(), "focusColor", PanelInventario.fondoCampo(oscuro),
                "tabSelectionHeight", 2, "tabHeight", 37, "showContentSeparator", false));
        tablas.forEach(reporte -> EstiloGestionEmpleado.aplicarTemaTabla(
                reporte.tabla(), reporte.scroll(), reporte.superficie(), oscuro));
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(tipoMensaje, oscuro));
        repaint();
    }

    public void consultar() {
        if (cargando) {
            return;
        }
        Periodo periodo;
        try {
            periodo = filtroPeriodo.leerPeriodo();
        } catch (IllegalArgumentException e) {
            mensaje(e.getMessage(), Tema.ERROR);
            return;
        }

        establecerCargando(true);
        meses.mostrar(List.of());
        metodos.mostrar(List.of());
        productos.mostrar(List.of());
        mensaje("Consultando estadísticas...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Reporte, Void>() {
            @Override
            protected Reporte doInBackground() throws Exception {
                return new EstadisticasDAO().consultar(sesion.getIdPersona(), periodo.desde(), periodo.hastaConsulta());
            }

            @Override
            protected void done() {
                try {
                    mostrar(get(), periodo);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("Se interrumpió la consulta.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mensaje(causa instanceof SecurityException ? causa.getMessage()
                            : "No se pudieron consultar las estadísticas.", Tema.ERROR);
                } finally {
                    establecerCargando(false);
                }
            }
        }.execute();
    }

    private void mostrar(Reporte reporte, Periodo periodo) {
        meses.mostrar(reporte.meses().stream().map(mes -> new Object[]{mes.periodo(), mes.ventasPresenciales(),
                mes.pedidos(), mes.cobros(), mes.reembolsos(), mes.compras(), mes.diferencia()}).toList());
        metodos.mostrar(reporte.metodos().stream().map(metodo ->
                new Object[]{metodo.nombre(), metodo.pagos(), metodo.cobros()}).toList());
        productos.mostrar(reporte.productos().stream().map(producto ->
                new Object[]{producto.id(), producto.nombre(), producto.unidades(), producto.subtotal()}).toList());
        mensaje(periodo.descripcion() + (reporte.meses().isEmpty() ? " · Sin movimientos" : ""),
                Tema.TEXTO_SECUNDARIO);
    }

    private void establecerCargando(boolean valor) {
        cargando = valor;
        filtroPeriodo.habilitarControles(!valor);
    }

    private void mensaje(String texto, Color color) {
        tipoMensaje = color;
        lblMensaje.setText(texto);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(color, oscuro));
    }
}
