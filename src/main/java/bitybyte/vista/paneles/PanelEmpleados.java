package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.DAO.RolEmpleadoDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Empleado;
import bitybyte.modelo.personas.Persona;
import bitybyte.modelo.personas.RolEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static bitybyte.vista.paneles.EstiloGestionEmpleado.boton;

public class PanelEmpleados extends JPanel {

    private final Sesion sesion;
    private final Runnable alCambiarAccesoPropio;
    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();
    private final JTextField txtBuscar = new JTextField();
    private final JComboBox<String> cmbEstado = new JComboBox<>(new String[]{"Todos los estados", "Activos", "Inactivos"});
    private final JButton btnActualizar = new BotonVisual("Actualizar");
    private final JButton btnRegistrar = boton("Registrar Empleado", false, 216);
    private final JButton btnEditar = boton("Editar Datos", false, 158);
    private final JButton btnRol = boton("Cambiar Rol", false, 166);
    private final JButton btnEstado = boton("Cambiar Estado", true, 190);
    private final JLabel lblMensaje = new JLabel(" ");
    private final EstiloGestionEmpleado.ModeloTabla modelo =
            new EstiloGestionEmpleado.ModeloTabla("Código", "Cédula", "Empleado", "Rol", "Estado");

    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<EstiloGestionEmpleado.ModeloTabla> filas = new TableRowSorter<>(modelo);
    private final JScrollPane scroll = new JScrollPane(tabla);
    private final JPanel superficie = PanelInventario.tablaAjustable(tabla, scroll);
    private List<Empleado> empleados = List.of();
    private boolean ocupado;
    private boolean guardando;
    private boolean cargado;
    private boolean oscuro;
    private Color tipoMensaje = Tema.TEXTO_SECUNDARIO;

    private record OpcionRol(RolEmpleado rol) {
        @Override
        public String toString() {
            return rol.getNombre();
        }
    }

    private record Ficha(String cedula, Persona persona, List<Ciudad> ciudades, List<OpcionRol> roles, String codigo) {}

