package bitybyte.vista.paneles;

import bitybyte.DAO.ProveedorDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.enums.EstadoProducto;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.modelo.inventario.Producto;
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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class PanelProveedores extends JPanel {

    private final Sesion sesion;
    private final ProveedorDAO proveedorDAO = new ProveedorDAO();
    private final JButton btnRegistrar = new BotonDegradado("Registrar Proveedor", false, 19);
    private final JButton btnRegistrarProducto = new BotonDegradado("Registrar Producto Ofrecido", true, 20);
    private final JButton btnOfertas = new BotonDegradado("Ver Ofertas", false, 19);
    private final JButton btnActualizar = new BotonVisual("Actualizar");
    private final JButton btnDetalle = new BotonDegradado("Ver Detalle", false, 19);
    private final JButton btnEditar = new BotonDegradado("Editar", false, 19);
    private final JButton btnEstado = new BotonDegradado("Desactivar", true, 19);
    private final JButton btnComprar = new BotonDegradado("Realizar Compra", true, 23);
    private final JTextField txtBuscar = new JTextField();
    private final JComboBox<String> cmbEstado = new JComboBox<>(new String[]{"Todos los estados", "Activos", "Inactivos"});
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"RUC", "Razón social", "Correo", "Estado"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };

    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private final JScrollPane scrollTabla = new JScrollPane(tabla);
    private final Pagina pagina = new Pagina();
    private final JScrollPane desplazamiento = new JScrollPane(pagina);
    private final PanelComparacionOfertas comparacion;
    private PanelInventario.Superficie cuadro;
    private boolean oscuro;
    private List<Proveedor> proveedores = List.of();
    private boolean ocupado;
    private boolean guardando;
    private boolean cargaCorrecta;

    public PanelProveedores(Sesion sesion, boolean oscuro) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PROVEEDORES)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }

        this.sesion = sesion;
        this.oscuro = oscuro;
        comparacion = sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)
                ? new PanelComparacionOfertas(sesion, oscuro, this::editarPendiente) : null;
        setLayout(new BorderLayout());
        inicializarComponentes();
        aplicarTema(oscuro);
        actualizarControles();
    }

    private void inicializarComponentes() {
        pagina.setLayout(new MigLayout("insets 15 28 20 28, fillx, wrap 1, gapy 10", "[grow,fill]"));
        JPanel encabezado = new JPanel(new BorderLayout(10, 0));
        encabezado.setOpaque(false);
        JPanel titulo = PanelInventario.titulo("Gestion de Proveedores", 27);
        encabezado.add(titulo, BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        acciones.setOpaque(false);
        acciones.add(btnActualizar);
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS)) {
            btnComprar.setPreferredSize(new Dimension(208, 55));
            acciones.add(btnComprar);
        }
        encabezado.add(acciones, BorderLayout.EAST);
        pagina.add(encabezado);

        JLabel registrados = new JLabel("Proveedores Registrados");
        registrados.setFont(Tema.fuenteInter(22));
        pagina.add(registrados, "gaptop 2");
        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por RUC o razón social...");
        txtBuscar.getAccessibleContext().setAccessibleName("Buscar proveedor");
        cmbEstado.getAccessibleContext().setAccessibleName("Estado del proveedor");
        JPanel busqueda = new JPanel(new MigLayout("insets 0, fillx, gap 10", "[grow,fill][161!,fill][210!,fill]"));
        busqueda.setOpaque(false);
        busqueda.add(txtBuscar, "wmin 0, h 40!");
        busqueda.add(cmbEstado, "h 40!");
        busqueda.add(btnRegistrar, "h 49!");
        pagina.add(busqueda);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(40);
        tabla.setFillsViewportHeight(true);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setTableHeader(PanelInventario.encabezadoTabla(tabla, columna -> SwingConstants.LEFT));
        tabla.setRowSorter(filtros);
        int[] anchos = {135, 275, 330, 97};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccion,
                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(t, valor, seleccion, foco, fila, columna);
                if (!seleccion) {
                    setBackground(fila % 2 == 0 ? t.getBackground() : PanelInventario.fondoCampo(oscuro));
                }
                setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 9));
                setToolTipText(valor == null ? null : valor.toString());
                return this;
            }
        });
        cuadro = PanelInventario.tablaAjustable(tabla, scrollTabla, 6);
        filtros.addRowSorterListener(e -> cuadro.revalidate());
        pagina.add(cuadro);

        JPanel pie = new JPanel(new MigLayout("insets 0, fillx, gap 7", "[grow,fill][][][][]"));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, "wmin 0");
        pie.add(btnDetalle, "w 151!, h 51!");
        pie.add(btnEditar, "w 97!, h 51!");
        pie.add(btnOfertas, "w 151!, h 51!");
        pie.add(btnEstado, "w 149!, h 51!");
        pagina.add(pie);

        if (comparacion != null) {
            pagina.add(new JSeparator(), "gaptop 6, gapbottom 3");
            JPanel encabezadoOfertas = new JPanel(new BorderLayout(10, 0));
            encabezadoOfertas.setOpaque(false);
            JLabel resumen = new JLabel("Productos Ofrecidos");
            resumen.setFont(Tema.fuenteInter(22));
            encabezadoOfertas.add(resumen, BorderLayout.CENTER);
            btnRegistrarProducto.setPreferredSize(new Dimension(309, 53));
            encabezadoOfertas.add(btnRegistrarProducto, BorderLayout.EAST);
            pagina.add(encabezadoOfertas);
            pagina.add(comparacion);
        }
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(24);
        add(desplazamiento);
        alEscribir(txtBuscar, this::filtrar);
        cmbEstado.addActionListener(e -> filtrar());

        tabla.getSelectionModel().addListSelectionListener(e -> actualizarControles());
        btnActualizar.addActionListener(e -> cargarProveedores());
        btnRegistrar.addActionListener(e -> abrirFormulario(null));
        btnRegistrarProducto.addActionListener(e -> abrirRegistroProducto());
        btnOfertas.addActionListener(e -> abrirOfertas());
        btnDetalle.addActionListener(e -> mostrarDetalle());
        btnEditar.addActionListener(e -> {
            Proveedor proveedor = obtenerSeleccionado();
            if (proveedor != null) {
                abrirFormulario(proveedor);
            }
        });
        btnEstado.addActionListener(e -> cambiarEstado());
        btnComprar.addActionListener(e -> abrirCompra());
    }

    public void cargarProveedores() {
        cargarProveedores(" ", Tema.TEXTO_SECUNDARIO);
    }

    private void cargarProveedores(String mensaje, Color color) {
        if (ocupado) {
            return;
        }

        mostrarMensaje("Cargando proveedores...", Tema.TEXTO_SECUNDARIO);
        if (comparacion != null) {
            comparacion.cargar();
        }
        ejecutar(() -> proveedorDAO.listar(sesion.getIdPersona()), lista -> {
            mostrarProveedores(lista);
            cargaCorrecta = true;
            mostrarMensaje(mensaje, color);
        }, error -> {
            cargaCorrecta = false;
            mostrarProveedores(List.of());
            mostrarMensaje(error, Tema.ERROR);
        }, Tema.EXITO.equals(color)
                ? mensaje + " Pulsa Actualizar para recargar el listado."
                : "No fue posible cargar los proveedores. Pulsa Actualizar para reintentar.", false);
    }

    private void mostrarProveedores(List<Proveedor> lista) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        proveedores = lista;
        for (Proveedor proveedor : proveedores) {
            modelo.addRow(new Object[]{proveedor.getRuc(), proveedor.getRazonSocial(),
                    proveedor.getCorreo(), proveedor.estaActivo() ? "Activo" : "Inactivo"});
        }
        cuadro.revalidate();
    }

    private void filtrar() {
        String texto = txtBuscar.getText().trim();
        List<RowFilter<DefaultTableModel, Integer>> condiciones = new ArrayList<>(2);
        if (!texto.isEmpty()) {
            condiciones.add(RowFilter.regexFilter("(?iu)" + Pattern.quote(texto), 0, 1));
        }
        if (cmbEstado.getSelectedIndex() > 0) {
            condiciones.add(RowFilter.regexFilter(cmbEstado.getSelectedIndex() == 1 ? "^Activo$" : "^Inactivo$", 3));
        }
        filtros.setRowFilter(condiciones.isEmpty() ? null : RowFilter.andFilter(condiciones));
    }

    private Proveedor obtenerSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        int indice = tabla.convertRowIndexToModel(fila);
        return indice < proveedores.size() ? proveedores.get(indice) : null;
    }

    private void mostrarDetalle() {
        Proveedor proveedor = obtenerSeleccionado();
        if (proveedor == null) {
            return;
        }

        JTextArea detalle = new JTextArea("RUC: " + proveedor.getRuc()
                + "\nRazón social: " + proveedor.getRazonSocial()
                + "\nCorreo electrónico: " + proveedor.getCorreo()
                + "\nDirección: " + proveedor.getDireccion()
                + "\nEstado: " + (proveedor.estaActivo() ? "Activo" : "Inactivo")
                + "\n\nTeléfonos de contacto\n" + String.join("\n", proveedor.getTelefonos()), 10, 36);
        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        detalle.setCaretPosition(0);
        detalle.setFocusable(false);
        detalle.setCursor(Cursor.getDefaultCursor());
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this), "Detalle del Proveedor",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialogo.setResizable(false);
        JPanel formulario = formulario("Detalle del Proveedor");
        formulario.add(new JScrollPane(detalle), "w 390!, h 220!");
        JButton cerrar = new BotonDegradado("Cerrar", false, 19);
        cerrar.addActionListener(e -> dialogo.dispose());
        formulario.add(acciones(cerrar));
        abrirFormularioFijo(dialogo, formulario, cerrar);
    }

    private void abrirCompra() {
        List<Proveedor> activos = proveedores.stream().filter(Proveedor::estaActivo).toList();
        if (activos.isEmpty()) {
            return;
        }
        Window ventana = SwingUtilities.getWindowAncestor(this);
        Integer idCompra = new DialogoCompra(
                ventana, sesion, activos, obtenerSeleccionado(), oscuro).abrir();
        if (idCompra != null) {
            cargarProveedores("Compra #" + idCompra + " confirmada.", Tema.EXITO);
        }
    }

    private void editarPendiente(Producto producto) {
        if (producto == null || producto.getEstado() != EstadoProducto.PENDIENTE) {
            return;
        }
        Window ventana = SwingUtilities.getWindowAncestor(this);
        JDialog dialogo = new JDialog(ventana, "Editar Producto Ofrecido", Dialog.ModalityType.APPLICATION_MODAL);
        PanelEdicionProducto editor = new PanelEdicionProducto(sesion, producto, oscuro, true, dialogo::dispose, () -> {
            dialogo.dispose();
            mostrarMensaje("Producto ofrecido actualizado.", Tema.EXITO);
            comparacion.cargar();
        });
        dialogo.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (!editor.estaGuardando()) {
                    dialogo.dispose();
                }
            }
        });
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialogo.setSize(Math.min(885, pantalla.width), Math.min(665, pantalla.height));
        dialogo.setMinimumSize(new Dimension(Math.min(660, pantalla.width), Math.min(435, pantalla.height)));
        dialogo.setContentPane(editor);
        dialogo.setLocationRelativeTo(this);
        editor.cargarClasificaciones();
        dialogo.setVisible(true);
    }

    private void abrirOfertas() {
        Proveedor proveedor = obtenerSeleccionado();
        if (proveedor != null && new DialogoOfertas(
                SwingUtilities.getWindowAncestor(this), sesion, proveedor, oscuro).abrir() && comparacion != null) {
            comparacion.cargar();
        }
    }

    private void abrirRegistroProducto() {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        JDialog dialogo = new JDialog(ventana, "Registrar producto ofrecido",
                Dialog.ModalityType.APPLICATION_MODAL);
        PanelRegistroProducto registro = new PanelRegistroProducto(sesion, oscuro, producto -> {
            dialogo.dispose();
            mostrarMensaje("Producto #" + producto.getIdProducto() + " registrado como pendiente.", Tema.EXITO);
            if (comparacion != null) {
                comparacion.cargar();
            }
        }, dialogo::dispose);

        dialogo.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                registro.solicitarCancelacion();
            }
        });
        registro.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        dialogo.setContentPane(registro);
        dialogo.setSize(Math.min(930, ventana.getWidth()), Math.min(690, ventana.getHeight()));
        dialogo.setMinimumSize(new Dimension(660, 410));
        dialogo.setLocationRelativeTo(this);
        registro.cargarOpciones();
        dialogo.setVisible(true);
    }

    private void abrirFormulario(Proveedor original) {
        boolean nuevo = original == null;
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this),
                nuevo ? "Registrar Proveedor" : "Editar Proveedor", Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialogo.setResizable(false);

        JTextField txtRuc = new JTextField(nuevo ? "" : original.getRuc(), 28);
        JTextField txtRazon = new JTextField(nuevo ? "" : original.getRazonSocial());
        JTextField txtCorreo = new JTextField(nuevo ? "" : original.getCorreo());
        JTextField txtDireccion = new JTextField(nuevo ? "" : original.getDireccion());
        JTextArea txtTelefonos = new JTextArea(nuevo ? "" : String.join("\n", original.getTelefonos()), 4, 28);
        txtRuc.setEditable(nuevo);

        JPanel campos = formulario(dialogo.getTitle());
        agregarCampo(campos, "RUC", txtRuc);
        agregarCampo(campos, "Razón social", txtRazon);
        agregarCampo(campos, "Correo electrónico", txtCorreo);
        agregarCampo(campos, "Dirección", txtDireccion);
        txtTelefonos.setLineWrap(true);
        txtTelefonos.setWrapStyleWord(true);
        agregarCampo(campos, "Teléfonos (uno por línea)", new JScrollPane(txtTelefonos));

        JButton btnGuardar = new BotonDegradado("Guardar Proveedor", true, 19);
        JButton btnCancelar = new BotonDegradado("Cancelar", false, 19);
        btnCancelar.addActionListener(e -> dialogo.dispose());
        btnGuardar.addActionListener(e -> {
            String ruc = txtRuc.getText().trim();
            String razon = txtRazon.getText().trim();
            String correo = txtCorreo.getText().trim();
            String direccion = txtDireccion.getText().trim();
            List<String> telefonos = Arrays.stream(txtTelefonos.getText().split("\\R"))
                    .map(String::trim).filter(texto -> !texto.isEmpty()).toList();
            int responsable = sesion.getIdPersona();

            establecerFormularioOcupado(dialogo, campos, btnGuardar, btnCancelar, true);
            ejecutar(() -> {
                if (nuevo) {
                    proveedorDAO.insertar(ruc, razon, correo, direccion, telefonos, responsable);
                    return true;
                }
                return proveedorDAO.actualizar(original, razon, correo, direccion, telefonos, responsable);
            }, guardado -> {
                dialogo.dispose();
                if (guardado) {
                    txtBuscar.setText("");
                }
                cargarProveedores(guardado ? (nuevo ? "Proveedor registrado." : "Proveedor actualizado.")
                        : "El proveedor cambió desde la última consulta. Vuelve a abrir su ficha.",
                        guardado ? Tema.EXITO : Tema.ERROR);
            }, mensaje -> {
                establecerFormularioOcupado(dialogo, campos, btnGuardar, btnCancelar, false);
                JOptionPane.showMessageDialog(dialogo, mensaje, "Proveedor", JOptionPane.WARNING_MESSAGE);
            }, "No se pudo confirmar el guardado. Consulta el listado antes de reintentar.", true);
        });

        campos.add(acciones(btnCancelar, btnGuardar));
        abrirFormularioFijo(dialogo, campos, btnGuardar);
    }

    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo) {
        JLabel texto = new JLabel(etiqueta);
        texto.setFont(Tema.fuenteInter(15));
        texto.setLabelFor(campo instanceof JScrollPane scroll ? scroll.getViewport().getView() : campo);
        panel.add(texto);
        panel.add(campo, campo instanceof JScrollPane ? "w 385!, h 88!" : "w 385!, h 37!");
    }

    private JPanel formulario(String titulo) {
        JPanel contenido = new JPanel(new MigLayout("insets 18 22 15 22, fillx, wrap 1, gapy 6", "[grow,fill]"));
        contenido.setBackground(Tema.paletaAcceso(oscuro).fondo());
        JLabel encabezado = new JLabel(titulo);
        encabezado.setFont(Tema.fuenteTechnoma(33));
        contenido.add(encabezado, "gapbottom 8");
        return contenido;
    }

    private JPanel acciones(JButton... botones) {
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 6));
        acciones.setOpaque(false);
        for (JButton boton : botones) {
            boton.setPreferredSize(new Dimension(Math.max(122, boton.getPreferredSize().width + 26), 48));
            acciones.add(boton);
        }
        return acciones;
    }

    private void abrirFormularioFijo(JDialog dialogo, JPanel panel, JButton principal) {
        PanelInventario.aplicarColores(panel, Tema.paletaAcceso(oscuro), PanelInventario.fondoCampo(oscuro));
        dialogo.setContentPane(panel);
        dialogo.getRootPane().setDefaultButton(principal);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private void establecerFormularioOcupado(JDialog dialogo, JPanel campos, JButton guardar,
                                             JButton cancelar, boolean procesando) {
        dialogo.setDefaultCloseOperation(procesando ? WindowConstants.DO_NOTHING_ON_CLOSE
                : WindowConstants.DISPOSE_ON_CLOSE);
        guardar.setText(procesando ? "Guardando..." : "Guardar Proveedor");
        guardar.setEnabled(!procesando);
        cancelar.setEnabled(!procesando);
        for (Component campo : campos.getComponents()) {
            if (campo instanceof JScrollPane scroll) {
                scroll.getViewport().getView().setEnabled(!procesando);
            } else {
                campo.setEnabled(!procesando);
            }
        }
    }

    private void cambiarEstado() {
        Proveedor proveedor = obtenerSeleccionado();
        if (proveedor == null) {
            return;
        }

        boolean activar = !proveedor.estaActivo();
        String accion = activar ? "Activar" : "Desactivar";
        String mensaje = "¿" + accion + " el proveedor «" + proveedor.getRazonSocial() + "»?";
        if (!activar) {
            mensaje += "\nSus compras y asociaciones quedarán registradas.";
        }
        if (JOptionPane.showConfirmDialog(this, mensaje, accion + " proveedor",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        int responsable = sesion.getIdPersona();
        mostrarMensaje("Guardando cambios...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> activar ? proveedorDAO.activar(proveedor.getRuc(), responsable)
                : proveedorDAO.desactivar(proveedor.getRuc(), responsable), cambiado -> {
            String resultado = activar ? "Proveedor activado." : "Proveedor desactivado.";
            cargarProveedores(cambiado ? resultado : "El estado ya cambió. Se actualizó el listado.",
                    cambiado ? Tema.EXITO : Tema.TEXTO_SECUNDARIO);
        }, error -> mostrarMensaje(error, Tema.ERROR),
                "No se pudo confirmar el cambio. Actualiza la lista antes de reintentar.", true);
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
                    alFallar.accept(causa instanceof SecurityException || causa instanceof IllegalArgumentException
                            ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(Tema.TEXTO_SECUNDARIO.equals(color) ? Tema.paletaAcceso(oscuro).textoSecundario() : color);
        lblMensaje.setToolTipText(mensaje);
    }

    private void actualizarControles() {
        Proveedor proveedor = obtenerSeleccionado();
        boolean haySeleccion = !ocupado && cargaCorrecta && proveedor != null;
        btnActualizar.setEnabled(!ocupado);
        btnRegistrar.setEnabled(!ocupado && cargaCorrecta);
        btnRegistrarProducto.setEnabled(!ocupado && cargaCorrecta);
        btnOfertas.setEnabled(haySeleccion);
        btnDetalle.setEnabled(haySeleccion);
        btnEditar.setEnabled(haySeleccion);
        btnEstado.setEnabled(haySeleccion);
        btnComprar.setEnabled(!ocupado && cargaCorrecta && proveedores.stream().anyMatch(Proveedor::estaActivo));
        btnEstado.setText(proveedor == null || proveedor.estaActivo() ? "Desactivar" : "Activar");
    }

    public boolean estaGuardando() {
        return guardando;
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        PanelInventario.aplicarColores(pagina, paleta, PanelInventario.fondoCampo(oscuro));
        setBackground(paleta.fondo());
        pagina.setBackground(paleta.fondo());
        desplazamiento.getViewport().setBackground(paleta.fondo());
        cuadro.setBackground(PanelInventario.fondoTarjeta(oscuro));
        tabla.setBackground(cuadro.getBackground());
        tabla.setForeground(paleta.texto());
        tabla.setSelectionBackground(Color.decode(oscuro ? "#304A67" : "#DCEAF6"));
        tabla.setSelectionForeground(paleta.texto());
        scrollTabla.getViewport().setBackground(cuadro.getBackground());
        if (comparacion != null) {
            comparacion.aplicarTema(oscuro);
        }
        repaint();
    }

    static void alEscribir(JTextField campo, Runnable accion) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { accion.run(); }
            @Override public void removeUpdate(DocumentEvent e) { accion.run(); }
            @Override public void changedUpdate(DocumentEvent e) { accion.run(); }
        });
    }

    static class Pagina extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int eje, int direccion) { return 22; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int eje, int direccion) {
            return Math.max(22, visible.height - 22);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
