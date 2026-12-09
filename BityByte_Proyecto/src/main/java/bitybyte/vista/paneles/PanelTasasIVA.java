package bitybyte.vista.paneles;

import bitybyte.DAO.TasaIVADAO;
import bitybyte.DAO.TasaIVADAO.HistorialIVA;
import bitybyte.DAO.TasaIVADAO.PeriodoIVA;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonVisual;
import bitybyte.vista.componentes.SelectorFecha;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PanelTasasIVA extends JPanel {

    private final Sesion sesion;
    private final TasaIVADAO tasaDAO = new TasaIVADAO();
    private final JButton btnActualizar = new BotonVisual("Actualizar");
    private final JButton btnNueva = EstiloGestionEmpleado.boton("Nueva Tasa", true, 172);
    private final JLabel lblMensaje = new JLabel(" ");
    private final EstiloGestionEmpleado.ModeloTabla modelo =
            new EstiloGestionEmpleado.ModeloTabla("ID", "Porcentaje", "Inicio", "Fin", "Vigencia");
    private final JTable tabla = new JTable(modelo);
    private final JScrollPane scroll = new JScrollPane(tabla);
    private final JPanel superficie = PanelInventario.tablaAjustable(tabla, scroll);

    private LocalDate fechaServidor;
    private boolean ocupado;
    private boolean guardando;
    private boolean oscuro;
    private Color tipoMensaje = Tema.TEXTO_SECUNDARIO;

    public PanelTasasIVA(Sesion sesion, boolean oscuro) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_TASA_IVA)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));
        configurarVista();
        aplicarTema(oscuro);
        actualizarControles();
    }

    private void configurarVista() {
        add(EstiloGestionEmpleado.encabezado("Tasas de IVA", btnActualizar), BorderLayout.NORTH);
        EstiloGestionEmpleado.configurarTabla(tabla, () -> oscuro, new int[]{85, 142, 203, 203, 170},
                columna -> columna >= 1 ? SwingConstants.CENTER : SwingConstants.LEFT);
        tabla.setAutoCreateRowSorter(true);
        modelo.addTableModelListener(e -> superficie.revalidate());
        add(EstiloGestionEmpleado.listado(superficie, lblMensaje, btnNueva), BorderLayout.CENTER);
        btnActualizar.addActionListener(e -> cargar());
        btnNueva.addActionListener(e -> registrar());
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        EstiloGestionEmpleado.aplicarTema(this, oscuro);
        EstiloGestionEmpleado.aplicarTemaTabla(tabla, scroll, superficie, oscuro);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(tipoMensaje, oscuro));
        repaint();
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
            mensaje(resultado == null ? "Fecha actual: " + fechaServidor : resultado,
                    resultado == null ? Tema.TEXTO_SECUNDARIO : Tema.EXITO);
        }, error -> {
            modelo.mostrar(List.of());
            fechaServidor = null;
            mensaje(resultado == null ? error : resultado + " " + error, Tema.ERROR);
        }, "No se pudo cargar el historial. Pulsa Actualizar para reintentar.", false);
    }

    private void mostrarHistorial(HistorialIVA historial) {
        fechaServidor = historial.hoy();
        List<Object[]> filas = new ArrayList<>(historial.periodos().size());
        for (PeriodoIVA periodo : historial.periodos()) {
            String estado = fechaServidor.isBefore(periodo.inicio()) ? "Programada"
                    : periodo.fin() != null && fechaServidor.isAfter(periodo.fin()) ? "Histórica" : "Vigente";
            filas.add(new Object[]{periodo.id(), periodo.porcentaje().toPlainString() + "%",
                    periodo.inicio(), periodo.fin() == null ? "Abierto" : periodo.fin(), estado});
        }
        modelo.mostrar(filas);
    }

    private void registrar() {
        if (ocupado || fechaServidor == null) {
            return;
        }

        JTextArea aviso = EstiloGestionEmpleado.texto(" ", 40);
        aviso.setRows(2);
        JTextField txtPorcentaje = new JTextField(17);
        SelectorFecha inicioFecha = new SelectorFecha("Inicio de vigencia", () -> aviso.setText(" "));
        inicioFecha.setFecha(fechaServidor.plusDays(1));
        inicioFecha.aplicarTema(oscuro);
        JPanel campos = EstiloGestionEmpleado.campos();
        EstiloGestionEmpleado.campo(campos, "Porcentaje (%)", txtPorcentaje);
        EstiloGestionEmpleado.campo(campos, "Inicio de vigencia", inicioFecha);

        JPanel formulario = new JPanel(new BorderLayout(0, 12));
        formulario.setOpaque(false);
        formulario.add(campos, BorderLayout.CENTER);
        formulario.add(aviso, BorderLayout.SOUTH);
        JButton cancelar = EstiloGestionEmpleado.boton("Cancelar", false, 150);
        JButton registrar = EstiloGestionEmpleado.boton("Registrar Tasa", true, 188);
        JDialog dialogo = EstiloGestionEmpleado.dialogo(this, "Nueva Tasa de IVA",
                formulario, oscuro, cancelar, registrar);
        aviso.setForeground(EstiloGestionEmpleado.colorMensaje(Tema.ERROR, oscuro));
        cancelar.addActionListener(e -> dialogo.dispose());
        registrar.addActionListener(e -> {
            String texto = txtPorcentaje.getText().trim().replace(',', '.');
            if (!texto.matches("[0-9]{1,2}(\\.[0-9]{1,2})?")) {
                aviso.setText("Ingresa un porcentaje de 0 a 99.99 con hasta dos decimales.");
                txtPorcentaje.requestFocusInWindow();
                return;
            }

            LocalDate inicio;
            try {
                inicio = inicioFecha.getFecha();
            } catch (DateTimeParseException fechaInvalida) {
                aviso.setText("Ingresa la fecha de inicio en formato AAAA-MM-DD.");
                return;
            }
            if (inicio == null || inicio.isBefore(fechaServidor) || inicio.getYear() > 9999) {
                aviso.setText("La fecha de inicio debe ser hoy o una fecha futura válida.");
                return;
            }

            BigDecimal porcentaje = new BigDecimal(texto);
            aviso.setText(" ");
            JTextArea resumen = EstiloGestionEmpleado.texto("¿Registrar IVA de " + porcentaje.toPlainString()
                    + "% desde " + inicio + "?\n\nLa vigencia anterior se cerrará si coincide con el nuevo período.", 42);
            if (EstiloGestionEmpleado.confirmar(dialogo, "Confirmar Tasa de IVA", resumen, "Confirmar", oscuro)) {
                dialogo.dispose();
                guardar(porcentaje, inicio);
            }
        });
        dialogo.getRootPane().setDefaultButton(registrar);
        dialogo.setResizable(false);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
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
        tipoMensaje = color;
        lblMensaje.setText(texto);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(color, oscuro));
    }

    private void actualizarControles() {
        btnActualizar.setEnabled(!ocupado);
        btnNueva.setEnabled(!ocupado && fechaServidor != null);
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
