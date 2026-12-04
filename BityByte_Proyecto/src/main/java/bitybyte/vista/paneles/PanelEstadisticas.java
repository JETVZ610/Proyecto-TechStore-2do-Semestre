package bitybyte.vista.paneles;

import bitybyte.DAO.EstadisticasDAO;
import bitybyte.DAO.EstadisticasDAO.Mes;
import bitybyte.DAO.EstadisticasDAO.Metodo;
import bitybyte.DAO.EstadisticasDAO.ProductoVendido;
import bitybyte.DAO.EstadisticasDAO.Reporte;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ExecutionException;

public class PanelEstadisticas extends JPanel {

    private final Sesion sesion;
    private final JTextField txtDesde = new JTextField(10);
    private final JTextField txtHasta = new JTextField(10);
    private final JButton btnConsultar = new JButton("Consultar");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel meses = modelo(
            new String[]{"Mes", "Ventas locales", "Pedidos", "Cobros", "Reembolsos", "Compras", "Diferencia"},
            YearMonth.class, Long.class, Long.class, BigDecimal.class, BigDecimal.class, BigDecimal.class,
            BigDecimal.class);
    private final DefaultTableModel metodos = modelo(
            new String[]{"Método", "Cantidad de pagos", "Total cobrado"},
            String.class, Long.class, BigDecimal.class);
    private final DefaultTableModel productos = modelo(
            new String[]{"ID", "Producto", "Unidades vendidas", "Subtotal sin IVA"},
            Integer.class, String.class, Long.class, BigDecimal.class);
    private boolean cargando;

    public PanelEstadisticas(Sesion sesion) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_ESTADISTICAS_FINANCIERAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Guayaquil"));
        txtDesde.setText(hoy.withDayOfMonth(1).toString());
        txtHasta.setText(hoy.toString());
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        configurarVista();
    }

    private void configurarVista() {
        JLabel titulo = new JLabel("Estadísticas comerciales y financieras");
        titulo.setFont(Tema.FUENTE_TITULO);

        JPanel fechas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        fechas.setOpaque(false);
        agregarFecha(fechas, "Desde", txtDesde);
        agregarFecha(fechas, "Hasta", txtHasta);
        Tema.aplicarBotonPrincipal(btnConsultar);
        fechas.add(btnConsultar);

        JPanel encabezado = new JPanel(new BorderLayout(0, 8));
        encabezado.setOpaque(false);
        encabezado.add(titulo, BorderLayout.NORTH);
        encabezado.add(fechas, BorderLayout.SOUTH);
        add(encabezado, BorderLayout.NORTH);

        JTabbedPane reportes = new JTabbedPane();
        reportes.addTab("Por mes", crearReporte(meses, "USD · Diferencia = cobros − reembolsos − compras"));
        reportes.addTab("Métodos de pago", crearReporte(metodos, "Cobros originales del período en USD"));
        reportes.addTab("Productos más vendidos", crearReporte(productos,
                "Hasta 20 productos de ventas con pago vigente · Subtotal en USD"));
        add(reportes, BorderLayout.CENTER);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        add(lblMensaje, BorderLayout.SOUTH);
        btnConsultar.addActionListener(e -> consultar());
        txtDesde.addActionListener(e -> consultar());
        txtHasta.addActionListener(e -> consultar());
    }

    private void agregarFecha(JPanel panel, String texto, JTextField campo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        panel.add(etiqueta);
        panel.add(campo);
    }

    private JPanel crearReporte(DefaultTableModel modelo, String leyenda) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel nota = new JLabel(leyenda);
        nota.setFont(Tema.FUENTE_PEQUENA);
        panel.add(nota, BorderLayout.NORTH);
        JTable tabla = new JTable(modelo);
        tabla.setAutoCreateRowSorter(true);
        tabla.setRowHeight(34);
        tabla.setFillsViewportHeight(true);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        return panel;
    }

    private static DefaultTableModel modelo(String[] columnas, Class<?>... tipos) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columna) {
                return tipos[columna];
            }
        };
    }

    public void consultar() {
        if (cargando) {
            return;
        }
        LocalDate desde;
        LocalDate hasta;
        try {
            desde = LocalDate.parse(txtDesde.getText().trim());
            hasta = LocalDate.parse(txtHasta.getText().trim());
        } catch (DateTimeParseException e) {
            mensaje("Ingresa las fechas en formato AAAA-MM-DD.", Tema.ERROR);
            return;
        }
        if (desde.isAfter(hasta) || desde.getYear() < 1 || hasta.getYear() > 9999) {
            mensaje("La fecha inicial debe ser anterior o igual a la final y ambas deben ser válidas.", Tema.ERROR);
            return;
        }

        establecerCargando(true);
        meses.setRowCount(0);
        metodos.setRowCount(0);
        productos.setRowCount(0);
        mensaje("Consultando estadísticas...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Reporte, Void>() {
            @Override
            protected Reporte doInBackground() throws Exception {
                return new EstadisticasDAO().consultar(sesion.getIdPersona(), desde, hasta);
            }

            @Override
            protected void done() {
                try {
                    mostrar(get(), desde, hasta);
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

    private void mostrar(Reporte reporte, LocalDate desde, LocalDate hasta) {
        for (Mes mes : reporte.meses()) {
            meses.addRow(new Object[]{mes.periodo(), mes.ventasPresenciales(), mes.pedidos(),
                    mes.cobros(), mes.reembolsos(), mes.compras(), mes.diferencia()});
        }
        for (Metodo metodo : reporte.metodos()) {
            metodos.addRow(new Object[]{metodo.nombre(), metodo.pagos(), metodo.cobros()});
        }
        for (ProductoVendido producto : reporte.productos()) {
            productos.addRow(new Object[]{producto.id(), producto.nombre(), producto.unidades(), producto.subtotal()});
        }
        mensaje(desde + " a " + hasta + (reporte.meses().isEmpty() ? " · Sin movimientos" : ""),
                Tema.TEXTO_SECUNDARIO);
    }

    private void establecerCargando(boolean valor) {
        cargando = valor;
        txtDesde.setEnabled(!valor);
        txtHasta.setEnabled(!valor);
        btnConsultar.setEnabled(!valor);
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setText(texto);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(texto);
    }
}
