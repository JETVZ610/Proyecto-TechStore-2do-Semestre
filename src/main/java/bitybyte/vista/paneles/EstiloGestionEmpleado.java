package bitybyte.vista.paneles;

import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.SelectorFecha;
import com.formdev.flatlaf.ui.FlatStylingSupport.StyleableBorder;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

final class EstiloGestionEmpleado {
    static final int ALTO_ACCION_TABLA = 54;
    static final String ALTO_FILTRO = "h 38!";

    private EstiloGestionEmpleado() {}

    static JPanel encabezado(String texto, JButton actualizar) {
        JPanel titulo = PanelInventario.titulo(texto, 32);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        acciones.setOpaque(false);
        acciones.add(actualizar);
        titulo.add(acciones, BorderLayout.EAST);
        return titulo;
    }

    static JPanel listado(JPanel superficie, JComponent informacion, JButton... botones) {
        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.add(superficie);
        cuerpo.add(Box.createVerticalStrut(12));
        cuerpo.add(filaAcciones(informacion, botones));
        cuerpo.add(Box.createVerticalGlue());
        return cuerpo;
    }

    static JPanel filaAcciones(JComponent informacion, JButton... botones) {
        JPanel pie = new JPanel(new BorderLayout(10, 0));
        pie.setOpaque(false);
        pie.setAlignmentX(Component.LEFT_ALIGNMENT);
        informacion.setFont(Tema.FUENTE_PEQUENA);
        pie.add(informacion, BorderLayout.CENTER);
        pie.add(acciones(botones), BorderLayout.EAST);
        int alturaAcciones = pie.getPreferredSize().height;
        pie.setMinimumSize(new Dimension(0, alturaAcciones));
        pie.setMaximumSize(new Dimension(Integer.MAX_VALUE, alturaAcciones));
        return pie;
    }

