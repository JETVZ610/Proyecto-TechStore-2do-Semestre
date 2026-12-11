package bitybyte.vista.paneles;

import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.DAO.VentaLocalDAO;
import bitybyte.DAO.VentaLocalDAO.Articulo;
import bitybyte.DAO.VentaDAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaLocalDAO.DatosVenta;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.modelo.personas.Persona;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.text.ParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static bitybyte.vista.paneles.EstiloGestionEmpleado.ALTO_FILTRO;
import static bitybyte.vista.paneles.EstiloGestionEmpleado.boton;

class DialogoVentaLocal extends JDialog {

    private final Sesion sesion;
    private final Persona cliente;
    private final boolean oscuro;
    private final VentaLocalDAO ventaDAO = new VentaLocalDAO();
    private final JComboBox<Articulo> cmbProductos = new JComboBox<>();
    private final JPanel tarjetasPago = new JPanel(new GridLayout(1, 0, 8, 0));
    private final JSpinner cantidad = new JSpinner(new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1));
    private final JButton btnAgregar = boton("Agregar o Actualizar", false, 221);
    private final JButton btnRetirar = boton("Retirar Línea", false, 150);
    private final JButton btnActualizar = new BotonVisual("Actualizar");
    private final JButton btnCancelar = boton("Cancelar", false, 133);
    private final JButton btnConfirmar = boton("Confirmar Venta", true, 200);
    private final JLabel subtotal = new JLabel("—");
    private final JLabel etiquetaIva = new JLabel("IVA");
    private final JLabel impuesto = new JLabel("—");
    private final JLabel total = new JLabel("—");
    private final JLabel lblMensaje = new JLabel(" ");
    private final EstiloGestionEmpleado.ModeloTabla modelo = new EstiloGestionEmpleado.ModeloTabla(
            "ID", "Producto", "Cantidad", "Precio unitario", "Subtotal");
    private final JTable tabla = new JTable(modelo);
    private final Map<Integer, Linea> lineas = new LinkedHashMap<>();
    private List<Linea> filas = List.of();
    private IVA iva;
    private Metodo metodoSeleccionado;
    private boolean ocupado;
    private boolean requiereActualizar;
    private Comprobante venta;

    DialogoVentaLocal(Window ventana, Sesion sesion, Persona cliente, boolean oscuro) {
        super(ventana, "Nueva Venta", ModalityType.APPLICATION_MODAL);
        this.sesion = sesion;
        this.cliente = cliente;
        this.oscuro = oscuro;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        configurarVista();
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(690, pantalla.width), Math.min(595, pantalla.height)));
        setSize(Math.min(900, pantalla.width), Math.min(710, pantalla.height));
        setLocationRelativeTo(ventana);
    }

    Comprobante abrir() {
        cargar();
        setVisible(true);
        return venta;
    }

    private void configurarVista() {
        JPanel fondo = new JPanel(new BorderLayout(0, 12));
        fondo.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        JTextField comprador = new JTextField(cliente.obtenerNombreCompleto());
        JTextField cedula = new JTextField(cliente.getCedula());
        comprador.setEditable(false);
        cedula.setEditable(false);
        comprador.getAccessibleContext().setAccessibleName("Cliente");
        cedula.getAccessibleContext().setAccessibleName("Cédula");
        JPanel encabezado = new JPanel(new BorderLayout(0, 8));
        encabezado.setOpaque(false);
        encabezado.add(EstiloGestionEmpleado.encabezado("Nueva Venta", btnActualizar), BorderLayout.NORTH);
        JPanel camposCliente = new JPanel(new MigLayout("insets 0, fillx, wrap 2, gap 10 4",
                "[grow,fill][210!,fill]"));
        camposCliente.setOpaque(false);
        JPanel seleccion = new JPanel(new MigLayout("insets 0, fillx, wrap 3, gap 12 4",
                "[grow,fill][86!,fill][221!,fill]", "[][center]"));
        seleccion.setOpaque(false);
        JLabel nombreCliente = new JLabel("Cliente");
        nombreCliente.setLabelFor(comprador);
        JLabel numeroCedula = new JLabel("Cédula");
        numeroCedula.setLabelFor(cedula);
        camposCliente.add(nombreCliente);
        camposCliente.add(numeroCedula);
        camposCliente.add(comprador, "wmin 0, " + ALTO_FILTRO);
        camposCliente.add(cedula, ALTO_FILTRO);
        JLabel producto = new JLabel("Producto");
        producto.setLabelFor(cmbProductos);
        JLabel etiquetaCantidad = new JLabel("Cantidad");
        etiquetaCantidad.setLabelFor(cantidad);
        seleccion.add(producto);
        seleccion.add(etiquetaCantidad, "wrap");
        seleccion.add(cmbProductos, "growx, wmin 0, " + ALTO_FILTRO);
        seleccion.add(cantidad, "w 86!, " + ALTO_FILTRO);
        seleccion.add(btnAgregar, "w 221!, h 48!");
        JPanel camposVenta = new JPanel(new BorderLayout(0, 8));
        camposVenta.setOpaque(false);
        camposVenta.add(camposCliente, BorderLayout.NORTH);
        camposVenta.add(seleccion, BorderLayout.CENTER);
        encabezado.add(camposVenta, BorderLayout.CENTER);
        fondo.add(encabezado, BorderLayout.NORTH);

        EstiloGestionEmpleado.configurarTabla(tabla, () -> oscuro, new int[]{64, 248, 82, 125, 123},
                columna -> switch (columna) {
                    case 2 -> SwingConstants.CENTER;
                    case 3, 4 -> SwingConstants.RIGHT;
                    default -> SwingConstants.LEFT;
                });
        JScrollPane scroll = new JScrollPane(tabla);
        JPanel cuadro = PanelInventario.tablaAjustable(tabla, scroll);
        EstiloGestionEmpleado.aplicarTemaTabla(tabla, scroll, cuadro, oscuro);
        JPanel pago = new JPanel(new BorderLayout(0, 5));
        pago.setOpaque(false);
        JLabel metodo = new JLabel("Método de pago");
        metodo.setFont(Tema.FUENTE_SUBTITULO);
        tarjetasPago.getAccessibleContext().setAccessibleName("Métodos de pago");
        tarjetasPago.setOpaque(false);
        JScrollPane scrollPago = new JScrollPane(tarjetasPago, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPago.setBorder(BorderFactory.createEmptyBorder());
        scrollPago.setOpaque(false);
        scrollPago.getViewport().setOpaque(false);
        scrollPago.getHorizontalScrollBar().setUnitIncrement(24);
        scrollPago.setPreferredSize(new Dimension(0, 99));
        pago.add(metodo, BorderLayout.NORTH);
        pago.add(scrollPago, BorderLayout.CENTER);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 12));
        cuerpo.setOpaque(false);
        cuerpo.add(cuadro, BorderLayout.CENTER);
        cuerpo.add(pago, BorderLayout.SOUTH);
        fondo.add(cuerpo, BorderLayout.CENTER);

        JPanel totales = new JPanel(new MigLayout("insets 0, wrap 2, gap 10 3", "[][right]"));
        totales.setOpaque(false);
        totales.add(new JLabel("Subtotal"));
        totales.add(subtotal);
        totales.add(etiquetaIva);
        totales.add(impuesto);
        JLabel etiquetaTotal = new JLabel("Total");
        etiquetaTotal.setFont(Tema.FUENTE_NEGRITA);
        total.setFont(Tema.FUENTE_NEGRITA);
        totales.add(etiquetaTotal);
        totales.add(total);
        JPanel acciones = new JPanel(new MigLayout("insets 0, fillx, gapx 8",
                "[grow][116:150,fill][112:133,fill][164:200,fill]", "[center]"));
        acciones.setOpaque(false);
        acciones.add(totales, "alignx left");
        String altoBoton = "wmin 0, h " + EstiloGestionEmpleado.ALTO_ACCION_TABLA + "!";
        acciones.add(btnRetirar, altoBoton);
        acciones.add(btnCancelar, altoBoton);
        acciones.add(btnConfirmar, altoBoton);

        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, BorderLayout.NORTH);
        pie.add(acciones, BorderLayout.CENTER);
        fondo.add(pie, BorderLayout.SOUTH);
        EstiloGestionEmpleado.aplicarTema(fondo, oscuro);
        setContentPane(fondo);
        getRootPane().registerKeyboardAction(e -> {
            if (btnCancelar.isEnabled()) {
                dispose();
            }
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        cmbProductos.addActionListener(e -> seleccionarProducto());
        tabla.getSelectionModel().addListSelectionListener(e -> seleccionarLinea());
        btnAgregar.addActionListener(e -> agregar());
        btnRetirar.addActionListener(e -> retirar());
        btnActualizar.addActionListener(e -> cargar());
        btnCancelar.addActionListener(e -> dispose());
        btnConfirmar.addActionListener(e -> confirmar());
        actualizarControles();
    }

    private void cargar() {
        ejecutar(() -> ventaDAO.preparar(cliente.getIdPersona(), sesion.getIdPersona()), this::mostrarDatos,
                "Cargando productos, métodos de pago e IVA...", "No fue posible cargar los datos de la venta.", false);
    }

    private void mostrarDatos(DatosVenta datos) {
        iva = datos.iva();
        mostrarMetodos(datos.metodos());

        Map<Integer, Linea> actualizadas = new LinkedHashMap<>();
        for (Articulo articulo : datos.articulos()) {
            Linea linea = lineas.get(articulo.id());
            if (linea != null && linea.cantidad() <= articulo.stock()) {
                actualizadas.put(articulo.id(), new Linea(articulo.id(), articulo.nombre(),
                        linea.cantidad(), articulo.precio()));
            }
        }
        boolean retiro = actualizadas.size() < lineas.size();
        lineas.clear();
        lineas.putAll(actualizadas);
        cmbProductos.setModel(new DefaultComboBoxModel<>(datos.articulos().toArray(Articulo[]::new)));
        seleccionarProducto();
        requiereActualizar = false;
        mostrarLineas();
        if (retiro) {
            mensaje("Se retiraron las líneas sin stock suficiente. Revisa las cantidades.", Tema.ADVERTENCIA);
        } else if (datos.articulos().isEmpty() || datos.metodos().isEmpty()) {
            mensaje("Para vender se requieren productos con stock y un método de pago.", Tema.ADVERTENCIA);
        } else {
            mensaje(" ", Tema.TEXTO_SECUNDARIO);
        }
    }

    private void mostrarMetodos(List<Metodo> metodos) {
        Metodo anterior = metodoSeleccionado;
        metodoSeleccionado = null;
        tarjetasPago.removeAll();
        ButtonGroup grupo = new ButtonGroup();
        List<Metodo> ordenados = metodos.stream().sorted(Comparator.comparing(OpcionPago.Imagen::de)).toList();
        for (Metodo metodo : ordenados) {
            OpcionPago opcion = new OpcionPago(metodo, Tema.paletaAcceso(oscuro), true);
            grupo.add(opcion);
            if (anterior != null && anterior.id() == metodo.id()) {
                opcion.setSelected(true);
                metodoSeleccionado = metodo;
            }
            opcion.addActionListener(e -> {
                metodoSeleccionado = metodo;
                actualizarControles();
            });
            tarjetasPago.add(opcion);
        }
        tarjetasPago.revalidate();
        tarjetasPago.repaint();
    }

    private void seleccionarProducto() {
        Articulo articulo = (Articulo) cmbProductos.getSelectedItem();
        Linea anterior = articulo == null ? null : lineas.get(articulo.id());
        cantidad.setValue(anterior == null ? 1 : anterior.cantidad());
        actualizarControles();
    }

    private void seleccionarLinea() {
        int indice = tabla.getSelectedRow();
        if (indice >= 0 && indice < filas.size()) {
            Linea linea = filas.get(indice);
            for (int i = 0; i < cmbProductos.getItemCount(); i++) {
                if (cmbProductos.getItemAt(i).id() == linea.idProducto()) {
                    cmbProductos.setSelectedIndex(i);
                    cantidad.setValue(linea.cantidad());
                    break;
                }
            }
        }
        actualizarControles();
    }

    private void agregar() {
        Articulo articulo = (Articulo) cmbProductos.getSelectedItem();
        if (articulo == null) {
            return;
        }
        try {
            cantidad.commitEdit();
            int unidades = (Integer) cantidad.getValue();
            if (unidades > articulo.stock()) {
                mensaje("La cantidad supera el stock disponible del producto.", Tema.ERROR);
                return;
            }
            lineas.put(articulo.id(), new Linea(articulo.id(), articulo.nombre(), unidades, articulo.precio()));
            mostrarLineas();
            mensaje(" ", Tema.TEXTO_SECUNDARIO);
        } catch (ParseException e) {
            mensaje("Ingresa una cantidad entera mayor que cero.", Tema.ERROR);
        }
    }

    private void retirar() {
        int indice = tabla.getSelectedRow();
        if (indice >= 0 && indice < filas.size()) {
            lineas.remove(filas.get(indice).idProducto());
            mostrarLineas();
        }
    }

    private void mostrarLineas() {
        tabla.clearSelection();
        filas = List.copyOf(lineas.values());
        modelo.mostrar(filas.stream().map(linea -> new Object[]{linea.idProducto(), linea.producto(), linea.cantidad(),
                PanelCompras.moneda(linea.precio()), PanelCompras.moneda(linea.subtotal())}).toList());
        if (iva != null) {
            Importes importes = VentaDAO.calcularImportes(filas, iva.porcentaje());
            subtotal.setText(PanelCompras.moneda(importes.subtotal()));
            etiquetaIva.setText("IVA (" + iva.porcentaje().toPlainString() + " %)");
            impuesto.setText(PanelCompras.moneda(importes.iva()));
            total.setText(PanelCompras.moneda(importes.total()));
        }
        actualizarControles();
    }

    private void confirmar() {
        Metodo metodo = metodoSeleccionado;
        if (metodo == null || filas.isEmpty()) {
            return;
        }
        JTextArea resumen = EstiloGestionEmpleado.texto("¿Confirmar el pago mediante " + metodo.nombre()
                + "?\n\nSubtotal: " + subtotal.getText() + "\n" + etiquetaIva.getText() + ": " + impuesto.getText()
                + "\nTotal: " + total.getText(), 40);
        if (!EstiloGestionEmpleado.confirmar(this, "Confirmar Venta", resumen, "Confirmar", oscuro)) {
            return;
        }

        List<Linea> detalle = filas;
        IVA tasa = iva;
        ejecutar(() -> ventaDAO.confirmar(cliente.getIdPersona(), sesion.getIdPersona(), detalle, metodo.id(), tasa),
                comprobante -> {
                    venta = comprobante;
                    dispose();
                }, "Registrando venta, pago y factura...",
                "No se pudo confirmar el resultado. Revisa el historial antes de repetir la venta.", true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar, String texto,
                              String fallo, boolean guardando) {
        ocupado = true;
        setDefaultCloseOperation(guardando ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        actualizarControles();
        mensaje(texto, Tema.TEXTO_SECUNDARIO);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }

                ocupado = false;
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    requiereActualizar = true;
                    mensaje(fallo, Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    requiereActualizar = !guardando || !(causa instanceof IllegalArgumentException);
                    mensaje(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : fallo, Tema.ERROR);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setText(texto);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(color, oscuro));
    }

    private void actualizarControles() {
        boolean disponible = !ocupado && iva != null && !requiereActualizar;
        boolean hayProducto = cmbProductos.getSelectedItem() != null;
        cmbProductos.setEnabled(disponible && hayProducto);
        cantidad.setEnabled(disponible && hayProducto);
        btnAgregar.setEnabled(disponible && hayProducto);
        for (Component tarjeta : tarjetasPago.getComponents()) {
            tarjeta.setEnabled(disponible);
        }
        btnRetirar.setEnabled(!ocupado && tabla.getSelectedRow() >= 0);
        btnActualizar.setEnabled(!ocupado);
        btnCancelar.setEnabled(!ocupado || getDefaultCloseOperation() == DISPOSE_ON_CLOSE);
        btnConfirmar.setEnabled(disponible && !filas.isEmpty() && metodoSeleccionado != null);
    }
}
