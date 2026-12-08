package bitybyte.vista.paneles;

import bitybyte.DAO.FinanzasDAO;
import bitybyte.DAO.FinanzasDAO.Movimiento;
import bitybyte.DAO.FinanzasDAO.Resumen;
import bitybyte.DAO.FinanzasDAO.Tipo;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.TarjetaEstadistica;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class PanelFinanzas extends JPanel {
    private static final String SOLO_VENTAS = "Solo ventas";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Sesion sesion;
    private final JTextField txtDesde = new JTextField(10);
    private final JTextField txtHasta = new JTextField(10);
    private final JButton btnConsultar = new JButton("Consultar");
    private final JComboBox<String> cmbTipo = new JComboBox<>();
    private final JLabel lblMensaje = new JLabel(" ");
    private final TarjetaEstadistica ingresos = new TarjetaEstadistica("Cobros", Tema.EXITO);
    private final TarjetaEstadistica gastos = new TarjetaEstadistica("Compras", Tema.PRINCIPAL);
    private final TarjetaEstadistica reembolsos = new TarjetaEstadistica("Reembolsos", Tema.ADVERTENCIA);
    private final TarjetaEstadistica diferencia = new TarjetaEstadistica("Diferencia", Tema.PRINCIPAL);

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Fecha", "Movimiento", "Referencia", "Cliente o proveedor", "Método de pago", "Monto USD"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columna) {
            return switch (columna) {
                case 2 -> Integer.class;
                case 5 -> BigDecimal.class;
                default -> String.class;
            };
        }
    };
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private boolean cargando;

    public PanelFinanzas(Sesion sesion) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_FINANZAS)) {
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
        limpiarResultados();
    }

    private void configurarVista() {
        JPanel encabezado = new JPanel(new BorderLayout(0, 8));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("Movimientos financieros");
        titulo.setFont(Tema.FUENTE_TITULO);
        encabezado.add(titulo, BorderLayout.NORTH);

        JPanel fechas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        fechas.setOpaque(false);
        JLabel desde = new JLabel("Desde");
        desde.setLabelFor(txtDesde);
        JLabel hasta = new JLabel("Hasta");
        hasta.setLabelFor(txtHasta);
        fechas.add(desde);
        fechas.add(txtDesde);
        fechas.add(hasta);
        fechas.add(txtHasta);
        Tema.aplicarBotonPrincipal(btnConsultar);
        fechas.add(btnConsultar);
        encabezado.add(fechas, BorderLayout.CENTER);

        JPanel tarjetas = new JPanel(new GridLayout(1, 4, 8, 0));
        tarjetas.setOpaque(false);
        tarjetas.add(ingresos);
        tarjetas.add(gastos);
        tarjetas.add(reembolsos);
        tarjetas.add(diferencia);
        encabezado.add(tarjetas, BorderLayout.SOUTH);
        add(encabezado, BorderLayout.NORTH);

        JTable tabla = new JTable(modelo);
        tabla.setRowSorter(filtros);
        tabla.setRowHeight(34);
        tabla.setFillsViewportHeight(true);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(135);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(160);

        JPanel lista = new JPanel(new BorderLayout(0, 8));
        lista.setOpaque(false);
        JPanel filtro = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtro.setOpaque(false);
        JLabel tipo = new JLabel("Ver");
        tipo.setLabelFor(cmbTipo);
        filtro.add(tipo);
        cmbTipo.addItem("Todos los movimientos");
        cmbTipo.addItem(SOLO_VENTAS);
        for (Tipo opcion : Tipo.values()) {
            cmbTipo.addItem(opcion.toString());
        }
        filtro.add(cmbTipo);
        JLabel formula = new JLabel("Diferencia = cobros − reembolsos − compras");
        formula.setFont(Tema.FUENTE_PEQUENA);
        filtro.add(formula);
        lista.add(filtro, BorderLayout.NORTH);
        lista.add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(lista, BorderLayout.CENTER);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        add(lblMensaje, BorderLayout.SOUTH);
        btnConsultar.addActionListener(e -> consultar());
        txtDesde.addActionListener(e -> consultar());
        txtHasta.addActionListener(e -> consultar());
        cmbTipo.addActionListener(e -> filtrar());
    }

    public void aplicarPeriodo(LocalDate desde, LocalDate hasta) {
        txtDesde.setText(desde.toString());
        txtHasta.setText(hasta.toString());
        cmbTipo.setSelectedItem(SOLO_VENTAS);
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
            mensaje("Ingresa un período válido. La fecha inicial debe ser anterior o igual a la final.", Tema.ERROR);
            return;
        }

        establecerCargando(true);
        limpiarResultados();
        mensaje("Consultando movimientos...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Resumen, Void>() {
            @Override
            protected Resumen doInBackground() throws Exception {
                return new FinanzasDAO().consultar(sesion.getIdPersona(), desde, hasta);
            }

            @Override
            protected void done() {
                try {
                    mostrar(get(), desde, hasta);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("Se interrumpió la consulta financiera.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mensaje(causa instanceof SecurityException ? causa.getMessage()
                            : "No se pudo consultar el período. Pulsa Consultar para reintentar.", Tema.ERROR);
                } finally {
                    establecerCargando(false);
                    if (!desde.toString().equals(txtDesde.getText().trim())
                            || !hasta.toString().equals(txtHasta.getText().trim())) {
                        consultar();
                    }
                }
            }
        }.execute();
    }

    private void mostrar(Resumen resumen, LocalDate desde, LocalDate hasta) {
        for (Movimiento movimiento : resumen.movimientos()) {
            modelo.addRow(new Object[]{movimiento.fecha().format(FECHA_HORA), movimiento.tipo().toString(),
                    movimiento.referencia(), movimiento.tercero(),
                    movimiento.metodo() == null ? "—" : movimiento.metodo(),
                    movimiento.monto()});
        }
        ingresos.actualizarValor(moneda(resumen.ingresos()));
        gastos.actualizarValor(moneda(resumen.gastos()));
        reembolsos.actualizarValor(moneda(resumen.reembolsos()));
        diferencia.actualizarValor(moneda(resumen.diferencia()));
        mensaje(desde + " a " + hasta + " · " + (resumen.movimientos().isEmpty()
                ? "Sin movimientos" : resumen.movimientos().size() + " movimientos en el período"), Tema.TEXTO_SECUNDARIO);
    }

    private void limpiarResultados() {
        modelo.setRowCount(0);
        ingresos.actualizarValor("—");
        gastos.actualizarValor("—");
        reembolsos.actualizarValor("—");
        diferencia.actualizarValor("—");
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

    private String moneda(BigDecimal monto) {
        return monto.signum() < 0 ? "-$" + monto.abs().toPlainString() : "$" + monto.toPlainString();
    }

    private void establecerCargando(boolean valor) {
        cargando = valor;
        txtDesde.setEnabled(!valor);
        txtHasta.setEnabled(!valor);
        btnConsultar.setEnabled(!valor);
        cmbTipo.setEnabled(!valor);
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setText(texto);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(texto);
    }
}
