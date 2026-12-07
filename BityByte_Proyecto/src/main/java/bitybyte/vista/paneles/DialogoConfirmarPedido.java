package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.PedidoDAO;
import bitybyte.DAO.PedidoDAO.DatosPedido;
import bitybyte.DAO.VentaDAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

class DialogoConfirmarPedido extends JDialog {

    private final Sesion sesion;
    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final Tema.PaletaAcceso paleta;
    private final JCheckBox usarPrincipal = new JCheckBox("Usar mi dirección principal", true);
    private final JComboBox<OpcionCiudad> ciudades = new JComboBox<>();
    private final JTextField calle = new JTextField(20);
    private final JTextField secundaria = new JTextField(20);
    private final JTextField referencia = new JTextField(20);
    private final CardLayout vistas = new CardLayout();
    private final JPanel paginas = new JPanel(vistas);
    private final BotonVisual tabEntrega = pestaña("Ubicación de Envío");
    private final BotonVisual tabPago = pestaña("Método de Pago");
    private final JPanel opcionesPago = new JPanel(new MigLayout("insets 0, wrap 1, gapy 8px", "[center]"));
    private final List<OpcionPago> botonesPago = new ArrayList<>();
    private final JButton confirmar = new BotonDegradado("Confirmar Compra", true);
    private final List<JLabel> importesPago = List.of(new JLabel(" "), new JLabel(" "), new JLabel(" "));
    private final JLabel lblMensaje = new JLabel(" ");
    private DatosPedido datos;
    private Metodo metodoSeleccionado;
    private Comprobante comprobante;
    private Direccion destinoConfirmado;
    private boolean ocupado;
    private boolean rellenando;

    private record OpcionCiudad(Ciudad ciudad) {
        @Override
        public String toString() {
            return ciudad.getNombreCiudad() + ", " + ciudad.getProvincia();
        }
    }

    DialogoConfirmarPedido(Window ventana, Sesion sesion, boolean oscuro) {
        super(ventana, "Confirmar pedido", ModalityType.APPLICATION_MODAL);
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        paleta = Tema.paletaAcceso(oscuro);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        configurarVista();
        pack();
        GraphicsConfiguration pantalla = getGraphicsConfiguration();
        Rectangle limites = pantalla.getBounds();
        Insets bordes = Toolkit.getDefaultToolkit().getScreenInsets(pantalla);
        setSize(Math.min(getWidth(), limites.width - bordes.left - bordes.right),
                Math.min(getHeight(), limites.height - bordes.top - bordes.bottom));
        setLocationRelativeTo(ventana);
    }

    Comprobante abrir() {
        cargar();
        setVisible(true);
        return comprobante;
    }

    Direccion getDestinoConfirmado() {
        return destinoConfirmado;
    }

    private void configurarVista() {
        JPanel contenido = new JPanel(new MigLayout("insets 17px 20px 14px, fillx, wrap 1, gapy 8px",
                "[604px:pref,grow,fill]"));
        contenido.setBackground(paleta.fondo());
        JLabel titulo = etiqueta("Confirma tus Datos", Tema.TAMANO_TITULO_TIENDA);
        titulo.setFont(Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA));
        contenido.add(titulo);
        JPanel indicaciones = new JPanel(new GridLayout(2, 1));
        indicaciones.setOpaque(false);
        indicaciones.add(etiqueta("Rellena los campos con tus datos para confirmar tu compra!", 16));
        indicaciones.add(etiqueta("Verifica que tu dirección y los precios sean correctos.", 16));
        contenido.add(indicaciones);

        JPanel pestañas = new JPanel(new GridLayout(1, 2, 20, 0));
        pestañas.setOpaque(false);
        pestañas.add(tabEntrega);
        pestañas.add(tabPago);
        contenido.add(pestañas, "gaptop 10px");
        paginas.setOpaque(false);
        paginas.add(crearEntrega(), "entrega");
        paginas.add(crearPago(), "pago");
        contenido.add(paginas, "growx");
        lblMensaje.setFont(Tema.fuenteInter(13));
        contenido.add(lblMensaje, "w 0:pref");
        JScrollPane scroll = new JScrollPane(contenido);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        setContentPane(scroll);

