package bitybyte.vista.paneles;

import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import bitybyte.vista.componentes.SelectorFecha;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

import static bitybyte.vista.paneles.EstiloGestionEmpleado.ALTO_FILTRO;

final class FiltroPeriodoEmpleado extends JPanel {
    private static final ZoneId ZONA_TIENDA = ZoneId.of("America/Guayaquil");

    record Periodo(LocalDate desde, LocalDate hasta) {
        // Tope del tipo DATETIME2 usado por las consultas de Finanzas y Estadísticas.
        private static final LocalDate LIMITE_SQL = LocalDate.of(9999, 12, 31);

        LocalDate hastaConsulta() {
            return hasta == null ? LIMITE_SQL : hasta;
        }

        String descripcion() {
            return hasta == null ? "Desde " + desde : desde + " a " + hasta;
        }
    }

    private final SelectorFecha desde;
    private final SelectorFecha hasta;
    private final JButton limpiar = new BotonVisual("Limpiar");
    private final JButton consultar = new BotonDegradado("Consultar", false, 16);
    private final JComboBox<?> tipo;

    FiltroPeriodoEmpleado(JComboBox<?> tipo, Runnable alConsultar) {
        super(new MigLayout(tipo == null ? "insets 0, wrap 4, gap 10 5" : "insets 0, fillx, wrap 5, gap 10 5",
                tipo == null ? "[144:190,fill][144:190,fill][78!,fill][116!,fill]"
                        : "[185:240,grow 80,fill][144:158,grow 10,fill][144:158,grow 10,fill][78!,fill][116!,fill]"));
        this.tipo = tipo;
        desde = new SelectorFecha("Desde", alConsultar);
        hasta = new SelectorFecha("Hasta", alConsultar);
        setOpaque(false);

        if (tipo != null) {
            JLabel ver = etiqueta("Ver");
            ver.setLabelFor(tipo);
            tipo.setFont(Tema.FUENTE_NORMAL);
            add(ver);
        }
        JLabel inicio = etiqueta("Desde");
        desde.asociarEtiqueta(inicio);
        add(inicio);
        JLabel fin = etiqueta("Hasta");
        hasta.asociarEtiqueta(fin);
        add(fin, "span 3");
        if (tipo != null) {
            add(tipo, "wmin 0, " + ALTO_FILTRO);
        }
        add(desde, "wmin 0, " + ALTO_FILTRO);
        add(hasta, "wmin 0, " + ALTO_FILTRO);
        limpiar.setFont(Tema.FUENTE_NORMAL);
        add(limpiar, ALTO_FILTRO);
        add(consultar, "h 50!, aligny center");

        limpiar.addActionListener(e -> {
            fijarPeriodo(inicioMes(), null);
            if (tipo != null) {
                tipo.setSelectedIndex(0);
            }
            alConsultar.run();
        });
        consultar.addActionListener(e -> alConsultar.run());
        establecerMesActual();
    }

    private static JLabel etiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.FUENTE_NORMAL);
        return etiqueta;
    }

    private static LocalDate inicioMes() {
        return LocalDate.now(ZONA_TIENDA).withDayOfMonth(1);
    }

    void establecerMesActual() {
        LocalDate hoy = LocalDate.now(ZONA_TIENDA);
        fijarPeriodo(hoy.withDayOfMonth(1), hoy);
    }

    void fijarPeriodo(LocalDate inicio, LocalDate fin) {
        desde.setFecha(inicio);
        hasta.setFecha(fin);
    }

    Periodo leerPeriodo() {
        LocalDate inicio;
        LocalDate fin;
        try {
            inicio = desde.getFecha();
            fin = hasta.getFecha();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Ingresa las fechas en formato AAAA-MM-DD.", e);
        }
        if (inicio == null) {
            throw new IllegalArgumentException("Ingresa la fecha inicial.");
        }
        Periodo periodo = new Periodo(inicio, fin);
        LocalDate finConsulta = periodo.hastaConsulta();
        if (inicio.getYear() < 1 || inicio.isAfter(finConsulta) || finConsulta.isAfter(Periodo.LIMITE_SQL)) {
            throw new IllegalArgumentException("Ingresa un período válido. La fecha inicial debe ser anterior o igual a la final.");
        }
        return periodo;
    }

    void habilitarControles(boolean habilitar) {
        desde.setEnabled(habilitar);
        hasta.setEnabled(habilitar);
        limpiar.setEnabled(habilitar);
        consultar.setEnabled(habilitar);
        if (tipo != null) {
            tipo.setEnabled(habilitar);
        }
    }

    void aplicarTema(boolean oscuro) {
        desde.aplicarTema(oscuro);
        hasta.aplicarTema(oscuro);
    }
}
