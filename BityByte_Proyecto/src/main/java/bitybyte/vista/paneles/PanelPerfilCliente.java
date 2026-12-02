package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Persona;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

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
    private final JButton btnRecargar = new JButton("Recargar datos");
    private final JButton btnGuardar = new JButton("Guardar cambios");
    private final JLabel lblMensaje = new JLabel(" ");
    private FormularioPersona formulario;
    private Persona original;
    private boolean ocupado;
    private boolean guardando;
    private boolean requiereRecarga;

    private record Perfil(Persona persona, List<Ciudad> ciudades) {}

    public PanelPerfilCliente(Sesion sesion, Consumer<Persona> alCargarPerfil) {
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        this.alCargarPerfil = alCargarPerfil;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        inicializarComponentes();
        actualizarControles();
    }

    private void inicializarComponentes() {
        JLabel titulo = new JLabel("Datos personales y dirección principal");
        titulo.setFont(Tema.FUENTE_TITULO);
        add(titulo, BorderLayout.NORTH);

        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        Tema.aplicarBotonPrincipal(btnGuardar);
        acciones.add(btnRecargar);
        acciones.add(btnGuardar);

        JPanel pie = new JPanel(new BorderLayout(0, 4));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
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

    public void abrir() {
        if (formulario == null && !ocupado) {
            cargar();
        }
    }

    private void cargar() {
        ejecutar(() -> new Perfil(clienteDAO.consultarPerfil(sesion.getIdPersona()), new CiudadDAO().listar()),
                perfil -> {
                    formulario = new FormularioPersona(perfil.persona().getCedula(), null, perfil.ciudades());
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
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(mensaje);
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