        tabEntrega.addActionListener(e -> mostrarPagina(true));
        tabPago.addActionListener(e -> mostrarPagina(false));
        usarPrincipal.addActionListener(e -> {
            if (usarPrincipal.isSelected()) {
                rellenarDireccion();
            }
        });
        ciudades.addActionListener(e -> desmarcarDireccionPrincipal());
        DocumentListener cambiosDireccion = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { desmarcarDireccionPrincipal(); }
            @Override public void removeUpdate(DocumentEvent e) { desmarcarDireccionPrincipal(); }
            @Override public void changedUpdate(DocumentEvent e) { desmarcarDireccionPrincipal(); }
        };
        for (JTextField campo : List.of(calle, secundaria, referencia)) {
            campo.getDocument().addDocumentListener(cambiosDireccion);
        }
        confirmar.addActionListener(e -> confirmar());
        mostrarPagina(true);
        actualizarControles();
    }

    private JLabel etiqueta(String texto, float tamaño) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(paleta.texto());
        etiqueta.setFont(Tema.fuenteInter(tamaño));
        return etiqueta;
    }

    private BotonVisual pestaña(String texto) {
        BotonVisual boton = new BotonVisual(texto);
        boton.setContentAreaFilled(false);
        boton.setFont(Tema.fuenteInter(23).deriveFont(Font.BOLD));
        return boton;
    }

    private void mostrarPagina(boolean entrega) {
        vistas.show(paginas, entrega ? "entrega" : "pago");
        configurarPestaña(tabEntrega, entrega);
        configurarPestaña(tabPago, !entrega);
        tabEntrega.getAccessibleContext().setAccessibleDescription(entrega ? "Pestaña activa" : null);
        tabPago.getAccessibleContext().setAccessibleDescription(entrega ? null : "Pestaña activa");
    }

    private void configurarPestaña(JButton boton, boolean seleccionada) {
        boton.setForeground(seleccionada ? paleta.texto() : paleta.textoSecundario());
        boton.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0,
                seleccionada ? paleta.texto() : paleta.fondo()));
    }

    private JPanel crearEntrega() {
        JPanel entrega = new JPanel(new MigLayout("insets 10px 0 0, fillx", "[grow,center]"));
        entrega.setOpaque(false);
        JPanel campos = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 4px", "[0:324px:324px,grow,fill]"));
        campos.setOpaque(false);
        usarPrincipal.setOpaque(false);
        usarPrincipal.setFont(Tema.fuenteInter(16));
        usarPrincipal.setForeground(paleta.texto());
        campos.add(usarPrincipal, "alignx center, gapbottom 6px");
        agregarCampo(campos, "Ciudad de entrega", ciudades);
        agregarCampo(campos, "Calle principal", calle);
        agregarCampo(campos, "Calle secundaria (opcional)", secundaria);
        agregarCampo(campos, "Referencia (opcional)", referencia);
        entrega.add(campos, "growx 0");
        return entrega;
    }

    private void agregarCampo(JPanel panel, String texto, JComponent campo) {
        JLabel titulo = etiqueta(texto, 14);
        titulo.setLabelFor(campo);
        campo.setFont(Tema.fuenteInter(15));
        campo.setBackground(paleta.fondo());
        campo.setForeground(paleta.texto());
        if (campo instanceof JTextField entrada) {
            entrada.setCaretColor(paleta.texto());
        }
        panel.add(titulo);
        panel.add(campo, "h 34!, gapbottom 4px");
    }

    private JPanel crearPago() {
        JPanel pago = new JPanel(new MigLayout("insets 12px 0 0, fillx, wrap 1, gapy 10px", "[grow,fill]"));
        pago.setOpaque(false);
        opcionesPago.setOpaque(false);
        pago.add(opcionesPago, "alignx center, growx 0, hmin 272");
        JPanel pie = new JPanel(new MigLayout("insets 0, fillx", "[grow,fill][]", "[center]"));
        pie.setOpaque(false);
        pie.add(crearResumenImportes(importesPago));
        pie.add(confirmar, "w 184!, h 52!");
        pago.add(pie);
        return pago;
    }

    private JPanel crearResumenImportes(List<JLabel> importes) {
        JPanel resumen = new JPanel(new GridLayout(0, 1, 0, 3));
        resumen.setOpaque(false);
        for (JLabel importe : importes) {
            importe.setForeground(paleta.texto());
            importe.setFont(Tema.fuenteInter(14));
            resumen.add(importe);
        }
        importes.get(2).setFont(Tema.fuenteInter(14).deriveFont(Font.BOLD));
        return resumen;
    }

    private void desmarcarDireccionPrincipal() {
        if (!rellenando && usarPrincipal.isSelected()) {
            usarPrincipal.setSelected(false);
        }
    }

    private void rellenarDireccion() {
        Direccion direccion = datos == null ? null : datos.direccionPrincipal();
        if (direccion == null) {
            return;
        }
        rellenando = true;
        try {
            OpcionCiudad seleccion = null;
            for (int i = 0; i < ciudades.getItemCount(); i++) {
                OpcionCiudad opcion = ciudades.getItemAt(i);
                if (opcion.ciudad().getIdCiudad() == direccion.getCiudad().getIdCiudad()) {
                    seleccion = opcion;
                    break;
                }
            }
            if (seleccion == null) {
                seleccion = new OpcionCiudad(direccion.getCiudad());
                ciudades.addItem(seleccion);
            }
            ciudades.setSelectedItem(seleccion);
            calle.setText(direccion.getCallePrincipal());
            secundaria.setText(direccion.getCalleSecundaria());
            referencia.setText(direccion.getReferencia());
        } finally {
            rellenando = false;
        }
    }

    private void cargar() {
        ocupado = true;
        actualizarControles();
        mensaje("Consultando carrito y datos del pedido...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<DatosPedido, Void>() {
            private List<Ciudad> catalogo;

            @Override
            protected DatosPedido doInBackground() throws Exception {
                DatosPedido pedido = pedidoDAO.preparar(sesion.getIdPersona(), sesion.getIdCarrito());
                catalogo = new CiudadDAO().listar();
                return pedido;
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                ocupado = false;
                try {
                    mostrarDatos(get(), catalogo);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("Se interrumpió la consulta. Vuelve al carrito.", Tema.ERROR);
                } catch (ExecutionException e) {
                    mostrarFallo(e, "No fue posible consultar los datos del pedido.");
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarDatos(DatosPedido pedido, List<Ciudad> catalogo) {
        datos = pedido;
        rellenando = true;
        for (Ciudad ciudad : catalogo) {
            ciudades.addItem(new OpcionCiudad(ciudad));
        }
        ciudades.setSelectedIndex(-1);
        rellenando = false;
        usarPrincipal.setSelected(pedido.direccionPrincipal() != null);
        rellenarDireccion();
        cargarMetodos(pedido.metodos());
        Importes importes = VentaDAO.calcularImportes(pedido.lineas(), pedido.iva().porcentaje());
        importesPago.get(0).setText("Subtotal: $" + importes.subtotal().toPlainString());
        importesPago.get(1).setText("IVA (" + pedido.iva().porcentaje().toPlainString()
                + "%): $" + importes.iva().toPlainString());
        importesPago.get(2).setText("Total: $" + importes.total().toPlainString());
        mensaje(botonesPago.isEmpty() ? "No hay métodos de pago disponibles." : " ", paleta.textoSecundario());
    }

    private void cargarMetodos(List<Metodo> metodos) {
        ButtonGroup grupo = new ButtonGroup();
        List<Metodo> disponibles = metodos.stream()
                .filter(metodo -> !"efectivo".equalsIgnoreCase(metodo.nombre().strip()))
                .sorted(Comparator.comparing(IconoPago::de))
                .toList();
        for (Metodo metodo : disponibles) {
            IconoPago icono = IconoPago.de(metodo);
            OpcionPago opcion = new OpcionPago(icono == IconoPago.OTRO ? metodo.nombre() : icono.etiqueta, icono);
            opcion.addActionListener(e -> {
                metodoSeleccionado = metodo;
                actualizarControles();
            });
            grupo.add(opcion);
            botonesPago.add(opcion);
        }
        for (int i = 0; i < botonesPago.size(); i += 3) {
            JPanel fila = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
            fila.setOpaque(false);
            botonesPago.subList(i, Math.min(i + 3, botonesPago.size())).forEach(fila::add);
            opcionesPago.add(fila);
        }
        opcionesPago.revalidate();
        opcionesPago.repaint();
    }

    private class OpcionPago extends JToggleButton {
        OpcionPago(String texto, IconoPago icono) {
            super(texto, icono);
            setFont(Tema.fuenteInter(14));
            setForeground(paleta.texto());
            setContentAreaFilled(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(130, 132));
            setVerticalAlignment(SwingConstants.CENTER);
            setVerticalTextPosition(SwingConstants.BOTTOM);
            setHorizontalTextPosition(SwingConstants.CENTER);
            setIconTextGap(7);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (isSelected() || (isEnabled() && (getModel().isRollover() || hasFocus()))) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color acento = paleta.textoHover();
                dibujo.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(),
                        isSelected() ? 44 : 20));
                dibujo.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 13, 13);
                dibujo.setColor(acento);
                dibujo.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 13, 13);
                dibujo.dispose();
            }
            super.paintComponent(g);
        }
    }

    private enum IconoPago implements Icon {
        DEBITO("Débito", "debito.png", 100),
        CREDITO("Crédito", "credito.png", 100),
        TRANSFERENCIA("Transferencia", "transferencia.png", 100),
        PAYPAL("Paypal", "paypal.png", 88),
        DEUNA("DeUna", "deuna.png", 84),
        OTRO("Pago", null, 0);

        private final String etiqueta;
        private final ImageIcon imagen;

        IconoPago(String etiqueta, String archivo, int tamaño) {
            this.etiqueta = etiqueta;
            imagen = archivo == null ? null : CargadorImagenes.cargar("imagenes/pagos/" + archivo, tamaño, tamaño);
        }

        static IconoPago de(Metodo metodo) {
            return switch (metodo.nombre().strip().toLowerCase(Locale.ROOT)) {
                case "tarjeta de débito", "tarjeta de debito", "débito", "debito" -> DEBITO;
                case "tarjeta de crédito", "tarjeta de credito", "crédito", "credito" -> CREDITO;
                case "transferencia bancaria", "transferencia" -> TRANSFERENCIA;
                case "paypal" -> PAYPAL;
                case "deuna" -> DEUNA;
                default -> OTRO;
            };
        }

        @Override public int getIconWidth() { return 108; }
        @Override public int getIconHeight() { return 100; }

        @Override
        public void paintIcon(Component componente, Graphics dibujo, int x, int y) {
            if (imagen != null) {
                imagen.paintIcon(componente, dibujo,
                        x + (getIconWidth() - imagen.getIconWidth()) / 2,
                        y + (getIconHeight() - imagen.getIconHeight()) / 2);
            }
        }
    }

    private void confirmar() {
        Metodo metodo = metodoSeleccionado;
        if (datos == null || metodo == null || ocupado) {
            return;
        }
        Direccion direccion;
        try {
            direccion = direccionElegida();
        } catch (IllegalArgumentException e) {
            mostrarPagina(true);
            mensaje(e.getMessage(), Tema.ERROR);
            return;
        }

        JTextArea revision = new JTextArea("Entrega: " + direccion.formatearDireccion()
                + "\nMétodo de pago: " + metodo.nombre(), 4, 38);
        revision.setEditable(false);
        revision.setFocusable(false);
        revision.setFont(Tema.fuenteInter(14));
        revision.setLineWrap(true);
        revision.setWrapStyleWord(true);
        revision.setBackground(paleta.fondo());
        revision.setForeground(paleta.texto());
        JScrollPane scrollRevision = new JScrollPane(revision);
        scrollRevision.setBorder(BorderFactory.createEmptyBorder());
        JPanel confirmacion = new JPanel(new BorderLayout(0, 8));
        confirmacion.setBackground(paleta.fondo());
        confirmacion.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        confirmacion.add(scrollRevision, BorderLayout.CENTER);
        confirmacion.add(crearResumenImportes(importesPago.stream()
                .map(importe -> new JLabel(importe.getText())).toList()), BorderLayout.SOUTH);
        String[] opciones = {"Sí", "No"};
        if (JOptionPane.showOptionDialog(this, confirmacion, "Confirmar pago y pedido",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[1])
                != JOptionPane.YES_OPTION) {
            return;
        }

        DatosPedido revisados = datos;
        ocupado = true;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        actualizarControles();
        mensaje("Guardando pedido, pago y factura...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Comprobante, Void>() {
            @Override
            protected Comprobante doInBackground() throws Exception {
                return pedidoDAO.confirmar(sesion.getIdPersona(), sesion.getIdCarrito(),
                        revisados.lineas(), metodo.id(), revisados.iva(), direccion);
            }

            @Override
            protected void done() {
                ocupado = false;
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                try {
                    comprobante = get();
                    destinoConfirmado = direccion;
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    datos = null;
                    mensaje("No se pudo confirmar el resultado. Vuelve al carrito y actualízalo.", Tema.ERROR);
                } catch (ExecutionException e) {
                    if (!(e.getCause() instanceof IllegalArgumentException)) {
                        datos = null;
                    }
                    mostrarFallo(e, "No se pudo confirmar el resultado. Vuelve al carrito y actualízalo.");
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private Direccion direccionElegida() {
        if (usarPrincipal.isSelected()) {
            return datos.direccionPrincipal();
        }

        OpcionCiudad opcion = (OpcionCiudad) ciudades.getSelectedItem();
        return new Direccion(opcion == null ? null : opcion.ciudad(), calle.getText().trim(),
                secundaria.getText().trim(), referencia.getText().trim());
    }

    private void actualizarControles() {
        boolean disponible = !ocupado && datos != null;
        usarPrincipal.setEnabled(disponible && datos.direccionPrincipal() != null);
        ciudades.setEnabled(disponible);
        calle.setEnabled(disponible);
        secundaria.setEnabled(disponible);
        referencia.setEnabled(disponible);
        botonesPago.forEach(boton -> boton.setEnabled(disponible));
        confirmar.setEnabled(disponible && metodoSeleccionado != null);
    }

    private void mostrarFallo(ExecutionException e, String defecto) {
        Throwable causa = e.getCause();
        mensaje(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                || causa instanceof SecurityException ? causa.getMessage() : defecto, Tema.ERROR);
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setText(texto);
        lblMensaje.setForeground(Tema.ERROR.equals(color) && paleta.fondo().getRed() < 100
                ? new Color(255, 165, 172) : (Tema.ERROR.equals(color) ? color : paleta.textoSecundario()));
        lblMensaje.setToolTipText(texto.isBlank() ? null : texto);
    }
}
