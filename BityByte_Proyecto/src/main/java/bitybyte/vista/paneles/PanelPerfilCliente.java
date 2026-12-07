package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Persona;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PanelPerfilCliente extends JPanel {

    private final Sesion sesion;
    private final Consumer<Persona> alCargarPerfil;
    private final ClienteOnlineDAO clienteDAO = new ClienteOnlineDAO();
    private final JScrollPane scroll = new JScrollPane();
    private final JButton btnRecargar = new BotonDegradado("Recargar datos", false);
    private final JButton btnGuardar = new BotonDegradado("Guardar cambios", true);
    private final JLabel titulo = new JLabel("Datos de mi Perfil");
    private final JLabel lblMensaje = new JLabel(" ");
    private Color superficie;
    private Color estadoMensaje = Tema.TEXTO_SECUNDARIO;
    private boolean oscuro;
    private FormularioPersona formulario;
    private Persona original;
    private boolean ocupado;
    private boolean guardando;
    private boolean requiereRecarga;

    private record Perfil(Persona persona, List<Ciudad> ciudades) {}

    public PanelPerfilCliente(Sesion sesion, boolean oscuro, Consumer<Persona> alCargarPerfil) {
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        this.alCargarPerfil = alCargarPerfil;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 26, 14, 26));
        inicializarComponentes();
        aplicarTema(oscuro);
        actualizarControles();
    }

    private void inicializarComponentes() {
        titulo.setFont(Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA));
        add(titulo, BorderLayout.NORTH);

        JPanel cuadro = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                try {
                    dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    dibujo.setColor(new Color(0, 0, 0, 28));
                    dibujo.fillRoundRect(4, 5, getWidth() - 5, getHeight() - 5, 22, 22);
                    dibujo.setColor(superficie);
                    dibujo.fillRoundRect(0, 0, getWidth() - 5, getHeight() - 5, 22, 22);
                } finally {
                    dibujo.dispose();
                }
            }
        };
        cuadro.setOpaque(false);
        cuadro.setBorder(BorderFactory.createEmptyBorder(12, 15, 15, 15));
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        cuadro.add(scroll);
        add(cuadro, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new MigLayout("insets 0, fillx, gapx 24px", "[grow,center][grow,center]"));
        acciones.setOpaque(false);
        acciones.add(btnGuardar, "w 280px!, h 72px!");
        acciones.add(btnRecargar, "w 280px!, h 72px!");

        JPanel pie = new JPanel(new BorderLayout(0, 4));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.fuenteInter(14));
        pie.add(lblMensaje, BorderLayout.NORTH);
        pie.add(acciones, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);

        btnGuardar.addActionListener(e -> guardar());
        btnRecargar.addActionListener(e -> {
            if (formulario == null || JOptionPane.showConfirmDialog(this,
                    "¿Recargar la ficha y descartar los cambios sin guardar?",
                    "Recargar perfil", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                cargar();
            }
        });
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        setBackground(Color.decode(oscuro ? "#0F1624" : "#F5F7FA"));
        superficie = Color.decode(oscuro ? "#18243D" : "#FFFFFF");
        titulo.setForeground(Color.decode(oscuro ? "#F1F5F9" : "#172033"));
        actualizarColorMensaje();
        if (formulario != null) {
            formulario.aplicarTemaPerfil(oscuro);
        }
        repaint();
    }

    public void abrir() {
        if (formulario == null && !ocupado) {
            cargar();
        }
    }

    private void cargar() {
        ejecutar(() -> new Perfil(clienteDAO.consultarPerfil(sesion.getIdPersona()), new CiudadDAO().listar()),
                perfil -> {
                    formulario = new FormularioPersona(perfil.persona().getCedula(), null, perfil.ciudades());
                    formulario.aplicarTemaPerfil(oscuro);
                    scroll.setViewportView(formulario);
                    mostrarPerfil(perfil.persona());
                    mostrarMensaje("El correo se usa para iniciar sesión.", Tema.TEXTO_SECUNDARIO);
                }, "Cargando perfil...", "No fue posible cargar el perfil.", false);
    }

    private void mostrarPerfil(Persona persona) {
        original = persona;
        formulario.cargar(persona);
        requiereRecarga = false;
        alCargarPerfil.accept(persona);
    }

    private void guardar() {
        Persona datos;
        try {
            datos = formulario.obtenerDatos();
        } catch (IllegalArgumentException e) {
            mostrarMensaje(e.getMessage(), Tema.ERROR);
            return;
        }

        Persona anterior = original;
        ejecutar(() -> clienteDAO.actualizarPerfil(sesion.getIdPersona(), anterior, datos),
                persona -> {
                    mostrarPerfil(persona);
                    mostrarMensaje("Perfil actualizado.", Tema.EXITO);
                }, "Guardando perfil...", "No se pudo confirmar el guardado. Recarga los datos antes de reintentar.",
                true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar, String mensaje,
                              String fallo, boolean escritura) {
        ocupado = true;
        guardando = escritura;
        mostrarMensaje(mensaje, Tema.TEXTO_SECUNDARIO);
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
                    requiereRecarga = true;
                    mostrarMensaje(fallo, Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    requiereRecarga = !(causa instanceof IllegalArgumentException);
                    if (causa instanceof SecurityException) {
                        original = null;
                        formulario = null;
                        scroll.setViewportView(null);
                    }
                    mostrarMensaje(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : fallo, Tema.ERROR);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        estadoMensaje = color;
        actualizarColorMensaje();
        lblMensaje.setToolTipText(mensaje);
    }

    private void actualizarColorMensaje() {
        Color color = estadoMensaje;
        if (oscuro) {
            color = Tema.ERROR.equals(color) ? Color.decode("#FFA7AD")
                    : Tema.EXITO.equals(color) ? Color.decode("#86E6AC") : Color.decode("#CBD5E1");
        }
        lblMensaje.setForeground(color);
    }

    private void actualizarControles() {
        boolean editable = !ocupado && formulario != null && !requiereRecarga;
        btnRecargar.setEnabled(!ocupado);
        btnGuardar.setEnabled(editable);
        if (formulario != null) {
            formulario.habilitarCampos(editable);
        }
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
