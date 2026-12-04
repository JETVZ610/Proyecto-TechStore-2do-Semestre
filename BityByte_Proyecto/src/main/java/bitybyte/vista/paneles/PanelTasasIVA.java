package bitybyte.vista.paneles;

import bitybyte.DAO.TasaIVADAO;
import bitybyte.DAO.TasaIVADAO.HistorialIVA;
import bitybyte.DAO.TasaIVADAO.PeriodoIVA;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PanelTasasIVA extends JPanel {

    private final Sesion sesion;
    private final TasaIVADAO tasaDAO = new TasaIVADAO();
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnNueva = new JButton("Registrar tasa");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"ID", "Porcentaje", "Inicio", "Fin inclusive", "Vigencia"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };

    private LocalDate fechaServidor;
    private boolean ocupado;
    private boolean guardando;

    public PanelTasasIVA(Sesion sesion) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_TASA_IVA)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        configurarVista();
        actualizarControles();
    }

    private void configurarVista() {
        JLabel titulo = new JLabel("Tasas de IVA");
        titulo.setFont(Tema.FUENTE_TITULO);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        Tema.aplicarBotonPrincipal(btnNueva);
        acciones.add(btnActualizar);
        acciones.add(btnNueva);

        JPanel encabezado = new JPanel(new BorderLayout(8, 0));
        encabezado.setOpaque(false);
        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);
        add(encabezado, BorderLayout.NORTH);

        JTable tabla = new JTable(modelo);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(34);
        tabla.setAutoCreateRowSorter(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        add(lblMensaje, BorderLayout.SOUTH);
        btnActualizar.addActionListener(e -> cargar());
        btnNueva.addActionListener(e -> registrar());
    }

    public void cargar() {
        cargar(null);
    }

    private void cargar(String resultado) {
        if (ocupado) {
            return;
        }
        mensaje("Consultando tasas de IVA...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> tasaDAO.listarParaGestion(sesion.getIdPersona()), historial -> {
            mostrarHistorial(historial);
            mensaje(resultado == null ? "Fecha del servidor: " + fechaServidor : resultado,
                    resultado == null ? Tema.TEXTO_SECUNDARIO : Tema.EXITO);
        }, error -> {
            modelo.setRowCount(0);
            fechaServidor = null;
            mensaje(resultado == null ? error : resultado + " " + error, Tema.ERROR);
        }, "No se pudo cargar el historial. Pulsa Actualizar para reintentar.", false);
    }

    private void mostrarHistorial(HistorialIVA historial) {
        fechaServidor = historial.hoy();
        modelo.setRowCount(0);
        for (PeriodoIVA periodo : historial.periodos()) {
            String estado = fechaServidor.isBefore(periodo.inicio()) ? "Programada"
                    : periodo.fin() != null && fechaServidor.isAfter(periodo.fin()) ? "Histórica" : "Vigente";
            modelo.addRow(new Object[]{periodo.id(), periodo.porcentaje().toPlainString() + "%",
                    periodo.inicio(), periodo.fin() == null ? "Abierto" : periodo.fin(), estado});
        }
    }

    private void registrar() {
        if (ocupado || fechaServidor == null) {
            return;
        }

        JTextField txtPorcentaje = new JTextField(12);
        JTextField txtInicio = new JTextField(fechaServidor.plusDays(1).toString(), 12);
        JPanel campos = new JPanel(new GridLayout(0, 2, 8, 6));
        agregarCampo(campos, "Porcentaje (%)", txtPorcentaje);
        agregarCampo(campos, "Inicio (AAAA-MM-DD)", txtInicio);

        while (JOptionPane.showConfirmDialog(this, campos, "Registrar tasa de IVA",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String texto = txtPorcentaje.getText().trim().replace(',', '.');
            if (!texto.matches("[0-9]{1,2}(\\.[0-9]{1,2})?")) {
                mostrarErrorFormulario("Ingresa un porcentaje de 0 a 99.99 con hasta dos decimales.");
                continue;
            }

            LocalDate inicio;
            try {
                inicio = LocalDate.parse(txtInicio.getText().trim());
            } catch (DateTimeParseException e) {
                mostrarErrorFormulario("Ingresa la fecha de inicio en formato AAAA-MM-DD.");
                continue;
            }
            if (inicio.isBefore(fechaServidor) || inicio.getYear() > 9999) {
                mostrarErrorFormulario("La fecha de inicio debe ser hoy o una fecha futura válida.");
                continue;
            }

            BigDecimal porcentaje = new BigDecimal(texto);
            if (JOptionPane.showConfirmDialog(this, "¿Registrar IVA de " + porcentaje.toPlainString()
                    + "% desde " + inicio + "?\nLa vigencia anterior se cerrará si coincide con el nuevo período.",
                    "Confirmar tasa de IVA", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                guardar(porcentaje, inicio);
                return;
            }
        }
    }

    private void agregarCampo(JPanel panel, String nombre, JComponent campo) {
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setLabelFor(campo);
        panel.add(etiqueta);
        panel.add(campo);
    }

    private void mostrarErrorFormulario(String texto) {
        JOptionPane.showMessageDialog(this, texto, "Registrar tasa de IVA", JOptionPane.WARNING_MESSAGE);
    }

    private void guardar(BigDecimal porcentaje, LocalDate inicio) {
        mensaje("Registrando tasa de IVA...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> {
            tasaDAO.registrarTasa(sesion.getIdPersona(), porcentaje, inicio);
            return null;
        }, resultado -> cargar("Tasa registrada."),
                error -> mensaje(error, Tema.ERROR),
                "No se pudo confirmar el guardado. Actualiza el historial antes de reintentar.", true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar,
                              Consumer<String> alFallar, String fallo, boolean escritura) {
        ocupado = true;
        guardando = escritura;
        actualizarControles();
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override
            protected void done() {
                ocupado = false;
                guardando = false;
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    alFallar.accept(fallo);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    alFallar.accept(causa instanceof SecurityException || causa instanceof IllegalStateException
                            || causa instanceof IllegalArgumentException ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setText(texto);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(texto);
    }

    private void actualizarControles() {
        btnActualizar.setEnabled(!ocupado);
        btnNueva.setEnabled(!ocupado && fechaServidor != null);
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
