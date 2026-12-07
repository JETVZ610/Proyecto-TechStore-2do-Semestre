package bitybyte.vista.paneles;

import bitybyte.DAO.CategoriaDAO;
import bitybyte.DAO.MarcaDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class PanelClasificaciones extends JPanel {

    public enum Tipo {
        CATEGORIAS("Categoría", "categorías"),
        MARCAS("Marca", "marcas");

        private final String nombre;
        private final String plural;

        Tipo(String nombre, String plural) {
            this.nombre = nombre;
            this.plural = plural;
        }
    }

    private record Fila(int id, String nombre, boolean activa, String imagen) {}

    private final Sesion sesion;
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final MarcaDAO marcaDAO = new MarcaDAO();
    private final Tipo tipo;
    private final String nombre;
    private final JButton btnNueva;
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnEditar = new JButton("Editar nombre");
    private final JButton btnEstado = new JButton("Cambiar estado");
    private final JTextField txtBuscar = new JTextField();
    private final JLabel lblMensaje = new JLabel(" ");

    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final TableRowSorter<DefaultTableModel> filtros;
    private List<Fila> filas = List.of();
    private boolean ocupado;
    private boolean guardando;
    private boolean cargaCorrecta;

    public PanelClasificaciones(Sesion sesion, Tipo tipo) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_CATEGORIAS_Y_MARCAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }

        this.sesion = sesion;
        this.tipo = tipo;
        nombre = tipo.nombre.toLowerCase(Locale.ROOT);
        btnNueva = new JButton("+ Nueva " + nombre);
        modelo = new DefaultTableModel(new String[]{"ID", tipo.nombre, "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tabla = new JTable(modelo);
        filtros = new TableRowSorter<>(modelo);
        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        inicializarComponentes();
        actualizarControles();
    }

    private void inicializarComponentes() {
        JPanel encabezado = new JPanel(new BorderLayout(10, 12));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("Gestión de " + tipo.plural);
        titulo.setFont(Tema.FUENTE_TITULO);
        encabezado.add(titulo, BorderLayout.NORTH);

        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por ID o nombre...");
        encabezado.add(txtBuscar, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        Tema.aplicarBotonPrincipal(btnNueva);
        acciones.add(btnActualizar);
        acciones.add(btnNueva);
        encabezado.add(acciones, BorderLayout.EAST);
        add(encabezado, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(40);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setRowSorter(filtros);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        add(scroll, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(10, 0));
        pie.setOpaque(false);
        JPanel accionesFila = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        accionesFila.setOpaque(false);
        accionesFila.add(btnEditar);
        accionesFila.add(btnEstado);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, BorderLayout.CENTER);
        pie.add(accionesFila, BorderLayout.EAST);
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
        btnActualizar.addActionListener(e -> cargarClasificaciones());
        btnNueva.addActionListener(e -> editarNombre(null));
        btnEditar.addActionListener(e -> {
            Fila fila = obtenerSeleccionada();
            if (fila != null) {
                editarNombre(fila);
            }
        });
        btnEstado.addActionListener(e -> cambiarEstado());
    }

    public void cargarClasificaciones() {
        cargarClasificaciones(null, Tema.TEXTO_SECUNDARIO);
    }

    private void cargarClasificaciones(String mensaje, Color color) {
        if (ocupado) {
            return;
        }

        mostrarMensaje("Cargando " + tipo.plural + "...", Tema.TEXTO_SECUNDARIO);
        ejecutar(this::listar, listas -> {
            cargaCorrecta = true;
            mostrarClasificaciones(listas);
            mostrarMensaje(mensaje == null ? "Selecciona una " + nombre + " para gestionarla." : mensaje, color);
        }, mensaje != null && Tema.EXITO.equals(color)
                ? mensaje + " Actualiza para volver a cargar la lista."
                : "No fue posible cargar las " + tipo.plural + ". Pulsa Actualizar para reintentar.", false);
    }

    private List<Fila> listar() throws SQLException {
        int responsable = sesion.getIdPersona();
        if (tipo == Tipo.CATEGORIAS) {
            return categoriaDAO.listar(responsable).stream()
                    .map(categoria -> new Fila(categoria.getIdCategoria(), categoria.getNombre(),
                            categoria.estaActivo(), categoria.getImagen()))
                    .toList();
        }

        return marcaDAO.listar(responsable).stream()
                .map(marca -> new Fila(marca.getIdMarca(), marca.getNombre(), marca.estaActivo(), null))
                .toList();
    }

    private void mostrarClasificaciones(List<Fila> listas) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        filas = listas;
        for (Fila fila : filas) {
            modelo.addRow(new Object[]{fila.id(), fila.nombre(),
                    fila.activa() ? "Activa" : "Inactiva"});
        }
    }

    private void filtrar() {
        String texto = txtBuscar.getText().trim();
        filtros.setRowFilter(texto.isEmpty() ? null
                : RowFilter.regexFilter("(?iu)" + Pattern.quote(texto), 0, 1));
    }

    private Fila obtenerSeleccionada() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        int indice = tabla.convertRowIndexToModel(fila);
        return indice < filas.size() ? filas.get(indice) : null;
    }

    private void editarNombre(Fila fila) {
        if (tipo == Tipo.CATEGORIAS) {
            editarCategoria(fila);
            return;
        }
        String titulo = (fila == null ? "Nueva " : "Editar ") + nombre;
        String anterior = fila == null ? "" : fila.nombre();
        String texto = (String) JOptionPane.showInputDialog(this, "Nombre de la " + nombre,
                titulo, JOptionPane.PLAIN_MESSAGE, null, null, anterior);
        if (texto == null) {
            return;
        }

        String nombre = texto.trim();
        if (nombre.isEmpty() || nombre.length() > 100) {
            mostrarMensaje("Ingresa un nombre de entre 1 y 100 caracteres.", Tema.ERROR);
            return;
        }
        if (nombre.equals(anterior)) {
            return;
        }

        int responsable = sesion.getIdPersona();
        if (fila == null) {
            guardar(() -> marcaDAO.insertar(nombre, responsable) != null, tipo.nombre + " creada.");
        } else {
            guardar(() -> marcaDAO.actualizar(fila.id(), anterior, nombre, responsable),
                    "Nombre actualizado.");
        }
    }

    private void editarCategoria(Fila fila) {
        JTextField campo = new JTextField(fila == null ? "" : fila.nombre(), 24);
        SelectorImagenProducto imagen = new SelectorImagenProducto(fila == null ? null : fila.imagen(), true);
        JPanel formulario = new JPanel(new BorderLayout(0, 8));
        formulario.add(new JLabel("Nombre de la categoría"), BorderLayout.NORTH);
        formulario.add(campo, BorderLayout.CENTER);
        formulario.add(imagen, BorderLayout.SOUTH);
        String titulo = fila == null ? "Nueva categoría" : "Editar categoría";
        while (JOptionPane.showConfirmDialog(this, formulario, titulo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String texto = campo.getText().trim();
            if (texto.isEmpty() || texto.length() > 100 || imagen.estaCargando()) {
                JOptionPane.showMessageDialog(this, imagen.estaCargando()
                        ? "Espera a que termine la vista previa." : "Ingresa un nombre de entre 1 y 100 caracteres.");
                continue;
            }
            var seleccion = imagen.getSeleccion();
            int responsable = sesion.getIdPersona();
            if (fila == null) {
                guardar(() -> categoriaDAO.insertar(texto, seleccion, responsable) != null, "Categoría creada.");
            } else if (!texto.equals(fila.nombre()) || seleccion != null) {
                guardar(() -> categoriaDAO.actualizar(fila.id(), fila.nombre(), texto, fila.imagen(),
                        seleccion, responsable), "Categoría actualizada.");
            }
            return;
        }
    }

    private void cambiarEstado() {
        Fila fila = obtenerSeleccionada();
        if (fila == null) {
            return;
        }

        boolean activar = !fila.activa();
        String accion = activar ? "Activar" : "Desactivar";
        String mensaje = "¿" + accion + " la " + nombre + " «" + fila.nombre() + "»?";
        if (!activar) {
            mensaje += "\nLos productos conservarán su " + nombre + ". No se ofrecerá para nuevas asignaciones.";
        }
        if (JOptionPane.showConfirmDialog(this, mensaje, accion + " " + nombre,
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        int responsable = sesion.getIdPersona();
        guardar(() -> cambiarEstado(fila.id(), activar, responsable),
                tipo.nombre + (activar ? " activada." : " desactivada."));
    }

    private boolean cambiarEstado(int id, boolean activar, int responsable) throws SQLException {
        if (tipo == Tipo.CATEGORIAS) {
            return activar ? categoriaDAO.activar(id, responsable) : categoriaDAO.desactivar(id, responsable);
        }

        return activar ? marcaDAO.activar(id, responsable) : marcaDAO.desactivar(id, responsable);
    }

    private void guardar(Operacion<Boolean> operacion, String mensaje) {
        mostrarMensaje("Guardando cambios...", Tema.TEXTO_SECUNDARIO);
        ejecutar(operacion, cambiado -> {
            if (cambiado) {
                txtBuscar.setText("");
            }
            cargarClasificaciones(cambiado ? mensaje : "La " + nombre + " cambió desde la última consulta.",
                    cambiado ? Tema.EXITO : Tema.ERROR);
        }, "No se pudo confirmar el cambio. Actualiza la lista antes de reintentar.", true);
    }

    @FunctionalInterface
    private interface Operacion<T> {
        T ejecutar() throws SQLException;
    }

    private <T> void ejecutar(Operacion<T> operacion, Consumer<T> alCompletar,
                              String fallo, boolean escritura) {
        ocupado = true;
        guardando = escritura;
        actualizarControles();

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws SQLException {
                return operacion.ejecutar();
            }

            @Override
            protected void done() {
                ocupado = false;
                guardando = false;
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarFallo(fallo);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mostrarFallo(causa instanceof SecurityException || causa instanceof IllegalArgumentException
                            ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarFallo(String mensaje) {
        cargaCorrecta = false;
        mostrarClasificaciones(List.of());
        mostrarMensaje(mensaje, Tema.ERROR);
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(mensaje);
    }

    private void actualizarControles() {
        Fila fila = obtenerSeleccionada();
        boolean haySeleccion = !ocupado && cargaCorrecta && fila != null;
        btnActualizar.setEnabled(!ocupado);
        btnNueva.setEnabled(!ocupado && cargaCorrecta);
        btnEditar.setEnabled(haySeleccion);
        btnEstado.setEnabled(haySeleccion);
        btnEstado.setText(fila == null ? "Cambiar estado"
                : fila.activa() ? "Desactivar" : "Activar");
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
