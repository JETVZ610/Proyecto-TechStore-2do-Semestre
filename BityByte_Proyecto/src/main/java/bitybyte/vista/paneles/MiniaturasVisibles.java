package bitybyte.vista.paneles;

import bitybyte.utilidades.CargadorImagenes;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Carga una tarjeta visible a la vez y deja las fotos fuera de vista en la caché compartida. */
final class MiniaturasVisibles {
    private final JComponent rejilla;
    private final Map<JComponent, Peticion> peticiones = new LinkedHashMap<>();
    private final ChangeListener alDesplazar = e -> programar();
    private final List<JViewport> viewports = new ArrayList<>();
    private boolean programada;
    private boolean cargando;

    private static final class Peticion {
        final String ruta;
        final int ancho;
        final int alto;
        final Consumer<ImageIcon> mostrar;
        boolean visibleCargada;
        boolean sinImagen;

        Peticion(String ruta, int ancho, int alto, Consumer<ImageIcon> mostrar) {
            this.ruta = ruta;
            this.ancho = ancho;
            this.alto = alto;
            this.mostrar = mostrar;
        }
    }

    MiniaturasVisibles(JComponent rejilla) {
        this.rejilla = rejilla;
        rejilla.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & (HierarchyEvent.PARENT_CHANGED | HierarchyEvent.SHOWING_CHANGED)) != 0) {
                viewports.forEach(viewport -> viewport.removeChangeListener(alDesplazar));
                viewports.clear();
                if (rejilla.isShowing()) {
                    for (Container padre = rejilla.getParent(); padre != null; padre = padre.getParent()) {
                        if (padre instanceof JViewport viewport) {
                            viewports.add(viewport);
                            viewport.addChangeListener(alDesplazar);
                        }
                    }
                }
                programar();
            }
        });
        rejilla.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { programar(); }
        });
    }

    void limpiar() {
        peticiones.clear();
    }

    void registrar(JComponent tarjeta, String ruta, int ancho, int alto, Consumer<ImageIcon> mostrar) {
        if (ruta != null && !ruta.isBlank()) {
            peticiones.put(tarjeta, new Peticion(ruta, ancho, alto, mostrar));
        }
    }

    void programar() {
        if (!programada) {
            programada = true;
            SwingUtilities.invokeLater(() -> {
                programada = false;
                cargarVisibles();
            });
        }
    }

    private void cargarVisibles() {
        Rectangle visible = rejilla.isShowing() ? rejilla.getVisibleRect() : new Rectangle();
        for (var entrada : peticiones.entrySet()) {
            JComponent tarjeta = entrada.getKey();
            Peticion peticion = entrada.getValue();
            if (!visible.intersects(tarjeta.getBounds())) {
                if (peticion.visibleCargada) {
                    peticion.visibleCargada = false;
                    peticion.mostrar.accept(null);
                }
            } else if (!cargando && !peticion.visibleCargada && !peticion.sinImagen) {
                cargar(tarjeta, peticion);
            }
        }
    }

    private void cargar(JComponent tarjeta, Peticion peticion) {
        cargando = true;
        CargadorImagenes.cargarEnSegundoPlano(() -> CargadorImagenes.cargar(peticion.ruta, peticion.ancho, peticion.alto),
                imagen -> {
                    cargando = false;
                    if (peticiones.get(tarjeta) == peticion && rejilla.isShowing()
                            && rejilla.getVisibleRect().intersects(tarjeta.getBounds())) {
                        peticion.sinImagen = imagen == null;
                        peticion.visibleCargada = imagen != null;
                        peticion.mostrar.accept(imagen);
                    }
                    programar();
                });
    }
}