    static void configurarTabla(JTable tabla, BooleanSupplier oscuro, int[] anchos, IntUnaryOperator alineacion) {
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(42);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setFont(Tema.FUENTE_NORMAL);
        tabla.setTableHeader(PanelInventario.encabezadoTabla(tabla, alineacion));
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionada,
                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(tabla, valor, seleccionada, foco, fila, columna);
                if (!seleccionada) {
                    setBackground(fila % 2 == 0 ? tabla.getBackground() : PanelInventario.fondoCampo(oscuro.getAsBoolean()));
                }
                setHorizontalAlignment(alineacion.applyAsInt(columna));
                setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
                return this;
            }
        };
        for (int i = 0; i < anchos.length; i++) {
            var columna = tabla.getColumnModel().getColumn(i);
            columna.setPreferredWidth(anchos[i]);
            columna.setCellRenderer(renderer);
        }
    }

    static void aplicarTemaTabla(JTable tabla, JScrollPane scroll, JPanel superficie, boolean oscuro) {
        Color fondo = PanelInventario.fondoTarjeta(oscuro);
        Color texto = Tema.paletaAcceso(oscuro).texto();
        superficie.setBackground(fondo);
        tabla.setBackground(fondo);
        tabla.setForeground(texto);
        tabla.setSelectionBackground(Color.decode(oscuro ? "#304A67" : "#DCEAF6"));
        tabla.setSelectionForeground(texto);
        scroll.getViewport().setBackground(fondo);
        scroll.getVerticalScrollBar().setUnitIncrement(tabla.getRowHeight());
    }

    static void aplicarTema(JComponent contenido, boolean oscuro) {
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        contenido.setBackground(paleta.fondo());
        PanelInventario.aplicarColores(contenido, paleta, PanelInventario.fondoCampo(oscuro));
        aplicarTemaControles(contenido, paleta, oscuro);
    }

    private static void aplicarTemaControles(Component componente, Tema.PaletaAcceso paleta, boolean oscuro) {
        Color campo = PanelInventario.fondoCampo(oscuro);
        Color borde = oscuro ? Color.decode("#43536D") : Tema.BORDE;
        Color seleccion = Color.decode(oscuro ? "#304A67" : "#DCEAF6");
        if (componente instanceof JSpinner spinner) {
            spinner.setBackground(campo);
            spinner.setForeground(paleta.texto());
            aplicarEstiloConBorde(spinner, Map.of(), borde);
        }
        if (componente instanceof JComboBox<?> combo) {
            aplicarEstiloConBorde(combo, Map.of("popupBackground", campo, "buttonBackground", campo,
                    "buttonFocusedBackground", campo, "buttonArrowColor", paleta.textoSecundario(),
                    "focusedBackground", campo, "disabledBackground", campo), borde);
            var renderer = new DefaultListCellRenderer();
            combo.setRenderer((lista, valor, indice, seleccionada, foco) -> {
                Component opcion = renderer.getListCellRendererComponent(lista, valor, indice, seleccionada, foco);
                opcion.setBackground(seleccionada ? seleccion : campo);
                opcion.setForeground(combo.isEnabled() ? paleta.texto() : paleta.textoSecundario());
                return opcion;
            });
        } else if (componente instanceof JTextField entrada) {
            Color lectura = oscuro ? Color.decode("#1B283E") : Tema.FONDO;
            Map<String, Object> estilo = new HashMap<>(Map.of("focusedBackground", campo,
                    "disabledBackground", lectura, "inactiveBackground", lectura));
            if (entrada instanceof JPasswordField) {
                estilo.put("showRevealButton", true);
            }
            aplicarEstiloConBorde(entrada, estilo, borde);
            entrada.setBackground(entrada.isEditable() ? campo : lectura);
            entrada.setSelectionColor(seleccion);
            entrada.setSelectedTextColor(paleta.texto());
        } else if (componente instanceof Container padre) {
            for (Component hijo : padre.getComponents()) {
                aplicarTemaControles(hijo, paleta, oscuro);
            }
        }
    }

    private static void aplicarEstiloConBorde(JComponent componente, Map<String, Object> propiedades, Color colorBorde) {
        Map<String, Object> estilo = new HashMap<>(propiedades);
        // Swing retira el borde del campo interno del selector numérico.
        if (!(componente.getParent() instanceof JSpinner.DefaultEditor)
                && componente.getBorder() instanceof StyleableBorder borde
                && borde.getStyleableInfos().containsKey("borderColor")) {
            estilo.put("borderColor", colorBorde);
        }
        componente.putClientProperty("FlatLaf.style", estilo);
    }

    static Color colorMensaje(Color tipo, boolean oscuro) {
        if (Tema.ERROR.equals(tipo)) {
            return oscuro ? Color.decode("#FCA5A5") : Tema.ERROR;
        }
        if (Tema.EXITO.equals(tipo)) {
            return oscuro ? Color.decode("#86EFAC") : Color.decode("#166534");
        }
        if (Tema.ADVERTENCIA.equals(tipo)) {
            return oscuro ? Color.decode("#FCD34D") : Color.decode("#92400E");
        }
        return Tema.paletaAcceso(oscuro).textoSecundario();
    }

    static JTextArea texto(String texto, int columnas) {
        JTextArea area = new JTextArea(texto, 0, columnas);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setFont(Tema.FUENTE_NORMAL);
        area.setSize(area.getPreferredSize().width, Short.MAX_VALUE);
        area.setCaretPosition(0);
        return area;
    }

    static JButton boton(String texto, boolean principal, int ancho) {
        JButton boton = new BotonDegradado(texto, principal, 20);
        boton.setPreferredSize(new Dimension(ancho, ALTO_ACCION_TABLA));
        return boton;
    }

    private static JPanel acciones(JButton... botones) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        panel.setOpaque(false);
        for (JButton boton : botones) {
            panel.add(boton);
        }
        return panel;
    }

    static JDialog dialogo(Component padre, String nombre, JComponent cuerpo, boolean oscuro, JButton... botones) {
        Window propietario = padre instanceof Window ventana ? ventana : SwingUtilities.getWindowAncestor(padre);
        JDialog dialogo = new JDialog(propietario, nombre, Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel contenido = new JPanel(new BorderLayout(0, 14));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 20, 15, 20));
        JPanel titulo = PanelInventario.titulo(nombre, 28);
        titulo.setPreferredSize(new Dimension(0, 62));
        contenido.add(titulo, BorderLayout.NORTH);
        contenido.add(cuerpo, BorderLayout.CENTER);
        contenido.add(acciones(botones), BorderLayout.SOUTH);
        aplicarTema(contenido, oscuro);
        dialogo.setContentPane(contenido);
        dialogo.getRootPane().registerKeyboardAction(e -> {
            if (dialogo.getDefaultCloseOperation() == WindowConstants.DISPOSE_ON_CLOSE) {
                dialogo.dispose();
            }
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        return dialogo;
    }

    static boolean confirmar(Component padre, String titulo, JComponent cuerpo, String accion, boolean oscuro) {
        return confirmar(padre, titulo, cuerpo, accion, oscuro, false);
    }

    static boolean confirmar(Component padre, String titulo, JComponent cuerpo, String accion,
                             boolean oscuro, boolean confirmarConEnter) {
        JButton cancelar = boton("Cancelar", false, 150);
        JButton confirmar = boton(accion, true, 156);
        JDialog dialogo = dialogo(padre, titulo, cuerpo, oscuro, cancelar, confirmar);
        boolean[] aceptado = {false};
        cancelar.addActionListener(e -> dialogo.dispose());
        confirmar.addActionListener(e -> {
            aceptado[0] = true;
            dialogo.dispose();
        });
        dialogo.getRootPane().setDefaultButton(confirmarConEnter ? confirmar : cancelar);
        dialogo.setResizable(false);
        dialogo.pack();
        dialogo.setLocationRelativeTo(padre);
        dialogo.setVisible(true);
        return aceptado[0];
    }

    static void campo(JPanel panel, String texto, JComponent componente) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.FUENTE_NORMAL);
        if (componente instanceof SelectorFecha selector) {
            selector.asociarEtiqueta(etiqueta);
        } else {
            etiqueta.setLabelFor(componente);
        }
        componente.setFont(Tema.FUENTE_NORMAL);
        panel.add(etiqueta);
        panel.add(componente, "growx, h 38!");
    }

    static JPanel campos() {
        JPanel formulario = new JPanel(new MigLayout("insets 0, fillx, wrap 2, gap 10 8", "[][grow,fill]"));
        formulario.setOpaque(false);
        return formulario;
    }

    static final class ModeloTabla extends AbstractTableModel {
        private final String[] columnas;
        private final Class<?>[] tipos;
        private List<Object[]> filas = List.of();

        ModeloTabla(String... columnas) {
            this(columnas, new Class<?>[0]);
        }

        ModeloTabla(String[] columnas, Class<?>... tipos) {
            this.columnas = columnas;
            this.tipos = tipos;
        }

        void mostrar(List<Object[]> filas) {
            this.filas = filas;
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return filas.size(); }
        @Override public int getColumnCount() { return columnas.length; }
        @Override public String getColumnName(int columna) { return columnas[columna]; }
        @Override public Class<?> getColumnClass(int columna) { return tipos.length == 0 ? Object.class : tipos[columna]; }
        @Override public Object getValueAt(int fila, int columna) { return filas.get(fila)[columna]; }
    }
}
