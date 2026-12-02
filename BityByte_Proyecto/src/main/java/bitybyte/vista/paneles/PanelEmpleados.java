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

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class PanelEmpleados extends JPanel {

    private final Sesion sesion;
    private final Runnable alCambiarAccesoPropio;
    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();
    private final JTextField txtBuscar = new JTextField();
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnRegistrar = new JButton("Registrar empleado");
    private final JButton btnEditar = new JButton("Editar datos");
    private final JButton btnRol = new JButton("Cambiar rol");
    private final JButton btnEstado = new JButton("Cambiar estado");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"Código", "Cédula", "Empleado", "Rol", "Estado"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };

    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<DefaultTableModel> filas = new TableRowSorter<>(modelo);
    private List<Empleado> empleados = List.of();
    private boolean ocupado;
    private boolean guardando;
    private boolean cargado;

    private record OpcionRol(RolEmpleado rol) {
        @Override
        public String toString() {
            return rol.getNombre();
        }
    }

    private record Ficha(String cedula, Persona persona, List<Ciudad> ciudades, List<OpcionRol> roles) {}

    public PanelEmpleados(Sesion sesion, Runnable alCambiarAccesoPropio) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_EMPLEADOS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.alCambiarAccesoPropio = alCambiarAccesoPropio;
        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        inicializarComponentes();
        actualizarControles();
    }

    private void inicializarComponentes() {
        JLabel titulo = new JLabel("Gestión de empleados");
        titulo.setFont(Tema.FUENTE_TITULO);
        JPanel encabezado = new JPanel(new BorderLayout(8, 10));
        encabezado.setOpaque(false);
        encabezado.add(titulo, BorderLayout.NORTH);
        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por código, cédula o nombre...");
        encabezado.add(txtBuscar, BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        Tema.aplicarBotonPrincipal(btnRegistrar);
        acciones.add(btnActualizar);
        acciones.add(btnRegistrar);
        encabezado.add(acciones, BorderLayout.EAST);
        add(encabezado, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(38);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setRowSorter(filas);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(170);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        add(scroll, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(8, 0));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, BorderLayout.CENTER);
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controles.setOpaque(false);
        controles.add(btnEditar);
        controles.add(btnRol);
        controles.add(btnEstado);
        pie.add(controles, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarControles());
        btnActualizar.addActionListener(e -> cargar());
        btnRegistrar.addActionListener(e -> iniciarAlta());
        btnEditar.addActionListener(e -> editarDatos());
        btnRol.addActionListener(e -> cambiarRol());
        btnEstado.addActionListener(e -> cambiarEstado());
    }

    public void cargar() {
        cargar("Selecciona un empleado para gestionarlo.", Tema.TEXTO_SECUNDARIO);
    }

    private void cargar(String mensaje, Color color) {
        if (ocupado) {
            return;
        }
        mostrarMensaje("Cargando empleados...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> empleadoDAO.listarParaGestion(sesion.getIdPersona()), datos -> {
            mostrarListado(datos);
            cargado = true;
            mostrarMensaje(mensaje, color);
        }, error -> {
            cargado = false;
            mostrarListado(List.of());
            mostrarMensaje(Tema.EXITO.equals(color) ? mensaje + " Pulsa Actualizar para recargar." : error, Tema.ERROR);
        }, "No fue posible consultar los empleados.", false);
    }

    private void mostrarListado(List<Empleado> datos) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        empleados = datos;
        for (Empleado empleado : empleados) {
            Persona persona = empleado.getPersona();
            modelo.addRow(new Object[]{empleado.getCodEmpleado(), persona.getCedula(),
                    persona.obtenerNombreCompleto(), empleado.getRol().getNombre(),
                    empleado.estaActivo() ? "Activo" : "Inactivo"});
        }
    }

    private void filtrar() {
        String texto = txtBuscar.getText().trim();
        filas.setRowFilter(texto.isEmpty() ? null : RowFilter.regexFilter("(?iu)" + Pattern.quote(texto), 0, 1, 2));
    }

    private Empleado seleccionado() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : empleados.get(tabla.convertRowIndexToModel(fila));
    }

    private void iniciarAlta() {
        String entrada = JOptionPane.showInputDialog(this, "Cédula de la persona", "Registrar empleado",
                JOptionPane.PLAIN_MESSAGE);
        if (entrada == null) {
            return;
        }
        String cedula = entrada.trim();
        mostrarMensaje("Consultando cédula...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> {
            Persona persona = empleadoDAO.consultarAlta(cedula, sesion.getIdPersona());
            List<Ciudad> ciudades = persona == null ? listarCiudades() : List.of();
            return new Ficha(cedula, persona, ciudades, rolesAsignables(false));
        }, ficha -> abrirFormulario(ficha, null), this::mostrarError, "No fue posible consultar los datos del alta.", false);
    }

    private void editarDatos() {
        Empleado empleado = seleccionado();
        if (!puedeEditar(empleado)) {
            return;
        }

        Persona persona = empleado.getPersona();
        ejecutar(() -> new Ficha(persona.getCedula(), persona, listarCiudades(), List.of()),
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
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this),
                alta ? "Registrar empleado" : "Editar datos del empleado", Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel contenido = new JPanel(new BorderLayout());

        FormularioPersona formulario;
        if (!alta || ficha.persona() == null) {
            formulario = new FormularioPersona(ficha.cedula(), null, ficha.ciudades());
            if (!alta) {
                formulario.cargar(ficha.persona());
            }
            JScrollPane scroll = new JScrollPane(formulario);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setPreferredSize(new Dimension(470, 290));
            contenido.add(scroll, BorderLayout.CENTER);
        } else {
            formulario = null;
            JTextField persona = new JTextField(ficha.persona().obtenerNombreCompleto() + " · " + ficha.cedula());
            persona.setEditable(false);
            contenido.add(persona, BorderLayout.CENTER);
        }

        JTextField codigo = new JTextField(alta ? "" : original.getCodEmpleado(), 20);
        codigo.setEditable(alta);
        JComboBox<OpcionRol> rol = new JComboBox<>(ficha.roles().toArray(OpcionRol[]::new));
        rol.setSelectedIndex(-1);
        JPasswordField contrasena = new JPasswordField(20);
        JPasswordField confirmacion = new JPasswordField(20);
        JPanel cuenta = new JPanel(new GridLayout(0, 2, 8, 6));
        cuenta.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        agregarCampo(cuenta, "Código de empleado", codigo);
        if (alta) {
            agregarCampo(cuenta, "Rol", rol);
            agregarCampo(cuenta, "Contraseña interna", contrasena);
            agregarCampo(cuenta, "Confirmar contraseña", confirmacion);
        }
        contenido.add(cuenta, BorderLayout.SOUTH);

        JButton guardar = new JButton("Guardar");
        JButton cancelar = new JButton("Cancelar");
        Tema.aplicarBotonPrincipal(guardar);
        guardar.addActionListener(e -> {
            Persona datos;
            try {
                datos = formulario == null ? null : formulario.obtenerDatos();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dialogo, ex.getMessage(), "Empleado", JOptionPane.WARNING_MESSAGE);
                return;
            }

            OpcionRol elegido = (OpcionRol) rol.getSelectedItem();
            String cod = codigo.getText().trim();
            char[] clave = contrasena.getPassword();
            char[] repetida = confirmacion.getPassword();
            contrasena.setText("");
            confirmacion.setText("");
            boolean coincide = Arrays.equals(clave, repetida);
            Arrays.fill(repetida, '\0');
            if (alta && (elegido == null || !coincide || clave.length == 0 || clave.length > 255)) {
                Arrays.fill(clave, '\0');
                JOptionPane.showMessageDialog(dialogo,
                        "Selecciona un rol y confirma una contraseña de 1 a 255 caracteres.",
                        "Empleado", JOptionPane.WARNING_MESSAGE);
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
                        empleadoDAO.insertar(cod, ficha.cedula(), datos == null ? null : datos.getNombres(),
                                datos == null ? null : datos.getApellidos(), datos == null ? null : datos.getCorreoElectronico(),
                                datos == null ? List.of() : datos.getTelefonos(), datos == null ? null : datos.getDireccion(),
                                new String(clave), elegido.rol().getIdRol(), sesion.getIdPersona());
                    } else {
                        empleadoDAO.actualizarDatos(original, datos, sesion.getIdPersona());
                    }
                    return null;
                } finally {
                    Arrays.fill(clave, '\0');
                }
            }, resultado -> {
                dialogo.dispose();
                txtBuscar.setText("");
                cargar(alta ? "Empleado registrado." : "Datos actualizados.", Tema.EXITO);
            }, error -> {
                controles.forEach(control -> control.setEnabled(true));
                if (formulario != null) {
                    formulario.habilitarCampos(true);
                }
                dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                JOptionPane.showMessageDialog(dialogo, error, "Empleado", JOptionPane.WARNING_MESSAGE);
            }, "No se pudo confirmar el guardado. Consulta el listado antes de reintentar.", true);
        });
        cancelar.addActionListener(e -> dialogo.dispose());

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        acciones.add(cancelar);
        acciones.add(guardar);
        dialogo.add(contenido, BorderLayout.CENTER);
        dialogo.add(acciones, BorderLayout.SOUTH);
        dialogo.getRootPane().setDefaultButton(guardar);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
        contrasena.setText("");
        confirmacion.setText("");
        if (!ocupado) {
            mostrarMensaje("Selecciona un empleado para gestionarlo.", Tema.TEXTO_SECUNDARIO);
        }
    }

    private void agregarCampo(JPanel panel, String nombre, JComponent campo) {
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setLabelFor(campo);
        panel.add(etiqueta);
        panel.add(campo);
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

            JPanel formulario = new JPanel(new BorderLayout(0, 8));
            formulario.add(new JLabel(propio ? "Cambiar tu rol cerrará la sesión." : "Selecciona el nuevo rol."),
                    BorderLayout.NORTH);
            formulario.add(opciones, BorderLayout.CENTER);
            if (JOptionPane.showConfirmDialog(this, formulario, "Cambiar rol",
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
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
        if (JOptionPane.showConfirmDialog(this, mensaje, accion + " empleado",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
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
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(mensaje);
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
        btnEstado.setText(empleado == null ? "Cambiar estado" : empleado.estaActivo() ? "Desactivar" : "Activar");
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
