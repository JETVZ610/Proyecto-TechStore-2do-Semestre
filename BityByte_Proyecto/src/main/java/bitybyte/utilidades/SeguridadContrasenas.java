package bitybyte.utilidades;

import com.password4j.Argon2Function;
import com.password4j.Password;
import com.password4j.types.Argon2;

public final class SeguridadContrasenas {

    private static final Argon2Function ALGORITMO =
            Argon2Function.getInstance(
                    19456, 2, 1, 32, Argon2.ID
            );

    private SeguridadContrasenas() {
    }

    public static void validarFormato(String contrasena) {
        if (contrasena == null || contrasena.isBlank() || contrasena.length() > 255) {
            throw new IllegalArgumentException("La contraseña debe contener entre 1 y 255 caracteres.");
        }
    }

    public static String generarHash(String contrasena) {

        if (contrasena == null || contrasena.isBlank()) {
            throw new IllegalArgumentException(
                    "La contraseña no puede estar vacía.");
        }

        return Password.hash(contrasena)
                .addRandomSalt(16)
                .with(ALGORITMO)
                .getResult();
    }

    public static boolean verificar(String contrasena,
                                    String hash) {

        if (contrasena == null || contrasena.isBlank()
                || hash == null
                || !hash.startsWith("$argon2id$")) {
            return false;
        }

        return Password.check(contrasena, hash)
                .with(ALGORITMO);
    }
}
