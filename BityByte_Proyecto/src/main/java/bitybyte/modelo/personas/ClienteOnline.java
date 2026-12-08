package bitybyte.modelo.personas;

import bitybyte.interfaces.Autenticable;
import bitybyte.interfaces.Desactivable;
import bitybyte.modelo.ventas.Carrito;
import bitybyte.utilidades.SeguridadContrasenas;

public class ClienteOnline extends Cliente implements Desactivable, Autenticable {
    private String contrasena;
    private final Carrito carrito;
    private boolean activo;

    public ClienteOnline(Persona persona, String contrasena, Carrito carrito, boolean activo) {
        super(persona);

        if(contrasena == null || contrasena.isBlank()){
            throw new IllegalArgumentException("La contraseña no puede estar vacía.");}
        if (carrito == null) {
            throw new IllegalArgumentException("El ClienteOnline debe tener un carrito.");}

        this.contrasena = contrasena;
        this.carrito = carrito;
        this.activo = activo;
    }

    public Carrito getCarrito() {return carrito;}

    public boolean puedeComprarEnLinea() {return activo;}

    public String getHashContrasena() {return contrasena;}

    @Override
    public boolean validarCredenciales(String contrasena) {
        return activo && SeguridadContrasenas.verificar(
                contrasena, this.contrasena
        );
    }

    @Override
    public boolean cambiarContrasena(String actual, String nueva) {
        if (!activo || nueva == null || nueva.isBlank()) {
            return false;
        }

        if (!validarCredenciales(actual)) {
            return false;
        }

        this.contrasena =
                SeguridadContrasenas.generarHash(nueva);

        return true;
    }

    @Override
    public boolean estaActivo() {return activo;}

    @Override
    public void activar() {this.activo = true;}

    @Override
    public void desactivar() {this.activo = false;}
}
