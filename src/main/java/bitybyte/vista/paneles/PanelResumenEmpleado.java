package bitybyte.vista.paneles;

import bitybyte.DAO.ClienteDAO;
import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.DAO.CompraDAO;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.DAO.EstadisticasDAO;
import bitybyte.DAO.FinanzasDAO;
import bitybyte.DAO.PedidoDAO;
import bitybyte.DAO.ProductoDAO;
import bitybyte.enums.EstadoPedido;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonVisual;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PanelResumenEmpleado extends JPanel {
    private static final int SEPARACION = 16;
    private static final String SIN_DATOS = "No se pudo consultar.";
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    private static final Color[] STOCK = {
            Color.decode("#129D80"), Color.decode("#E7A336"), Color.decode("#D74A72")
    };

    public record Periodo(LocalDate desde, LocalDate hasta) {}
    private record Ventas(long cantidad, Long unidades, BigDecimal ingresos, Map<LocalDate, BigDecimal> porDia) {}
    private record Inventario(int suficiente, int bajo, int agotado) {}
    private record Pedidos(long noEntregados, long empaquetandose) {}
    private record Compras(long cantidad, BigDecimal inversion) {}
    private record Clientes(long sinCuenta, long conCuenta) {}

    private final Sesion sesion;
    private boolean oscuro;
    private Tema.PaletaAcceso paleta;
    private Color superficie;
    private Color acentoDatos;
    private Color acentoGrafico;
    private final Rejilla informacion;
    private final Rejilla graficos = new Rejilla(2, 410, 307);
    private Tarjeta ventasDia;
    private Tarjeta pedidos;
    private Tarjeta reposicion;
    private Tarjeta compras;
    private Tarjeta clientes;
    private Tarjeta empleadosRegistrados;
    private Tarjeta ventasPeriodo;
    private Tarjeta inventario;
    private GraficoVentas barras;
    private GraficoStock pastel;
    private final JLabel[] leyenda = new JLabel[3];
    private LocalDate dia = LocalDate.now(ZONA);
    private boolean mensual;
    private Map<LocalDate, BigDecimal> ingresos;
    private int revision;

    public PanelResumenEmpleado(Sesion sesion, boolean oscuro, Consumer<Periodo> abrirVentas,
            Runnable abrirPedidos, Consumer<Boolean> abrirInventario, Consumer<Periodo> abrirCompras,
            Runnable abrirClientes, Runnable abrirEmpleados) {
        super(new BorderLayout());
        this.sesion = sesion;
        this.oscuro = oscuro;
        boolean esPersonal = "Personal".equals(sesion.getRol().getNombre())
                && sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_EMPLEADOS);
        informacion = new Rejilla(3, 285, esPersonal ? 200 : 155);
        paleta = Tema.paletaAcceso(oscuro);
        superficie = Color.decode(oscuro ? "#172238" : "#FDFDFD");
        acentoDatos = Color.decode(oscuro ? "#64DBEC" : "#0385A2");
        acentoGrafico = Color.decode(oscuro ? "#F36AA8" : "#B82B68");
        setBackground(paleta.fondo());

        Pagina pagina = new Pagina();
        pagina.setLayout(new BoxLayout(pagina, BoxLayout.Y_AXIS));
        pagina.setBackground(paleta.fondo());
        pagina.setBorder(BorderFactory.createEmptyBorder(21, 34, 26, 34));
        JPanel cabecera = new JPanel(new BorderLayout(15, 0));
        cabecera.setOpaque(false);
        JPanel acento = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setPaint(new GradientPaint(0, 0, Color.decode("#101A39"), 0, getHeight(), Color.decode("#EE3B8C")));
                dibujo.fillRect(0, 0, getWidth(), getHeight());
                dibujo.dispose();
            }
        };
        acento.setOpaque(false);
        acento.setPreferredSize(new Dimension(5, 1));
        cabecera.add(acento, BorderLayout.WEST);
        cabecera.add(etiqueta("Resumen", Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA), paleta.texto()),
                BorderLayout.CENTER);
        agregar(pagina, cabecera);

        if (sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_FINANZAS)) {
            ventasDia = tarjeta(informacion, "Ventas del Dia", acentoDatos,
                    () -> abrirVentas.accept(new Periodo(dia, dia)),
                    "Ventas totales", "Productos vendidos", "Total ingresado");
        }
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PEDIDOS)) {
            pedidos = tarjeta(informacion, "Pedidos Pendientes", acentoDatos, abrirPedidos,
                    "No entregados", "No empaquetados");
        }
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)) {
            reposicion = tarjeta(informacion, "Reabastecimiento", acentoDatos,
                    () -> abrirInventario.accept(true), "Productos agotados", "Stock bajo");
        }
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS)) {
            compras = tarjeta(informacion, "Compras Recientes", acentoDatos,
                    () -> abrirCompras.accept(semana(dia)), "Total compras", "Total inversión");
            compras.setToolTipText("Compras de los últimos siete días");
        }
        if (sesion.puedeRealizar(OperacionEmpleado.REGISTRAR_VENTA_LOCAL)) {
            clientes = tarjeta(informacion, "Clientes Registrados", acentoDatos, abrirClientes,
                    "Sin cuenta", "Con cuenta");
        }
        if (esPersonal) {
            empleadosRegistrados = tarjeta(informacion, "Empleados registrados", acentoDatos, abrirEmpleados,
                    "Admin", "Ventas y Pedidos", "Inventario y Compras", "Personal", "Finanzas");
        }
        if (ventasDia != null) {
            ventasPeriodo = tarjeta(graficos, "Ventas por Periodo", acentoGrafico,
                    () -> abrirVentas.accept(periodoGrafico()));
            prepararVentas();
        }
        if (reposicion != null) {
            inventario = tarjeta(graficos, "Estado de Inventario", acentoGrafico,
                    () -> abrirInventario.accept(false));
            prepararInventario();
        }

        if (informacion.getComponentCount() > 0) {
            agregarSeccion(pagina, "Información Relevante", informacion);
        }
        if (graficos.getComponentCount() > 0) {
            agregarSeccion(pagina, "Gráficos de Análisis", graficos);
        }
        if (informacion.getComponentCount() == 0) {
            pagina.add(Box.createVerticalStrut(22));
            agregar(pagina, etiqueta("Bienvenido a Bit&Byte, " + sesion.getNombreCompleto(),
                    Tema.FUENTE_SUBTITULO, paleta.texto()));
        }
        pagina.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(pagina, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(paleta.fondo());
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int espacio = scroll.getViewport().getExtentSize().width - pagina.getInsets().left - pagina.getInsets().right;
                informacion.ajustar(espacio);
                graficos.ajustar(espacio);
            }
        });
        add(scroll, BorderLayout.CENTER);
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Tema.PaletaAcceso anterior = paleta;
        Color datosAnterior = acentoDatos;
        Color graficoAnterior = acentoGrafico;
        paleta = Tema.paletaAcceso(oscuro);
        superficie = Color.decode(oscuro ? "#172238" : "#FDFDFD");
        acentoDatos = Color.decode(oscuro ? "#64DBEC" : "#0385A2");
        acentoGrafico = Color.decode(oscuro ? "#F36AA8" : "#B82B68");
        recolorear(this, Map.of(anterior.fondo(), paleta.fondo(), anterior.texto(), paleta.texto(),
                anterior.textoSecundario(), paleta.textoSecundario(),
                datosAnterior, acentoDatos, graficoAnterior, acentoGrafico,
                oscuro ? Color.BLACK : Color.WHITE, oscuro ? Color.WHITE : Color.BLACK,
                anterior.textoHover(), paleta.textoHover()));
        repaint();
    }

    static void recolorear(Component componente, Map<Color, Color> colores) {
        if (componente.getBackground() != null && colores.containsKey(componente.getBackground())) {
            componente.setBackground(colores.get(componente.getBackground()));
        }
        if (componente.getForeground() != null && colores.containsKey(componente.getForeground())) {
            componente.setForeground(colores.get(componente.getForeground()));
        }
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                recolorear(hijo, colores);
            }
        }
    }

    public void cargar() {
        int actual = ++revision;
        dia = LocalDate.now(ZONA);
        LocalDate fecha = dia;
        int empleado = sesion.getIdPersona();
        if (ventasDia != null) {
            ventasDia.valores("—", "—", "—");
            ingresos = null;
            barras.estado("Cargando ventas…");
            cargar(actual, () -> consultarVentas(empleado, fecha), datos -> {
                ventasDia.valores(datos.cantidad(), datos.unidades() == null ? "No disponible" : datos.unidades(),
                        PanelCompras.moneda(datos.ingresos()));
                ingresos = datos.porDia();
                actualizarGrafico();
            }, () -> {
                ventasDia.valores(SIN_DATOS, "—", "—");
                barras.estado(SIN_DATOS);
            });
        }
        if (pedidos != null) {
            pedidos.valores("—", "—");
            cargar(actual, () -> {
                var lista = new PedidoDAO().listarParaGestion(empleado);
                long sinEmpaquetar = lista.stream().filter(pedido -> pedido.estado() == EstadoPedido.EMPAQUETANDOSE).count();
                long enCamino = lista.stream().filter(pedido -> pedido.estado() == EstadoPedido.EN_CAMINO).count();
                return new Pedidos(sinEmpaquetar + enCamino, sinEmpaquetar);
            }, datos -> pedidos.valores(datos.noEntregados(), datos.empaquetandose()),
                    () -> pedidos.valores(SIN_DATOS, "—"));
        }
        if (reposicion != null) {
            reposicion.valores("—", "—");
            pastel.estado("Cargando inventario…");
            actualizarLeyenda(null);
            cargar(actual, () -> consultarInventario(empleado), datos -> {
                reposicion.valores(datos.agotado(), datos.bajo());
                int[] cantidades = {datos.suficiente(), datos.bajo(), datos.agotado()};
                actualizarLeyenda(cantidades);
                pastel.mostrar(cantidades);
            }, () -> {
                reposicion.valores(SIN_DATOS, "—");
                pastel.estado(SIN_DATOS);
            });
        }
        if (compras != null) {
            compras.valores("—", "—");
            cargar(actual, () -> {
                LocalDate inicio = semana(fecha).desde();
                var recientes = new CompraDAO().listarHistorial(empleado, inicio, fecha);
                BigDecimal total = recientes.stream().map(entrada -> entrada.compra().totales().total())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                return new Compras(recientes.size(), total);
            }, datos -> compras.valores(datos.cantidad(), PanelCompras.moneda(datos.inversion())),
                    () -> compras.valores(SIN_DATOS, "—"));
        }
        if (clientes != null) {
            clientes.valores("—", "—");
            cargar(actual, () -> {
                new EmpleadoDAO().verificarPermiso(empleado, OperacionEmpleado.REGISTRAR_VENTA_LOCAL);
                int conCuenta = new ClienteOnlineDAO().listar().size();
                int totalClientes = new ClienteDAO().listar().size();
                if (conCuenta > totalClientes) {
                    throw new IllegalStateException("Conteo de clientes inconsistente.");
                }
                return new Clientes(totalClientes - conCuenta, conCuenta);
            }, datos -> clientes.valores(datos.sinCuenta(), datos.conCuenta()),
                    () -> clientes.valores(SIN_DATOS, "—"));
        }
        if (empleadosRegistrados != null) {
            empleadosRegistrados.valores("—", "—", "—", "—", "—");
            cargar(actual, () -> {
                Map<String, Integer> porRol = new HashMap<>();
                for (var registrado : new EmpleadoDAO().listarParaGestion(empleado)) {
                    porRol.merge(registrado.getRol().getNombre(), 1, Integer::sum);
                }
                return porRol;
            }, porRol -> empleadosRegistrados.valores(
                    porRol.getOrDefault("Empleado Admin", 0),
                    porRol.getOrDefault("Ventas y Pedidos", 0),
                    porRol.getOrDefault("Inventario y Compras", 0),
                    porRol.getOrDefault("Personal", 0),
                    porRol.getOrDefault("Finanzas", 0)),
                    () -> empleadosRegistrados.valores(SIN_DATOS, "—", "—", "—", "—"));
        }
    }

    private Ventas consultarVentas(int empleado, LocalDate fecha) throws java.sql.SQLException {
        LocalDate semana = semana(fecha).desde();
        LocalDate mes = fecha.withDayOfMonth(1);
        var movimientos = new FinanzasDAO().consultar(empleado, semana.isBefore(mes) ? semana : mes, fecha).movimientos();
        Map<LocalDate, BigDecimal> porDia = new HashMap<>();
        long cantidad = 0;
        for (var movimiento : movimientos) {
            if (movimiento.tipo() == FinanzasDAO.Tipo.VENTA_PRESENCIAL || movimiento.tipo() == FinanzasDAO.Tipo.PEDIDO) {
                LocalDate diaMovimiento = movimiento.fecha().toLocalDate();
                porDia.merge(diaMovimiento, movimiento.monto(), BigDecimal::add);
                if (fecha.equals(diaMovimiento)) {
                    cantidad++;
                }
            }
        }
        Long unidades = null;
        if (sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_ESTADISTICAS_FINANCIERAS)) {
            try {
                unidades = new EstadisticasDAO().contarUnidadesVendidas(empleado, fecha);
            } catch (java.sql.SQLException | SecurityException e) {
                // Los importes y el gráfico provienen de una consulta independiente.
            }
        }
        return new Ventas(cantidad, unidades, porDia.getOrDefault(fecha, BigDecimal.ZERO), porDia);
    }

    private Inventario consultarInventario(int empleado) throws java.sql.SQLException {
        int suficiente = 0;
        int bajo = 0;
        int agotado = 0;
        for (Producto producto : new ProductoDAO().listar(empleado)) {
            if (!producto.estaActivo()) {
                continue;
            }
            if (producto.getStock() == 0) {
                agotado++;
            } else if (PanelInventario.requiereReabastecimiento(producto)) {
                bajo++;
            } else {
                suficiente++;
            }
        }
        return new Inventario(suficiente, bajo, agotado);
    }

    private <T> void cargar(int actual, Callable<T> consulta, Consumer<T> mostrar, Runnable fallo) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return consulta.call(); }
            @Override protected void done() {
                if (revision != actual) {
                    return;
                }
                try {
                    mostrar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    fallo.run();
                } catch (ExecutionException e) {
                    fallo.run();
                }
            }
        }.execute();
    }

    private void prepararVentas() {
        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        selector.setOpaque(false);
        JToggleButton semanal = opcion("Última Semana");
        JToggleButton mes = opcion("Mensual");
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(semanal);
        grupo.add(mes);
        semanal.setSelected(true);
        selector.add(semanal);
        selector.add(etiqueta("|", Tema.FUENTE_NORMAL, paleta.textoSecundario()));
        selector.add(mes);
        ventasPeriodo.cuerpo.add(selector, BorderLayout.NORTH);
        barras = new GraficoVentas();
        ventasPeriodo.cuerpo.add(barras, BorderLayout.CENTER);
        semanal.addActionListener(e -> {
            mensual = false;
            actualizarGrafico();
        });
        mes.addActionListener(e -> {
            mensual = true;
            actualizarGrafico();
        });
    }

    private JToggleButton opcion(String texto) {
        JToggleButton boton = new JToggleButton(texto) {
            @Override public void paint(Graphics g) {
                BotonVisual.pintarConEscala(this, g, super::paint);
                if (isSelected()) {
                    g.setColor(getForeground());
                    g.fillRect(5, getHeight() - 2, getWidth() - 10, 2);
                }
            }
        };
        boton.setFont(Tema.FUENTE_NORMAL);
        boton.setMargin(new Insets(3, 5, 4, 5));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setContentAreaFilled(false);
        boton.setRolloverEnabled(true);
        boton.setBorder(BorderFactory.createEmptyBorder(4, 5, 4, 5));
        boton.setForeground(paleta.textoSecundario());
        boton.getModel().addChangeListener(e -> {
            boton.setFont(boton.isSelected() ? Tema.FUENTE_NEGRITA : Tema.FUENTE_NORMAL);
            boton.setForeground(boton.isSelected() ? (oscuro ? Color.WHITE : Color.BLACK)
                    : boton.getModel().isRollover() ? paleta.textoHover() : paleta.textoSecundario());
        });
        return boton;
    }

    private void prepararInventario() {
        JPanel claves = new JPanel(new GridLayout(0, 1, 0, 5));
        claves.setOpaque(false);
        for (int i = 0; i < leyenda.length; i++) {
            JLabel linea = etiqueta("", Tema.FUENTE_NORMAL, paleta.texto());
            Color color = STOCK[i];
            linea.setIcon(new Icon() {
                @Override public int getIconWidth() { return 11; }
                @Override public int getIconHeight() { return 11; }
                @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                    g.setColor(color);
                    g.fillOval(x, y, 11, 11);
                }
            });
            linea.setIconTextGap(7);
            leyenda[i] = linea;
            claves.add(linea);
        }
        actualizarLeyenda(null);
        inventario.cuerpo.add(claves, BorderLayout.NORTH);
        pastel = new GraficoStock();
        inventario.cuerpo.add(pastel, BorderLayout.CENTER);
    }

    private void actualizarLeyenda(int[] cantidades) {
        String[] categorias = {"Stock suficiente", "Stock bajo", "Agotados"};
        int[] porcentajes = cantidades == null ? null : porcentajes(cantidades);
        for (int i = 0; i < leyenda.length; i++) {
            leyenda[i].setText(categorias[i] + (cantidades == null ? "" :
                    "  " + cantidades[i] + " (" + porcentajes[i] + " %)"));
        }
    }

    private static int[] porcentajes(int[] cantidades) {
        int total = java.util.Arrays.stream(cantidades).sum();
        int[] porcentajes = new int[cantidades.length];
        if (total == 0) {
            return porcentajes;
        }
        long[] restos = new long[cantidades.length];
        int faltan = 100;
        for (int i = 0; i < cantidades.length; i++) {
            long valor = cantidades[i] * 100L;
            porcentajes[i] = (int) (valor / total);
            restos[i] = valor % total;
            faltan -= porcentajes[i];
        }
        while (faltan-- > 0) {
            int mayor = 0;
            for (int i = 1; i < restos.length; i++) {
                if (restos[i] > restos[mayor]) {
                    mayor = i;
                }
            }
            porcentajes[mayor]++;
            restos[mayor] = -1;
        }
        return porcentajes;
    }

    private static Periodo semana(LocalDate dia) {
        return new Periodo(dia.minusDays(6), dia);
    }

    private Periodo periodoGrafico() {
        return mensual ? new Periodo(dia.withDayOfMonth(1), dia) : semana(dia);
    }

    private void actualizarGrafico() {
        if (ingresos != null) {
            Periodo periodo = periodoGrafico();
            barras.mostrar(periodo.desde().datesUntil(periodo.hasta().plusDays(1)).toList(), ingresos);
        }
    }

    private Tarjeta tarjeta(Rejilla rejilla, String titulo, Color color, Runnable accion, String... nombres) {
        Tarjeta tarjeta = new Tarjeta(titulo, color, accion, nombres);
        rejilla.add(tarjeta);
        return tarjeta;
    }

    private void agregarSeccion(JPanel pagina, String titulo, Rejilla rejilla) {
        pagina.add(Box.createVerticalStrut(23));
        agregar(pagina, etiqueta(titulo, Tema.fuenteInter(22), paleta.texto()));
        pagina.add(Box.createVerticalStrut(10));
        agregar(pagina, rejilla);
    }

    private static void agregar(JPanel panel, JComponent componente) {
        componente.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (!(componente instanceof Rejilla)) {
            componente.setMaximumSize(new Dimension(Integer.MAX_VALUE, componente.getPreferredSize().height));
        }
        panel.add(componente);
    }

    private static JLabel etiqueta(String texto, Font fuente, Color color) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(fuente);
        etiqueta.setForeground(color);
        return etiqueta;
    }

    private final class Tarjeta extends JPanel {
        private final JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        private final JLabel[] valores;
        private boolean hover;

        Tarjeta(String titulo, Color color, Runnable accion, String[] nombres) {
            super(new BorderLayout(0, 9));
            setOpaque(false);
            setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(15, 17, 15, 17));
            getAccessibleContext().setAccessibleName(titulo);
            cuerpo.setOpaque(false);
            JLabel encabezado = etiqueta(titulo, Tema.fuenteTechnoma(29), color);
            add(encabezado, BorderLayout.NORTH);
            add(cuerpo, BorderLayout.CENTER);
            addComponentListener(new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) {
                    int ancho = getWidth() - getInsets().left - getInsets().right;
                    Font fuente = Tema.fuenteTechnoma(29);
                    while (fuente.getSize() > 21 && getFontMetrics(fuente).stringWidth(titulo) > ancho) {
                        fuente = fuente.deriveFont(fuente.getSize2D() - 1);
                    }
                    encabezado.setFont(fuente);
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
            valores = new JLabel[nombres.length];
            if (nombres.length > 0) {
                JPanel filas = new JPanel(new GridLayout(0, 1, 0, 3));
                filas.setOpaque(false);
                for (int i = 0; i < nombres.length; i++) {
                    JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
                    fila.setOpaque(false);
                    fila.add(etiqueta(nombres[i] + ":", Tema.fuenteInter(15).deriveFont(Font.BOLD), paleta.texto()));
                    valores[i] = etiqueta("—", Tema.fuenteInter(15), paleta.texto());
                    fila.add(valores[i]);
                    filas.add(fila);
                }
                cuerpo.add(filas, BorderLayout.NORTH);
            }
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 1) {
                        accion.run();
                    }
                }
            });
            getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "abrir");
            getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "abrir");
            getActionMap().put("abrir", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { accion.run(); }
            });
        }

        void valores(Object... datos) {
            for (int i = 0; i < valores.length; i++) {
                valores[i].setText(datos[i].toString());
            }
        }

        @Override public void paint(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int margen = hover ? 1 : 4;
            int ancho = getWidth() - 2 * margen - 5;
            int alto = getHeight() - 2 * margen - 5;
            dibujo.setColor(new Color(0, 0, 0, hover ? 42 : 20));
            dibujo.fillRoundRect(margen + 4, margen + 4, ancho, alto, 13, 13);
            dibujo.setColor(superficie);
            dibujo.fillRoundRect(margen, margen, ancho, alto, 13, 13);
            dibujo.setColor(isFocusOwner() ? acentoDatos : Color.decode(oscuro ? "#273954" : "#E3E8F0"));
            dibujo.drawRoundRect(margen, margen, ancho, alto, 13, 13);
            super.paint(dibujo);
            dibujo.dispose();
        }
    }

    private static final class Rejilla extends JPanel {
        private final int maxColumnas;
        private final int anchoTarjeta;
        private final int altoTarjeta;

        Rejilla(int maxColumnas, int anchoTarjeta, int altoTarjeta) {
            super(new GridLayout(0, maxColumnas, SEPARACION, SEPARACION));
            this.maxColumnas = maxColumnas;
            this.anchoTarjeta = anchoTarjeta;
            this.altoTarjeta = altoTarjeta;
            setOpaque(false);
        }

        void ajustar(int ancho) {
            int columnas = Math.max(1, Math.min(maxColumnas, (ancho + SEPARACION) / (anchoTarjeta + SEPARACION)));
            GridLayout cuadricula = (GridLayout) getLayout();
            if (cuadricula.getColumns() != columnas) {
                cuadricula.setColumns(columnas);
                revalidate();
            }
        }

        @Override public Dimension getPreferredSize() {
            int columnas = ((GridLayout) getLayout()).getColumns();
            int filas = Math.max(1, (getComponentCount() + columnas - 1) / columnas);
            return new Dimension(0, filas * altoTarjeta + (filas - 1) * SEPARACION);
        }

        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    private static final class Pagina extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int eje, int direccion) { return 22; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int eje, int direccion) {
            return Math.max(22, visible.height - 22);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private abstract class Grafico extends JPanel {
        private String mensaje = "Cargando…";

        Grafico(String nombre) {
            setOpaque(false);
            getAccessibleContext().setAccessibleName(nombre);
        }

        void estado(String texto) {
            mensaje = texto;
            getAccessibleContext().setAccessibleDescription(texto);
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            dibujo.setFont(Tema.FUENTE_PEQUENA);
            dibujo.setColor(paleta.textoSecundario());
            if (mensaje != null) {
                textoCentrado(dibujo, mensaje, getWidth() / 2, getHeight() / 2);
            } else {
                dibujar(dibujo);
            }
            dibujo.dispose();
        }

        abstract void dibujar(Graphics2D dibujo);
    }

    private final class GraficoVentas extends Grafico {
        private List<LocalDate> fechas = List.of();
        private Map<LocalDate, BigDecimal> montos = Map.of();
        private BigDecimal maximo;

        GraficoVentas() { super("Gráfico de ventas por día"); }

        void mostrar(List<LocalDate> fechas, Map<LocalDate, BigDecimal> montos) {
            this.fechas = fechas;
            this.montos = montos;
            maximo = fechas.stream().map(fecha -> montos.getOrDefault(fecha, BigDecimal.ZERO))
                    .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            estado(maximo.signum() == 0 ? "Sin ventas en el período." : null);
            if (maximo.signum() > 0) {
                String descripcion = fechas.stream().map(fecha -> fecha + " " + PanelCompras.moneda(
                        montos.getOrDefault(fecha, BigDecimal.ZERO))).collect(java.util.stream.Collectors.joining(", "));
                getAccessibleContext().setAccessibleDescription(descripcion);
            }
        }

        @Override void dibujar(Graphics2D dibujo) {
            double max = maximo.doubleValue();
            String techo = PanelCompras.moneda(maximo);
            int izquierda = dibujo.getFontMetrics().stringWidth(techo) + 9;
            int arriba = 12;
            int base = getHeight() - 24;
            int ancho = getWidth() - izquierda - 6;
            if (ancho <= 0 || base <= arriba) {
                return;
            }
            for (int paso = 0; paso <= 2; paso++) {
                int y = base - (base - arriba) * paso / 2;
                dibujo.setColor(Color.decode(oscuro ? "#30425D" : "#DFE5EE"));
                dibujo.drawLine(izquierda, y, izquierda + ancho, y);
                dibujo.setColor(paleta.textoSecundario());
                String escala = PanelCompras.moneda(maximo.multiply(BigDecimal.valueOf(paso * .5)));
                dibujo.drawString(escala, izquierda - 7 - dibujo.getFontMetrics().stringWidth(escala), y + 4);
            }
            double espacio = (double) ancho / fechas.size();
            int anchoBarra = Math.max(2, (int) Math.min(31, espacio * .65));
            int salto = fechas.size() <= 7 ? 1 : Math.max(2, (int) Math.ceil(30 / espacio));
            for (int i = 0; i < fechas.size(); i++) {
                LocalDate fecha = fechas.get(i);
                double valor = montos.getOrDefault(fecha, BigDecimal.ZERO).doubleValue();
                int altura = (int) Math.round(valor / max * (base - arriba));
                int x = (int) (izquierda + (i + .5) * espacio);
                dibujo.setColor(acentoDatos);
                dibujo.fillRoundRect(x - anchoBarra / 2, base - altura, anchoBarra, altura, 5, 5);
                if (i % salto == 0) {
                    dibujo.setColor(paleta.textoSecundario());
                    textoCentrado(dibujo, fecha.getDayOfMonth() + "/" + fecha.getMonthValue(), x, base + 16);
                }
            }
        }
    }

    private final class GraficoStock extends Grafico {
        private record Guia(int indice, int x, int y) {}
        private int[] cantidades;
        private int[] porcentajes;
        private int total;

        GraficoStock() { super("Gráfico de estado del inventario"); }

        void mostrar(int[] cantidades) {
            this.cantidades = cantidades;
            porcentajes = porcentajes(cantidades);
            total = cantidades[0] + cantidades[1] + cantidades[2];
            estado(total == 0 ? "Sin productos activos." : null);
            if (total > 0) {
                getAccessibleContext().setAccessibleDescription(leyenda[0].getText() + ", "
                        + leyenda[1].getText() + ", " + leyenda[2].getText());
            }
        }

        @Override void dibujar(Graphics2D dibujo) {
            int diametro = Math.min(getWidth() - 128, getHeight() - 20);
            if (diametro <= 0) {
                return;
            }
            int acumulado = 0;
            double angulo = 90;
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            var izquierda = new java.util.ArrayList<Guia>();
            var derecha = new java.util.ArrayList<Guia>();
            for (int i = 0; i < cantidades.length; i++) {
                acumulado += cantidades[i];
                double fin = 90 + 360.0 * acumulado / total;
                dibujo.setColor(STOCK[i]);
                dibujo.fill(new java.awt.geom.Arc2D.Double((getWidth() - diametro) / 2.0,
                        (getHeight() - diametro) / 2.0, diametro, diametro,
                        angulo, fin - angulo, java.awt.geom.Arc2D.PIE));
                if (cantidades[i] > 0) {
                    double medio = Math.toRadians((angulo + fin) / 2.0);
                    double horizontal = Math.cos(medio);
                    int x = cx + (int) Math.round(horizontal * diametro / 2.0);
                    int y = cy - (int) Math.round(Math.sin(medio) * diametro / 2.0);
                    (horizontal < 0 ? izquierda : derecha).add(new Guia(i, x, y));
                }
                angulo = fin;
            }
            rotular(dibujo, izquierda, cx - diametro / 2 - 13, -1);
            rotular(dibujo, derecha, cx + diametro / 2 + 13, 1);
        }

        private void rotular(Graphics2D dibujo, List<Guia> guias, int codo, int direccion) {
            guias.sort(java.util.Comparator.comparingInt(Guia::y));
            int siguiente = 9;
            for (int i = 0; i < guias.size(); i++) {
                Guia guia = guias.get(i);
                int y = Math.max(siguiente, Math.min(guia.y(), getHeight() - 9 - 17 * (guias.size() - i - 1)));
                siguiente = y + 17;
                int extremo = codo + 6 * direccion;
                dibujo.setColor(STOCK[guia.indice()]);
                dibujo.drawLine(guia.x(), guia.y(), codo, y);
                dibujo.drawLine(codo, y, extremo, y);
                String texto = porcentajes[guia.indice()] + " %";
                int ancho = dibujo.getFontMetrics().stringWidth(texto);
                dibujo.setColor(paleta.texto());
                dibujo.drawString(texto, direccion < 0 ? extremo - ancho - 3 : extremo + 3, y + 4);
            }
        }
    }

    private static void textoCentrado(Graphics2D dibujo, String texto, int centro, int altura) {
        dibujo.drawString(texto, centro - dibujo.getFontMetrics().stringWidth(texto) / 2, altura);
    }
}
