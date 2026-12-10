package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.ClienteDAO;
import bitybyte.DAO.ClienteDAO.Consulta;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Persona;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.FacturaPDF.Datos;
import bitybyte.utilidades.Tema;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static bitybyte.vista.paneles.EstiloGestionEmpleado.ALTO_FILTRO;
import static bitybyte.vista.paneles.EstiloGestionEmpleado.boton;

public class PanelClientes extends JPanel {
    private final Sesion sesion;
    private final Consumer<String> alAbrirHistorial;
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final JTextField txtCedula = new JTextField();
    private final JButton btnTodos = boton("Ver Todos", false, 124);
    private final JButton btnRegistrar = boton("Registrar Cliente", true, 200);
    private final JButton btnVenta = boton("Nueva Venta", true, 218);
    private final JButton btnHistorial = boton("Historial de Ventas", false, 222);
    private final JTextArea ficha = new JTextArea(9, 24);
    private final JLabel lblMensaje = new JLabel(" ");
    private final EstiloGestionEmpleado.ModeloTabla modelo = new EstiloGestionEmpleado.ModeloTabla(
            "Cédula", "Cliente", "Correo Electrónico");
    private String mensajeTabla = "";
    private final JTable tabla = new JTable(modelo) {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0 && !mensajeTabla.isEmpty()) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setFont(Tema.FUENTE_PEQUENA);
                dibujo.setColor(Tema.paletaAcceso(oscuro).textoSecundario());
                dibujo.drawString(mensajeTabla, 12, dibujo.getFontMetrics().getAscent() + 12);
                dibujo.dispose();
            }
        }
    };
    private final JScrollPane scrollTabla = new JScrollPane(tabla);
    private final JPanel cuadroTabla = PanelInventario.tablaAjustable(tabla, scrollTabla);
    private final JPanel cuadroDetalle = new PanelInventario.Superficie();
    private final JScrollPane scrollDetalle = new JScrollPane(ficha);
    private List<Persona> clientes = List.of();
    private Consulta altaPendiente;
    private String cedulaSinCliente;
    private boolean cargado;
    private boolean ocupado;
    private boolean guardando;
    private boolean oscuro;
    private Color tipoMensaje = Tema.TEXTO_SECUNDARIO;

    public PanelClientes(Sesion sesion, boolean oscuro, Consumer<String> alAbrirHistorial) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.REGISTRAR_VENTA_LOCAL)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.alAbrirHistorial = alAbrirHistorial;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));
        inicializarComponentes();
        aplicarTema(oscuro);
        actualizarControles();
    }

    private void inicializarComponentes() {
        JPanel encabezado = new JPanel(new BorderLayout(0, 8));
        encabezado.setOpaque(false);
        JPanel titulo = PanelInventario.titulo("Clientes");
        titulo.add(btnVenta, BorderLayout.EAST);
        encabezado.add(titulo, BorderLayout.NORTH);

        JPanel busqueda = new JPanel(new MigLayout("insets 0, fillx, gap 10", "[0:360:480,grow,fill][]"));
        busqueda.setOpaque(false);
        txtCedula.putClientProperty("JTextField.placeholderText", "Buscar cliente por cédula...");
        txtCedula.getAccessibleContext().setAccessibleName("Buscar cliente por cédula");
        busqueda.add(txtCedula, "wmin 0, " + ALTO_FILTRO);
        busqueda.add(btnTodos, ALTO_FILTRO);
        encabezado.add(busqueda, BorderLayout.CENTER);
        add(encabezado, BorderLayout.NORTH);

        EstiloGestionEmpleado.configurarTabla(tabla, () -> oscuro, new int[]{110, 155, 190},
                columna -> SwingConstants.LEFT);
        tabla.setAutoCreateRowSorter(true);
        modelo.addTableModelListener(e -> cuadroTabla.revalidate());
        cuadroDetalle.setLayout(new BorderLayout(0, 8));
        cuadroDetalle.setBorder(BorderFactory.createEmptyBorder(14, 15, 17, 18));
        JLabel tituloDetalle = new JLabel("Detalle de Cliente");
        tituloDetalle.setFont(Tema.FUENTE_SUBTITULO);
        cuadroDetalle.add(tituloDetalle, BorderLayout.NORTH);
        ficha.setEditable(false);
        ficha.setFocusable(false);
        ficha.setLineWrap(true);
        ficha.setWrapStyleWord(true);
        ficha.setFont(Tema.FUENTE_NORMAL);
        ficha.setOpaque(false);
        scrollDetalle.setBorder(BorderFactory.createEmptyBorder());
        scrollDetalle.getVerticalScrollBar().setUnitIncrement(18);
        cuadroDetalle.add(scrollDetalle);

        JPanel columnas = new JPanel(new MigLayout("insets 0, fill, gap 14",
                "[0:0,grow 62,fill][0:0,grow 38,fill]", "[grow,fill]"));
        columnas.setOpaque(false);
        columnas.add(cuadroTabla, "grow, wmin 0, hmax inf");
        columnas.add(cuadroDetalle, "grow, wmin 0, hmax inf");
        add(columnas, BorderLayout.CENTER);
        add(EstiloGestionEmpleado.filaAcciones(lblMensaje, btnHistorial, btnRegistrar), BorderLayout.SOUTH);

        btnTodos.addActionListener(e -> {
            txtCedula.setText("");
            cargarTodos();
        });
        txtCedula.addActionListener(e -> buscar(false));
        btnRegistrar.addActionListener(e -> registrar());
        btnVenta.addActionListener(e -> abrirVenta());
        btnHistorial.addActionListener(e -> abrirHistorial());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalle();
                actualizarControles();
            }
        });
        txtCedula.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { invalidarAlta(); }
            @Override public void removeUpdate(DocumentEvent e) { invalidarAlta(); }
            @Override public void changedUpdate(DocumentEvent e) { invalidarAlta(); }
        });
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        EstiloGestionEmpleado.aplicarTema(this, oscuro);
        EstiloGestionEmpleado.aplicarTemaTabla(tabla, scrollTabla, cuadroTabla, oscuro);
        Color fondo = Color.decode(oscuro ? "#282D35" : "#E4E4E4");
        cuadroDetalle.setBackground(fondo);
        scrollDetalle.getViewport().setBackground(fondo);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(tipoMensaje, oscuro));
        repaint();
    }

    public void abrir() {
        if (!cargado) {
            cargarTodos();
        }
    }

    private void cargarTodos() {
        if (ocupado) {
            return;
        }
        invalidarAlta();
        mostrarMensaje("Cargando clientes…", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> {
            new EmpleadoDAO().verificarPermiso(sesion.getIdPersona(), OperacionEmpleado.REGISTRAR_VENTA_LOCAL);
            return clienteDAO.listar().stream().map(cliente -> cliente.getPersona()).toList();
        }, lista -> {
            cargado = true;
            mostrarClientes(lista, "No hay clientes registrados.");
            mostrarMensaje(lista.size() + " clientes registrados.", Tema.TEXTO_SECUNDARIO);
        }, error -> {
            cargado = false;
            mostrarClientes(List.of(), "");
            mostrarMensaje(error, Tema.ERROR);
        }, "No fue posible listar los clientes.", false);
    }

    private void mostrarClientes(List<Persona> lista, String sinResultados) {
        tabla.clearSelection();
        clientes = lista;
        mensajeTabla = sinResultados;
        modelo.mostrar(lista.stream().map(persona -> new Object[]{persona.getCedula(),
                persona.obtenerNombreCompleto(), persona.getCorreoElectronico()}).toList());
        mostrarDetalle();
        tabla.repaint();
    }

    private Persona seleccionado() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : clientes.get(tabla.convertRowIndexToModel(fila));
    }

    private void mostrarDetalle() {
        Persona persona = seleccionado();
        ficha.setText(persona == null ? "" : "Nombre: " + persona.obtenerNombreCompleto()
                + "\n\nCédula: " + persona.getCedula()
                + "\n\nCorreo: " + persona.getCorreoElectronico()
                + "\n\nDirección principal: " + persona.getDireccion().formatearDireccion()
                + "\n\nTeléfonos: " + String.join(", ", persona.getTelefonos())
                + "\n\nID de persona: " + persona.getIdPersona());
        ficha.setCaretPosition(0);
    }

    private void invalidarAlta() {
        altaPendiente = null;
        cedulaSinCliente = null;
        actualizarControles();
    }

    private void buscar(boolean iniciarVenta) {
        if (ocupado) {
            return;
        }
        String cedula = txtCedula.getText().trim();
        invalidarAlta();
        if (!cedula.matches("[0-9]{10}")) {
            mostrarMensaje("La cédula debe contener 10 dígitos.", Tema.ERROR);
            return;
        }

        tabla.clearSelection();
        mostrarMensaje("Buscando cliente…", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> clienteDAO.consultarPresencial(cedula, sesion.getIdPersona()), resultado -> {
            cargado = true;
            if (resultado.registradaComoCliente()) {
                mostrarClientes(List.of(resultado.persona()), "");
                tabla.setRowSelectionInterval(0, 0);
                mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
                if (iniciarVenta && isShowing()) {
                    abrirVenta();
                }
            } else {
                altaPendiente = resultado;
                cedulaSinCliente = cedula;
                mostrarClientes(List.of(), "No hay clientes registrados con esa cédula.");
                mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
            }
        }, error -> mostrarMensaje(error, Tema.ERROR), "No fue posible consultar la cédula.", false);
    }

    private void abrirHistorial() {
        Persona comprador = seleccionado();
        if (!ocupado && comprador != null
                && sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL)) {
            alAbrirHistorial.accept(comprador.getCedula());
        }
    }

    public void iniciarVentaDesdeMenu(Runnable mostrarClientes) {
        if (ocupado) {
            mostrarClientes.run();
            return;
        }
        JTextField entrada = new JTextField(20);
        ((AbstractDocument) entrada.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass filtro, int posicion, String texto, AttributeSet atributos)
                    throws BadLocationException {
                replace(filtro, posicion, 0, texto, atributos);
            }

            @Override public void replace(FilterBypass filtro, int posicion, int largo, String texto,
                                          AttributeSet atributos) throws BadLocationException {
                if (texto == null || (texto.matches("[0-9]*")
                        && filtro.getDocument().getLength() - largo + texto.length() <= 10)) {
                    super.replace(filtro, posicion, largo, texto, atributos);
                }
            }
        });
        JPanel campos = EstiloGestionEmpleado.campos();
        EstiloGestionEmpleado.campo(campos, "Cédula del cliente", entrada);
        JTextArea aviso = EstiloGestionEmpleado.texto(" ", 40);
        aviso.setRows(2);
        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setOpaque(false);
        contenido.add(campos, BorderLayout.CENTER);
        contenido.add(aviso, BorderLayout.SOUTH);
        JButton cancelar = boton("Cancelar", false, 150);
        JButton continuar = boton("Continuar", true, 156);
        JDialog dialogo = EstiloGestionEmpleado.dialogo(this, "Nueva Venta", contenido, oscuro, cancelar, continuar);
        aviso.setForeground(EstiloGestionEmpleado.colorMensaje(Tema.ERROR, oscuro));
        cancelar.addActionListener(e -> dialogo.dispose());
        continuar.addActionListener(e -> {
            String cedula = entrada.getText().trim();
            if (!cedula.matches("[0-9]{10}")) {
                aviso.setText("La cédula debe contener 10 dígitos.");
                return;
            }
            dialogo.dispose();
            mostrarClientes.run();
            txtCedula.setText(cedula);
            buscar(true);
        });
        dialogo.getRootPane().setDefaultButton(continuar);
        dialogo.setResizable(false);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private void abrirVenta() {
        Persona comprador = seleccionado();
        if (ocupado || comprador == null) {
            return;
        }
        DialogoVentaLocal dialogo = new DialogoVentaLocal(
                SwingUtilities.getWindowAncestor(this), sesion, comprador, oscuro);
        Comprobante comprobante = dialogo.abrir();
        if (comprobante != null) {
            mostrarMensaje("Venta #" + comprobante.venta() + " confirmada.", Tema.EXITO);
            Datos datos = new Datos(comprobante, comprador.obtenerNombreCompleto(),
                    comprador.getCedula(), "Venta presencial", null, "Pagado",
                    null, null, sesion.getNombreCompleto());
            new DialogoFacturaCompra(SwingUtilities.getWindowAncestor(this), datos, oscuro, "Venta Confirmada").abrir();
        }
    }

    private void registrar() {
        if (!puedeRegistrar()) {
            return;
        }
        String cedula = cedulaSinCliente;
        if (altaPendiente.persona() != null) {
            JTextArea aviso = EstiloGestionEmpleado.texto("¿Registrar como cliente a "
                    + altaPendiente.persona().obtenerNombreCompleto() + " con sus datos actuales?", 42);
            if (EstiloGestionEmpleado.confirmar(this, "Registrar Cliente", aviso, "Registrar", oscuro)) {
                guardar(cedula, null, error -> {
                    invalidarAlta();
                    mostrarMensaje(error, Tema.ERROR);
                }, () -> {});
            }
            return;
        }

        mostrarMensaje("Cargando ciudades…", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> new CiudadDAO().listar(), ciudades -> {
            if (ciudades.isEmpty()) {
                mostrarMensaje("No hay ciudades registradas para la dirección principal.", Tema.ERROR);
                return;
            }
            mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
            abrirFormulario(cedula, ciudades);
        }, error -> mostrarMensaje(error, Tema.ERROR), "No fue posible cargar las ciudades.", false);
    }

    private void abrirFormulario(String cedula, List<Ciudad> ciudades) {
        FormularioPersona campos = new FormularioPersona(cedula, null, ciudades, true);
        JScrollPane desplazamiento = new JScrollPane(campos);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getVerticalScrollBar().setUnitIncrement(18);
        JTextArea aviso = EstiloGestionEmpleado.texto(" ", 45);
        aviso.setRows(2);
        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setOpaque(false);
        contenido.add(desplazamiento, BorderLayout.CENTER);
        contenido.add(aviso, BorderLayout.SOUTH);
        JButton guardar = boton("Registrar Cliente", true, 205);
        JButton cancelar = boton("Cancelar", false, 150);
        JDialog dialogo = EstiloGestionEmpleado.dialogo(this, "Registrar Cliente", contenido, oscuro, cancelar, guardar);
        Color fondo = Tema.paletaAcceso(oscuro).fondo();
        campos.aplicarTemaPerfil(oscuro, fondo);
        desplazamiento.getViewport().setBackground(fondo);
        aviso.setForeground(EstiloGestionEmpleado.colorMensaje(Tema.ERROR, oscuro));
        cancelar.addActionListener(e -> dialogo.dispose());
        guardar.addActionListener(e -> {
            Persona datos;
            try {
                datos = campos.obtenerDatos();
            } catch (IllegalArgumentException ex) {
                aviso.setText(ex.getMessage());
                return;
            }
            dialogo.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            guardar.setEnabled(false);
            cancelar.setEnabled(false);
            campos.habilitarCampos(false);
            guardar(cedula, datos, error -> {
                dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                guardar.setEnabled(true);
                cancelar.setEnabled(true);
                campos.habilitarCampos(true);
                aviso.setText(error);
                mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
            }, dialogo::dispose);
        });
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Dimension natural = campos.getPreferredSize();
        desplazamiento.setPreferredSize(new Dimension(Math.min(natural.width + 18, pantalla.width - 65),
                Math.min(natural.height + 6, Math.max(170, pantalla.height - 215))));
        dialogo.getRootPane().setDefaultButton(guardar);
        dialogo.setResizable(false);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private void guardar(String cedula, Persona datos, Consumer<String> alFallar, Runnable alCompletar) {
        mostrarMensaje("Registrando cliente…", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> clienteDAO.registrarPresencial(cedula, datos, sesion.getIdPersona()), cliente -> {
            alCompletar.run();
            invalidarAlta();
            mostrarClientes(List.of(cliente.getPersona()), "");
            tabla.setRowSelectionInterval(0, 0);
            mostrarMensaje("Cliente registrado.", Tema.EXITO);
        }, alFallar, "No se pudo confirmar el registro. Vuelve a buscar la cédula antes de reintentar.", true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar,
                              Consumer<String> alFallar, String fallo, boolean escritura) {
        ocupado = true;
        guardando = escritura;
        actualizarControles();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override protected void done() {
                ocupado = false;
                guardando = false;
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    alFallar.accept(fallo);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    alFallar.accept(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarMensaje(String mensaje, Color color) {
        tipoMensaje = color;
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(color, oscuro));
    }

    private boolean puedeRegistrar() {
        return !ocupado && altaPendiente != null && cedulaSinCliente != null
                && cedulaSinCliente.equals(txtCedula.getText().trim());
    }

    private void actualizarControles() {
        txtCedula.setEnabled(!ocupado);
        btnTodos.setEnabled(!ocupado);
        tabla.setEnabled(!ocupado);
        btnRegistrar.setEnabled(puedeRegistrar());
        boolean clienteRegistrado = !ocupado && seleccionado() != null;
        btnVenta.setEnabled(clienteRegistrado);
        btnHistorial.setEnabled(clienteRegistrado
                && sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL));
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