    public PanelEmpleados(Sesion sesion, Runnable alCambiarAccesoPropio, boolean oscuro) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_EMPLEADOS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.alCambiarAccesoPropio = alCambiarAccesoPropio;
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));
        inicializarComponentes();
        aplicarTema(oscuro);
        actualizarControles();
    }

    private void inicializarComponentes() {
        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx, wrap 3, gap 10", "[grow,fill][175!,fill][]"));
        encabezado.setOpaque(false);
        encabezado.add(EstiloGestionEmpleado.encabezado("Gestion de Empleados", btnActualizar), "span 3, growx");
        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por código, cédula o nombre...");
        encabezado.add(txtBuscar, "wmin 0, " + EstiloGestionEmpleado.ALTO_FILTRO);
        cmbEstado.getAccessibleContext().setAccessibleName("Estado del empleado");
        encabezado.add(cmbEstado, "wmin 0, " + EstiloGestionEmpleado.ALTO_FILTRO);
        encabezado.add(btnRegistrar, "h 54!");
        add(encabezado, BorderLayout.NORTH);

        EstiloGestionEmpleado.configurarTabla(tabla, () -> oscuro, new int[]{125, 143, 315, 205, 112},
                columna -> columna == 4 ? SwingConstants.CENTER : SwingConstants.LEFT);
        tabla.setRowSorter(filas);
        filas.addRowSorterListener(e -> superficie.revalidate());
        add(EstiloGestionEmpleado.listado(superficie, lblMensaje, btnEditar, btnRol, btnEstado), BorderLayout.CENTER);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        cmbEstado.addActionListener(e -> filtrar());
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarControles());
        btnActualizar.addActionListener(e -> cargar());
        btnRegistrar.addActionListener(e -> iniciarAlta());
        btnEditar.addActionListener(e -> editarDatos());
        btnRol.addActionListener(e -> cambiarRol());
        btnEstado.addActionListener(e -> cambiarEstado());
    }

    public void cargar() {
        cargar(" ", Tema.TEXTO_SECUNDARIO);
    }

    public void limpiarFiltros() {
        txtBuscar.setText("");
        cmbEstado.setSelectedIndex(0);
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        EstiloGestionEmpleado.aplicarTema(this, oscuro);
        EstiloGestionEmpleado.aplicarTemaTabla(tabla, scroll, superficie, oscuro);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(tipoMensaje, oscuro));
        repaint();
    }

    private void cargar(String mensaje, Color color) {
        if (ocupado) {
            return;
        }
        mostrarMensaje("Cargando empleados...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> empleadoDAO.listarParaGestion(sesion.getIdPersona()), datos -> {
            mostrarListado(datos);
            cargado = true;
            mostrarMensaje(datos.isEmpty() && mensaje.isBlank() ? "Aún no hay empleados registrados." : mensaje, color);
        }, error -> {
            cargado = false;
            mostrarListado(List.of());
            mostrarMensaje(Tema.EXITO.equals(color) ? mensaje + " Pulsa Actualizar para recargar." : error, Tema.ERROR);
        }, "No fue posible consultar los empleados.", false);
    }

    private void mostrarListado(List<Empleado> datos) {
        tabla.clearSelection();
        empleados = datos;
        List<Object[]> nuevasFilas = new ArrayList<>(datos.size());
        for (Empleado empleado : empleados) {
            Persona persona = empleado.getPersona();
            nuevasFilas.add(new Object[]{empleado.getCodEmpleado(), persona.getCedula(),
                    persona.obtenerNombreCompleto(), empleado.getRol().getNombre(),
                    empleado.estaActivo() ? "Activo" : "Inactivo"});
        }
        modelo.mostrar(nuevasFilas);
    }

    private void filtrar() {
        String texto = txtBuscar.getText().trim();
        List<RowFilter<EstiloGestionEmpleado.ModeloTabla, Integer>> filtros = new ArrayList<>(2);
        if (!texto.isEmpty()) {
            filtros.add(RowFilter.regexFilter("(?iu)" + Pattern.quote(texto), 0, 1, 2));
        }
        switch (cmbEstado.getSelectedIndex()) {
            case 1 -> filtros.add(RowFilter.regexFilter("^Activo$", 4));
            case 2 -> filtros.add(RowFilter.regexFilter("^Inactivo$", 4));
            default -> { }
        }
        filas.setRowFilter(filtros.isEmpty() ? null : RowFilter.andFilter(filtros));
        actualizarControles();
    }

    private Empleado seleccionado() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : empleados.get(tabla.convertRowIndexToModel(fila));
    }

    private void iniciarAlta() {
        JTextField entrada = new JTextField(22);
        JPanel campos = EstiloGestionEmpleado.campos();
        EstiloGestionEmpleado.campo(campos, "Cédula de la persona", entrada);
        if (!EstiloGestionEmpleado.confirmar(this, "Registrar Empleado", campos, "Continuar", oscuro, true)) {
            return;
        }
        String cedula = entrada.getText().trim();
        mostrarMensaje("Consultando cédula...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> {
            Persona persona = empleadoDAO.consultarAlta(cedula, sesion.getIdPersona());
            List<Ciudad> ciudades = persona == null ? listarCiudades() : List.of();
            return new Ficha(cedula, persona, ciudades, rolesAsignables(false),
                    empleadoDAO.sugerirCodigoParaAlta(sesion.getIdPersona()));
        }, ficha -> abrirFormulario(ficha, null), this::mostrarError, "No fue posible consultar los datos del alta.", false);
    }

    private void editarDatos() {
        Empleado empleado = seleccionado();
        if (!puedeEditar(empleado)) {
            return;
        }

        Persona persona = empleado.getPersona();
        ejecutar(() -> new Ficha(persona.getCedula(), persona, listarCiudades(), List.of(), empleado.getCodEmpleado()),
                ficha -> abrirFormulario(ficha, empleado), this::mostrarError, "No fue posible cargar las ciudades.", false);
    }

    private List<Ciudad> listarCiudades() throws Exception {
        List<Ciudad> ciudades = new CiudadDAO().listar();
        if (ciudades.isEmpty()) {
            throw new IllegalStateException("No hay ciudades disponibles para la dirección principal.");
        }
        return ciudades;
    }

    private List<OpcionRol> rolesAsignables(boolean propio) throws Exception {
        List<OpcionRol> roles = new RolEmpleadoDAO().listar().stream()
                .filter(rol -> !"Empleado Admin".equals(rol.getNombre()) || (sesion.esAdministrador() && !propio))
                .map(OpcionRol::new).toList();
        if (roles.isEmpty()) {
            throw new IllegalStateException("No hay roles disponibles para asignar.");
        }
        return roles;
    }

    private void abrirFormulario(Ficha ficha, Empleado original) {
        boolean alta = original == null;
        String titulo = alta ? "Registrar Empleado" : "Editar Datos del Empleado";
        mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
        JPanel campos = new JPanel(new BorderLayout(0, 16));
        campos.setOpaque(false);

        FormularioPersona formulario;
        if (!alta || ficha.persona() == null) {
            formulario = new FormularioPersona(ficha.cedula(), null, ficha.ciudades(), true);
            if (!alta) {
                formulario.cargar(ficha.persona());
            }
            campos.add(formulario, BorderLayout.NORTH);
        } else {
            formulario = null;
            JTextField persona = new JTextField(ficha.persona().obtenerNombreCompleto() + " · " + ficha.cedula());
            persona.setEditable(false);
            JPanel personaRegistrada = EstiloGestionEmpleado.campos();
            EstiloGestionEmpleado.campo(personaRegistrada, "Persona registrada", persona);
            campos.add(personaRegistrada, BorderLayout.NORTH);
        }

        JTextField codigo = new JTextField(ficha.codigo(), 20);
        codigo.setEditable(false);
        JComboBox<OpcionRol> rol = new JComboBox<>(ficha.roles().toArray(OpcionRol[]::new));
        rol.setSelectedIndex(-1);
        JPasswordField contrasena = new JPasswordField(20);
        JPasswordField confirmacion = new JPasswordField(20);
        JPanel cuenta = EstiloGestionEmpleado.campos();
        EstiloGestionEmpleado.campo(cuenta, "Código de empleado", codigo);
        if (alta) {
            EstiloGestionEmpleado.campo(cuenta, "Rol", rol);
            EstiloGestionEmpleado.campo(cuenta, "Contraseña interna", contrasena);
            EstiloGestionEmpleado.campo(cuenta, "Confirmar contraseña", confirmacion);
        }
        campos.add(cuenta, BorderLayout.CENTER);
        JPanel formularioCompleto = new JPanel(new BorderLayout());
        formularioCompleto.setBackground(Tema.paletaAcceso(oscuro).fondo());
        formularioCompleto.add(campos, BorderLayout.NORTH);
        JScrollPane desplazamiento = new JScrollPane(formularioCompleto);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(18);
        JPanel contenido = new JPanel(new BorderLayout(0, 8));
        contenido.setOpaque(false);
        contenido.add(desplazamiento, BorderLayout.CENTER);
        JTextArea aviso = EstiloGestionEmpleado.texto("", 40);
        aviso.setVisible(false);
        aviso.setRows(2);
        contenido.add(aviso, BorderLayout.SOUTH);

        JButton guardar = boton(alta ? "Registrar" : "Guardar Cambios", true, 206);
        JButton cancelar = boton("Cancelar", false, 155);
        JDialog dialogo = EstiloGestionEmpleado.dialogo(this, titulo, contenido, oscuro, cancelar, guardar);
        aviso.setForeground(EstiloGestionEmpleado.colorMensaje(Tema.ERROR, oscuro));
        if (formulario != null) {
            formulario.aplicarTemaPerfil(oscuro, formularioCompleto.getBackground());
        }
        desplazamiento.getViewport().setBackground(formularioCompleto.getBackground());
        guardar.addActionListener(e -> {
            Persona datos;
            try {
                datos = formulario == null ? null : formulario.obtenerDatos();
            } catch (IllegalArgumentException ex) {
                mostrarAviso(aviso, ex.getMessage());
                return;
            }

            OpcionRol elegido = (OpcionRol) rol.getSelectedItem();
            char[] clave = contrasena.getPassword();
            char[] repetida = confirmacion.getPassword();
            contrasena.setText("");
            confirmacion.setText("");
            boolean coincide = Arrays.equals(clave, repetida);
            Arrays.fill(repetida, '\0');
            if (alta && (elegido == null || !coincide || clave.length == 0 || clave.length > 255)) {
                Arrays.fill(clave, '\0');
                mostrarAviso(aviso, "Selecciona un rol y confirma una contraseña de 1 a 255 caracteres.");
                return;
            }

            List<JComponent> controles = List.of(guardar, cancelar, codigo, rol, contrasena, confirmacion);
            controles.forEach(control -> control.setEnabled(false));
            if (formulario != null) {
                formulario.habilitarCampos(false);
            }
            dialogo.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            ejecutar(() -> {
                try {
                    if (alta) {
                        return empleadoDAO.insertar(ficha.cedula(), datos == null ? null : datos.getNombres(),
                                datos == null ? null : datos.getApellidos(), datos == null ? null : datos.getCorreoElectronico(),
                                datos == null ? List.of() : datos.getTelefonos(), datos == null ? null : datos.getDireccion(),
                                new String(clave), elegido.rol().getIdRol(), sesion.getIdPersona());
                    }
                    empleadoDAO.actualizarDatos(original, datos, sesion.getIdPersona());
                    return original;
                } finally {
                    Arrays.fill(clave, '\0');
                }
            }, resultado -> {
                dialogo.dispose();
                txtBuscar.setText("");
                cargar(alta ? "Empleado registrado con código " + resultado.getCodEmpleado() + "."
                        : "Datos actualizados.", Tema.EXITO);
            }, error -> {
                controles.forEach(control -> control.setEnabled(true));
                if (formulario != null) {
                    formulario.habilitarCampos(true);
                }
                dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                mostrarAviso(aviso, error);
            }, "No se pudo confirmar el guardado. Consulta el listado antes de reintentar.", true);
        });
        cancelar.addActionListener(e -> dialogo.dispose());

        dialogo.getRootPane().setDefaultButton(guardar);
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Dimension natural = campos.getPreferredSize();
        desplazamiento.setPreferredSize(new Dimension(Math.min(Math.max(470, natural.width + 18), pantalla.width - 50),
                Math.min(natural.height + 6, Math.max(150, pantalla.height - 225))));
        dialogo.setMinimumSize(new Dimension(Math.min(530, pantalla.width), Math.min(380, pantalla.height)));
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
        contrasena.setText("");
        confirmacion.setText("");
    }

    private void mostrarAviso(JTextArea aviso, String mensaje) {
        aviso.setText(mensaje);
        aviso.setVisible(true);
        aviso.getParent().revalidate();
        aviso.getParent().repaint();
    }

    private void cambiarRol() {
        Empleado empleado = seleccionado();
        if (!puedeEditar(empleado)) {
            return;
        }

        boolean propio = esPropio(empleado);
        ejecutar(() -> rolesAsignables(propio), roles -> {
            JComboBox<OpcionRol> opciones = new JComboBox<>(roles.toArray(OpcionRol[]::new));
            opciones.setSelectedIndex(-1);
            for (OpcionRol opcion : roles) {
                if (opcion.rol().getIdRol() == empleado.getRol().getIdRol()) {
                    opciones.setSelectedItem(opcion);
                    break;
                }
            }

            JPanel formulario = EstiloGestionEmpleado.campos();
            opciones.setPreferredSize(new Dimension(275, 38));
            EstiloGestionEmpleado.campo(formulario, "Nuevo rol", opciones);
            if (propio) {
                formulario.add(new JLabel("Cambiar tu rol cerrará la sesión."), "span 2");
            }
            if (!EstiloGestionEmpleado.confirmar(this, "Cambiar Rol", formulario, "Guardar", oscuro, !propio)) {
                return;
            }
            OpcionRol nueva = (OpcionRol) opciones.getSelectedItem();
            if (nueva == null || nueva.rol().getIdRol() == empleado.getRol().getIdRol()) {
                return;
            }
            guardarAcceso(empleado, () -> empleadoDAO.asignarRol(empleado,
                    nueva.rol().getIdRol(), sesion.getIdPersona()), "Rol actualizado.");
        }, this::mostrarError, "No fue posible consultar los roles.", false);
    }

    private void cambiarEstado() {
        Empleado empleado = seleccionado();
        if (!puedeEditar(empleado)) {
            return;
        }
        boolean activar = !empleado.estaActivo();
        String accion = activar ? "Activar" : "Desactivar";
        String mensaje = "¿" + accion + " al empleado " + empleado.getCodEmpleado() + "?";
        if (esPropio(empleado)) {
            mensaje += "\nEl cambio cerrará tu sesión.";
        }
        if (EstiloGestionEmpleado.confirmar(this, accion + " Empleado",
                EstiloGestionEmpleado.texto(mensaje, 38), "Confirmar", oscuro)) {
            int id = empleado.getPersona().getIdPersona();
            guardarAcceso(empleado, () -> activar ? empleadoDAO.activar(id, sesion.getIdPersona())
                    : empleadoDAO.desactivar(id, sesion.getIdPersona()),
                    activar ? "Empleado activado." : "Empleado desactivado.");
        }
    }

    private void guardarAcceso(Empleado empleado, Callable<Boolean> cambio, String mensaje) {
        mostrarMensaje("Guardando cambios...", Tema.TEXTO_SECUNDARIO);
        ejecutar(cambio, guardado -> {
            if (!guardado) {
                mostrarError("No se pudo aplicar el cambio de acceso.");
            } else if (esPropio(empleado)) {
                alCambiarAccesoPropio.run();
            } else {
                cargar(mensaje, Tema.EXITO);
            }
        }, this::mostrarError, "No se pudo confirmar el cambio. Actualiza antes de reintentar.", true);
    }

    private boolean esPropio(Empleado empleado) {
        return empleado.getPersona().getIdPersona() == sesion.getIdPersona();
    }

    private boolean puedeEditar(Empleado empleado) {
        return empleado != null && (sesion.esAdministrador() || !empleado.tieneRol("Empleado Admin"));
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
                    alFallar.accept(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, Tema.ERROR);
    }

    private void mostrarMensaje(String mensaje, Color color) {
        tipoMensaje = color;
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(color, oscuro));
    }

    private void actualizarControles() {
        Empleado empleado = seleccionado();
        boolean puedeGestionar = !ocupado && cargado && puedeEditar(empleado);
        boolean puedeAsignar = sesion.puedeRealizar(OperacionEmpleado.ASIGNAR_ROLES);
        btnActualizar.setEnabled(!ocupado);
        btnRegistrar.setEnabled(!ocupado && cargado && puedeAsignar);
        btnEditar.setEnabled(puedeGestionar);
        btnRol.setEnabled(puedeGestionar && puedeAsignar);
        btnEstado.setEnabled(puedeGestionar);
        btnEstado.setText(empleado == null ? "Cambiar Estado" : empleado.estaActivo() ? "Desactivar" : "Activar");
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
