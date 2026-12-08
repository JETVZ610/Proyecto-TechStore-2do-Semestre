package bitybyte.vista.paneles;

import bitybyte.DAO.CategoriaDAO;
import bitybyte.DAO.MarcaDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;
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
    private final JButton btnActualizar;
    private final JButton btnEditar;
    private final JButton btnEstado;
    private final JTextField txtBuscar = new JTextField();
    private final JComboBox<String> cmbEstado = new JComboBox<>(new String[]{"Todos los estados", "Activas", "Inactivas"});
    private final JLabel lblMensaje = new JLabel(" ");

    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final TableRowSorter<DefaultTableModel> filtros;
    private JScrollPane scrollCategorias;
    private JPanel tablaCategorias;
    private boolean oscuro;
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
        btnActualizar = new BotonVisual("Actualizar");
        btnNueva = new BotonDegradado("+ Nueva " + tipo.nombre, false, 18);
        btnEditar = new BotonDegradado("Editar Nombre", false, 22);
        btnEstado = new BotonDegradado("Cambiar estado", true, 22);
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
        aplicarTema(Tema.leerModoOscuro());
        actualizarControles();
    }

    private void inicializarComponentes() {
        inicializarListado();

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        cmbEstado.addActionListener(e -> filtrar());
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

    private void inicializarListado() {
        setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));
        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx, wrap 3, gap 12",
                "[grow,fill][175!,fill][195!,fill]"));
        encabezado.setOpaque(false);
        JPanel titulo = PanelInventario.titulo(tipo == Tipo.CATEGORIAS ? "Gestion de Categorias" : "Gestion de Marcas");
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        acciones.setOpaque(false);
        acciones.add(btnActualizar);
        titulo.add(acciones, BorderLayout.EAST);
        encabezado.add(titulo, "span 3, growx");
        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por ID o nombre...");
        txtBuscar.getAccessibleContext().setAccessibleName("Buscar por ID o nombre");
        cmbEstado.getAccessibleContext().setAccessibleName("Estado de la " + nombre);
        encabezado.add(txtBuscar, "wmin 0, h 40!");
        encabezado.add(cmbEstado, "h 40!");
        encabezado.add(btnNueva, "h 44!");
        add(encabezado, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(42);
        tabla.setFillsViewportHeight(true);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setTableHeader(PanelInventario.encabezadoTabla(tabla, PanelClasificaciones::alineacion));
        tabla.setRowSorter(filtros);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(125);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(580);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(250);
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionada,
                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(tabla, valor, seleccionada, foco, fila, columna);
                if (!seleccionada) {
                    setBackground(fila % 2 == 0 ? tabla.getBackground() : PanelInventario.fondoCampo(oscuro));
                }
                setHorizontalAlignment(alineacion(columna));
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setToolTipText(valor == null ? null : valor.toString());
                return this;
            }
        });
        scrollCategorias = new JScrollPane(tabla);
        tablaCategorias = PanelInventario.tablaAjustable(tabla, scrollCategorias);
        filtros.addRowSorterListener(e -> tablaCategorias.revalidate());

        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.add(tablaCategorias);
        cuerpo.add(Box.createVerticalStrut(12));
        JPanel pie = new JPanel(new MigLayout("insets 0, fillx, gap 10", "[grow,fill][][]"));
        pie.setOpaque(false);
        pie.setAlignmentX(Component.LEFT_ALIGNMENT);
        pie.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, "wmin 0");
        pie.add(btnEditar, "w 190!, h 54!");
        pie.add(btnEstado, "w 175!, h 54!");
        cuerpo.add(pie);
        cuerpo.add(Box.createVerticalGlue());
        add(cuerpo, BorderLayout.CENTER);
    }

    private static int alineacion(int columna) {
        return columna == 2 ? SwingConstants.CENTER : SwingConstants.LEFT;
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        PanelInventario.aplicarColores(this, paleta, PanelInventario.fondoCampo(oscuro));
        setBackground(paleta.fondo());
        tablaCategorias.setBackground(PanelInventario.fondoTarjeta(oscuro));
        tabla.setBackground(tablaCategorias.getBackground());
        tabla.setForeground(paleta.texto());
        tabla.setSelectionBackground(Color.decode(oscuro ? "#304A67" : "#DCEAF6"));
        tabla.setSelectionForeground(paleta.texto());
        scrollCategorias.getViewport().setBackground(tabla.getBackground());
        repaint();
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
            mostrarMensaje(mensaje == null ? " " : mensaje, color);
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
        if (tablaCategorias != null) {
            tablaCategorias.revalidate();
        }
    }

    private void filtrar() {
        String texto = txtBuscar.getText().trim();
        List<RowFilter<DefaultTableModel, Integer>> condiciones = new ArrayList<>(2);
        if (!texto.isEmpty()) {
            condiciones.add(RowFilter.regexFilter("(?iu)" + Pattern.quote(texto), 0, 1));
        }
        if (cmbEstado.getSelectedIndex() > 0) {
            condiciones.add(RowFilter.regexFilter(cmbEstado.getSelectedIndex() == 1 ? "^Activa$" : "^Inactiva$", 2));
        }
        filtros.setRowFilter(condiciones.isEmpty() ? null : RowFilter.andFilter(condiciones));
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
        boolean categoria = tipo == Tipo.CATEGORIAS;
        JTextField campo = new JTextField(fila == null ? "" : fila.nombre(), 24);
        SelectorImagenProducto imagen = categoria
                ? new SelectorImagenProducto(fila == null ? null : fila.imagen(), true, true) : null;
        String titulo = (fila == null ? "Agregar Nueva " : "Editar ") + (categoria ? "Categoria" : "Marca");
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this), titulo, Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialogo.setResizable(false);
        JPanel formulario = new JPanel(new MigLayout("insets 18 22 16 22, fillx, wrap 1, gapy 7", "[grow,fill]"));
        JLabel encabezado = new JLabel(titulo);
        encabezado.setFont(Tema.fuenteTechnoma(34));
        formulario.add(encabezado, "gapbottom 9");
        JLabel etiqueta = new JLabel("Nombre de la " + tipo.nombre);
        etiqueta.setFont(Tema.fuenteInter(16));
        etiqueta.setLabelFor(campo);
        formulario.add(etiqueta);
        formulario.add(campo, "w 275!, h 36!, align left, gapbottom 5");
        if (imagen != null) {
            JLabel lblImagen = new JLabel("Imagen");
            lblImagen.setFont(Tema.fuenteInter(16));
            formulario.add(lblImagen);
            formulario.add(imagen, "align left");
        }
        JButton cancelar = new BotonDegradado("Cancelar", false, 19);
        JButton confirmar = new BotonDegradado("Guardar " + tipo.nombre, true, 19);
        JPanel acciones = new JPanel(new MigLayout("insets 0, align right, gap 8", "[][]"));
        acciones.setOpaque(false);
        acciones.add(cancelar, "w 150!, h 47!");
        acciones.add(confirmar, "w 205!, h 47!");
        formulario.add(acciones, "gaptop 10");

        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        formulario.setBackground(paleta.fondo());
        PanelInventario.aplicarColores(formulario, paleta, PanelInventario.fondoCampo(oscuro));
        if (imagen != null) {
            imagen.aplicarTema(paleta, PanelInventario.fondoCampo(oscuro));
        }
        cancelar.addActionListener(e -> dialogo.dispose());
        confirmar.addActionListener(e -> {
            String texto = campo.getText().trim();
            boolean cargandoImagen = imagen != null && imagen.estaCargando();
            if (texto.isEmpty() || texto.length() > 100 || cargandoImagen) {
                JOptionPane.showMessageDialog(dialogo, cargandoImagen
                        ? "Espera a que termine la vista previa." : "Ingresa un nombre de entre 1 y 100 caracteres.",
                        titulo, JOptionPane.WARNING_MESSAGE);
                return;
            }
            var seleccion = imagen == null ? null : imagen.getSeleccion();
            int responsable = sesion.getIdPersona();
            dialogo.dispose();
            if (fila == null) {
                guardar(() -> categoria
                        ? categoriaDAO.insertar(texto, seleccion, responsable) != null
                        : marcaDAO.insertar(texto, responsable) != null, tipo.nombre + " creada.");
            } else if (!texto.equals(fila.nombre()) || seleccion != null) {
                guardar(() -> categoria
                        ? categoriaDAO.actualizar(fila.id(), fila.nombre(), texto, fila.imagen(), seleccion, responsable)
                        : marcaDAO.actualizar(fila.id(), fila.nombre(), texto, responsable), tipo.nombre + " actualizada.");
            }
        });
        dialogo.setContentPane(formulario);
        dialogo.getRootPane().setDefaultButton(confirmar);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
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
        lblMensaje.setForeground(Tema.TEXTO_SECUNDARIO.equals(color)
                ? Tema.paletaAcceso(oscuro).textoSecundario() : color);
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
