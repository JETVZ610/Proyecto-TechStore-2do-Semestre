package bitybyte.vista.paneles;

import bitybyte.DAO.CategoriaDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Categoria;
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
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class PanelCategorias extends JPanel {

    private final Sesion sesion;
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final JButton btnNueva = new JButton("+ Nueva categoría");
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnEditar = new JButton("Editar nombre");
    private final JButton btnEstado = new JButton("Cambiar estado");
    private final JTextField txtBuscar = new JTextField();
    private final JLabel lblMensaje = new JLabel(" ");

    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"ID", "Categoría", "Estado"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };
    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private List<Categoria> categorias = List.of();
    private boolean ocupado;
    private boolean guardando;
    private boolean cargaCorrecta;

    public PanelCategorias(Sesion sesion) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_CATEGORIAS_Y_MARCAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }

        this.sesion = sesion;
        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        inicializarComponentes();
        actualizarControles();
    }

    private void inicializarComponentes() {
        JPanel encabezado = new JPanel(new BorderLayout(10, 12));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("Gestión de categorías");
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
        btnActualizar.addActionListener(e -> cargarCategorias());
        btnNueva.addActionListener(e -> editarNombre(null));
        btnEditar.addActionListener(e -> {
            Categoria categoria = obtenerSeleccionada();
            if (categoria != null) {
                editarNombre(categoria);
            }
        });
        btnEstado.addActionListener(e -> cambiarEstado());
    }

    public void cargarCategorias() {
        cargarCategorias(null, Tema.TEXTO_SECUNDARIO);
    }

    private void cargarCategorias(String mensaje, Color color) {
        if (ocupado) {
            return;
        }

        mostrarMensaje("Cargando categorías...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> categoriaDAO.listar(sesion.getIdPersona()), listas -> {
            cargaCorrecta = true;
            mostrarCategorias(listas);
            mostrarMensaje(mensaje == null ? "Selecciona una categoría para gestionarla." : mensaje, color);
        }, mensaje != null && Tema.EXITO.equals(color)
                ? mensaje + " Actualiza para volver a cargar la lista."
                : "No fue posible cargar las categorías. Pulsa Actualizar para reintentar.", false);
    }

    private void mostrarCategorias(List<Categoria> listas) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        categorias = listas;
        for (Categoria categoria : categorias) {
            modelo.addRow(new Object[]{categoria.getIdCategoria(), categoria.getNombre(),
                    categoria.estaActivo() ? "Activa" : "Inactiva"});
        }
    }

    private void filtrar() {
        String texto = txtBuscar.getText().trim();
        filtros.setRowFilter(texto.isEmpty() ? null
                : RowFilter.regexFilter("(?iu)" + Pattern.quote(texto), 0, 1));
    }

    private Categoria obtenerSeleccionada() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        int indice = tabla.convertRowIndexToModel(fila);
        return indice < categorias.size() ? categorias.get(indice) : null;
    }

    private void editarNombre(Categoria categoria) {
        String titulo = categoria == null ? "Nueva categoría" : "Editar categoría";
        String anterior = categoria == null ? "" : categoria.getNombre();
        String texto = (String) JOptionPane.showInputDialog(this, "Nombre de la categoría",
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
        if (categoria == null) {
            guardar(() -> categoriaDAO.insertar(nombre, responsable) != null, "Categoría creada.");
        } else {
            guardar(() -> categoriaDAO.actualizar(categoria, nombre, responsable), "Nombre actualizado.");
        }
    }

    private void cambiarEstado() {
        Categoria categoria = obtenerSeleccionada();
        if (categoria == null) {
            return;
        }

        boolean activar = !categoria.estaActivo();
        String accion = activar ? "Activar" : "Desactivar";
        String mensaje = "¿" + accion + " la categoría «" + categoria.getNombre() + "»?";
        if (!activar) {
            mensaje += "\nLos productos conservarán su categoría. No se ofrecerá para nuevas asignaciones.";
        }
        if (JOptionPane.showConfirmDialog(this, mensaje, accion + " categoría",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        int id = categoria.getIdCategoria();
        int responsable = sesion.getIdPersona();
        guardar(() -> activar ? categoriaDAO.activar(id, responsable)
                : categoriaDAO.desactivar(id, responsable),
                activar ? "Categoría activada." : "Categoría desactivada.");
    }

    private void guardar(Operacion<Boolean> operacion, String mensaje) {
        mostrarMensaje("Guardando cambios...", Tema.TEXTO_SECUNDARIO);
        ejecutar(operacion, cambiado -> {
            if (cambiado) {
                txtBuscar.setText("");
            }
            cargarCategorias(cambiado ? mensaje : "La categoría cambió desde la última consulta.",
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
        mostrarCategorias(List.of());
        mostrarMensaje(mensaje, Tema.ERROR);
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(mensaje);
    }

    private void actualizarControles() {
        Categoria categoria = obtenerSeleccionada();
        boolean haySeleccion = !ocupado && cargaCorrecta && categoria != null;
        btnActualizar.setEnabled(!ocupado);
        btnNueva.setEnabled(!ocupado && cargaCorrecta);
        btnEditar.setEnabled(haySeleccion);
        btnEstado.setEnabled(haySeleccion);
        btnEstado.setText(categoria == null ? "Cambiar estado"
                : categoria.estaActivo() ? "Desactivar" : "Activar");
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
