package bitybyte.vista.paneles;

import bitybyte.DAO.FinanzasDAO;
import bitybyte.DAO.FinanzasDAO.Movimiento;
import bitybyte.DAO.FinanzasDAO.Resumen;
import bitybyte.DAO.FinanzasDAO.Tipo;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.TarjetaEstadistica;
import bitybyte.vista.paneles.FiltroPeriodoEmpleado.Periodo;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class PanelFinanzas extends JPanel {
    private static final String SOLO_VENTAS = "Solo ventas";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Sesion sesion;
    private final JComboBox<String> cmbTipo = new JComboBox<>();
    private final FiltroPeriodoEmpleado filtroPeriodo = new FiltroPeriodoEmpleado(cmbTipo, this::consultar);
    private final JLabel lblMensaje = new JLabel(" ");
    private final TarjetaEstadistica ingresos = new TarjetaEstadistica("Cobros", "");
    private final TarjetaEstadistica gastos = new TarjetaEstadistica("Compras", "");
    private final TarjetaEstadistica reembolsos = new TarjetaEstadistica("Reembolsos", "");
    private final TarjetaEstadistica diferencia = new TarjetaEstadistica("Diferencia", "= Cobros − Reembolsos − Compras");
    private final List<TarjetaEstadistica> importes = List.of(ingresos, gastos, reembolsos, diferencia);
    private final JPanel tarjetas = new JPanel();
    private final ModeloMovimientos modelo = new ModeloMovimientos();
    private final TableRowSorter<ModeloMovimientos> filtros = new TableRowSorter<>(modelo);
    private final JTable tabla = new JTable(modelo);
    private final JScrollPane scroll = new JScrollPane(tabla);
    private final PanelInventario.Superficie superficie = PanelInventario.tablaAjustable(tabla, scroll);
    private Color tipoMensaje = Tema.TEXTO_SECUNDARIO;
    private boolean oscuro;
    private boolean cargando;

    public PanelFinanzas(Sesion sesion, boolean oscuro) {
        super(new BorderLayout(0, 14));
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_FINANZAS)) {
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
        encabezado.add(PanelInventario.titulo("Movimientos Financieros", 32), BorderLayout.NORTH);
        encabezado.add(filtroPeriodo, BorderLayout.CENTER);
        encabezado.add(crearTarjetas(), BorderLayout.SOUTH);
        add(encabezado, BorderLayout.NORTH);

        EstiloGestionEmpleado.configurarTabla(tabla, () -> oscuro, new int[]{158, 215, 105, 270, 160, 125},
                columna -> columna == 5 ? SwingConstants.RIGHT : SwingConstants.LEFT);
        TableColumn fecha = tabla.getColumnModel().getColumn(0);
        var rendererFecha = fecha.getCellRenderer();
        fecha.setCellRenderer((t, valor, seleccionado, foco, fila, columna) -> rendererFecha
                .getTableCellRendererComponent(t, ((LocalDateTime) valor).format(FECHA_HORA),
                        seleccionado, foco, fila, columna));
        TableColumn monto = tabla.getColumnModel().getColumn(5);
        var rendererMonto = monto.getCellRenderer();
        monto.setCellRenderer((t, valor, seleccionado, foco, fila, columna) -> rendererMonto
                .getTableCellRendererComponent(t, moneda((BigDecimal) valor), seleccionado, foco, fila, columna));
        tabla.setRowSorter(filtros);
        add(superficie, BorderLayout.CENTER);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        add(lblMensaje, BorderLayout.SOUTH);
        cmbTipo.addItem("Todos los movimientos");
        cmbTipo.addItem(SOLO_VENTAS);
        for (Tipo opcion : Tipo.values()) {
            cmbTipo.addItem(opcion.toString());
        }
        cmbTipo.addActionListener(e -> filtrar());
    }

    private JPanel crearTarjetas() {
        GridLayout distribucion = new GridLayout(0, 4, 10, 10);
        tarjetas.setLayout(distribucion);
        tarjetas.setOpaque(false);
        for (TarjetaEstadistica importe : importes) {
            JPanel tarjeta = new PanelInventario.Superficie();
            tarjeta.setLayout(new BorderLayout());
            tarjeta.add(importe);
            tarjetas.add(tarjeta);
        }
        tarjetas.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int columnas = tarjetas.getWidth() < 690 ? 2 : 4;
                if (columnas != distribucion.getColumns()) {
                    distribucion.setColumns(columnas);
                    tarjetas.revalidate();
                }
            }
        });
        return tarjetas;
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        EstiloGestionEmpleado.aplicarTema(this, oscuro);
        EstiloGestionEmpleado.aplicarTemaTabla(tabla, scroll, superficie, oscuro);
        filtroPeriodo.aplicarTema(oscuro);
        importes.forEach(tarjeta -> tarjeta.aplicarTema(oscuro));
        for (Component tarjeta : tarjetas.getComponents()) {
            tarjeta.setBackground(PanelInventario.fondoTarjeta(oscuro));
        }
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(tipoMensaje, oscuro));
        repaint();
    }

    public void abrir() {
        filtroPeriodo.establecerMesActual();
        cmbTipo.setSelectedIndex(0);
        consultar();
    }

    public void abrirVentas(LocalDate desde, LocalDate hasta) {
        filtroPeriodo.fijarPeriodo(desde, hasta);
        cmbTipo.setSelectedItem(SOLO_VENTAS);
        consultar();
    }

    private void consultar() {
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
        modelo.mostrar(List.of());
        importes.forEach(tarjeta -> tarjeta.actualizarValor("—"));
        mensaje("Consultando movimientos...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Resumen, Void>() {
            @Override
            protected Resumen doInBackground() throws Exception {
                return new FinanzasDAO().consultar(sesion.getIdPersona(), periodo.desde(), periodo.hastaConsulta());
            }

            @Override
            protected void done() {
                boolean vigente = periodo.equals(filtroPeriodo.leerPeriodo());
                try {
                    Resumen resultado = get();
                    if (vigente) {
                        mostrar(resultado, periodo);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("Se interrumpió la consulta financiera.", Tema.ERROR);
                } catch (ExecutionException e) {
                    if (vigente) {
                        Throwable causa = e.getCause();
                        mensaje(causa instanceof SecurityException ? causa.getMessage()
                                : "No se pudo consultar el período. Pulsa Consultar para reintentar.", Tema.ERROR);
                    }
                } finally {
                    establecerCargando(false);
                    if (!vigente) {
                        consultar();
                    }
                }
            }
        }.execute();
    }

    private void mostrar(Resumen resumen, Periodo periodo) {
        modelo.mostrar(resumen.movimientos());
        ingresos.actualizarValor(moneda(resumen.ingresos()));
        gastos.actualizarValor(moneda(resumen.gastos()));
        reembolsos.actualizarValor(moneda(resumen.reembolsos()));
        diferencia.actualizarValor(moneda(resumen.diferencia()));
        mensaje(periodo.descripcion() + " · " + (resumen.movimientos().isEmpty()
                ? "Sin movimientos" : resumen.movimientos().size() + " movimientos en el período"), Tema.TEXTO_SECUNDARIO);
    }

    private void filtrar() {
        String tipo = (String) cmbTipo.getSelectedItem();
        if (cmbTipo.getSelectedIndex() <= 0) {
            filtros.setRowFilter(null);
        } else if (SOLO_VENTAS.equals(tipo)) {
            filtros.setRowFilter(RowFilter.regexFilter("^(?:" + Pattern.quote(Tipo.VENTA_PRESENCIAL.toString())
                    + "|" + Pattern.quote(Tipo.PEDIDO.toString()) + ")$", 1));
        } else {
            filtros.setRowFilter(RowFilter.regexFilter("^" + Pattern.quote(tipo) + "$", 1));
        }
    }

    private static String moneda(BigDecimal monto) {
        return monto.signum() < 0 ? "-$" + monto.abs().toPlainString() : "$" + monto.toPlainString();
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

    private static final class ModeloMovimientos extends AbstractTableModel {
        private static final String[] COLUMNAS = {
                "Fecha", "Movimiento", "Referencia", "Cliente o Proveedor", "Método de Pago", "Monto USD"};
        private static final Class<?>[] TIPOS = {
                LocalDateTime.class, String.class, Integer.class, String.class, String.class, BigDecimal.class};
        private List<Movimiento> movimientos = List.of();

        void mostrar(List<Movimiento> movimientos) {
            this.movimientos = movimientos;
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return movimientos.size(); }
        @Override public int getColumnCount() { return COLUMNAS.length; }
        @Override public String getColumnName(int columna) { return COLUMNAS[columna]; }
        @Override public Class<?> getColumnClass(int columna) { return TIPOS[columna]; }

        @Override public Object getValueAt(int fila, int columna) {
            Movimiento movimiento = movimientos.get(fila);
            return switch (columna) {
                case 0 -> movimiento.fecha();
                case 1 -> movimiento.tipo().toString();
                case 2 -> movimiento.referencia();
                case 3 -> movimiento.tercero();
                case 4 -> movimiento.metodo() == null ? "—" : movimiento.metodo();
                case 5 -> movimiento.monto();
                default -> throw new IndexOutOfBoundsException(columna);
            };
        }
    }
}
