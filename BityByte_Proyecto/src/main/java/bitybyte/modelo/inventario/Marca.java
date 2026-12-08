package bitybyte.modelo.inventario;

import bitybyte.interfaces.Desactivable;

public class Marca implements Desactivable {

    private final int idMarca;
    private final String nombre;
    private boolean activo;

    public Marca(int idMarca, String nombre, boolean activo) {

        validarNombre(nombre);

        this.idMarca = idMarca;
        this.nombre = nombre;
        this.activo = activo;
    }

    public int getIdMarca() {return idMarca;}
    public String getNombre() {return nombre;}

    @Override
    public boolean estaActivo() {return activo;}

    @Override
    public void activar() {this.activo = true;}

    @Override
    public void desactivar() {this.activo = false;}

    public static void validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la marca no puede estar vacío.");}
        if (nombre.length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar los 100 caracteres.");}
    }
}
