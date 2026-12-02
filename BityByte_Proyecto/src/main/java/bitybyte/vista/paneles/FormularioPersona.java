package bitybyte.vista.paneles;

import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.personas.Persona;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;

class FormularioPersona extends JPanel {

    private final String cedula;
    private final JTextField nombres = new JTextField();
    private final JTextField apellidos = new JTextField();
    private final JTextField correo = new JTextField();
    private final JComboBox<OpcionCiudad> ciudad = new JComboBox<>();
    private final JTextField principal = new JTextField();
    private final JTextField secundaria = new JTextField();
    private final JTextField referencia = new JTextField();
    private final JTextArea telefonos = new JTextArea(3, 24);

    private record OpcionCiudad(Ciudad ciudad) {
        @Override
        public String toString() {
            return ciudad.getNombreCiudad() + ", " + ciudad.getProvincia();
        }
    }

    FormularioPersona(String cedula, String correoVerificado, List<Ciudad> ciudades) {
        super(new GridBagLayout());
        this.cedula = cedula;
        setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 16));
        JTextField cedulaFija = new JTextField(cedula, 24);
        cedulaFija.setEditable(false);
        if (correoVerificado != null) {
            correo.setText(correoVerificado);
            correo.setEditable(false);
        }
        for (Ciudad opcion : ciudades) {
            ciudad.addItem(new OpcionCiudad(opcion));
        }
        ciudad.setSelectedIndex(-1);

        agregarCampo(this, "Cédula", cedulaFija);
        agregarCampo(this, "Nombres", nombres);
        agregarCampo(this, "Apellidos", apellidos);
        agregarCampo(this, "Correo electrónico", correo);
        agregarCampo(this, "Ciudad", ciudad);
        agregarCampo(this, "Calle principal", principal);
        agregarCampo(this, "Calle secundaria (opcional)", secundaria);
        agregarCampo(this, "Referencia (opcional)", referencia);
        agregarCampo(this, "Teléfonos (uno por línea)", new JScrollPane(telefonos));
    }

    Persona obtenerDatos() {
        OpcionCiudad seleccion = (OpcionCiudad) ciudad.getSelectedItem();
        Direccion direccion = new Direccion(seleccion == null ? null : seleccion.ciudad(),
                principal.getText().trim(), secundaria.getText().trim(), referencia.getText().trim());
        List<String> contactos = Arrays.stream(telefonos.getText().split("\\R"))
                .map(String::trim).filter(texto -> !texto.isEmpty()).toList();
        return new Persona(0, cedula, nombres.getText().trim(), apellidos.getText().trim(),
                correo.getText().trim(), contactos, direccion);
    }

    void cargar(Persona persona) {
        nombres.setText(persona.getNombres());
        apellidos.setText(persona.getApellidos());
        correo.setText(persona.getCorreoElectronico());
        Direccion direccion = persona.getDireccion();
        principal.setText(direccion.getCallePrincipal());
        secundaria.setText(direccion.getCalleSecundaria());
        referencia.setText(direccion.getReferencia());
        telefonos.setText(String.join("\n", persona.getTelefonos()));
        for (int i = 0; i < ciudad.getItemCount(); i++) {
            if (ciudad.getItemAt(i).ciudad().getIdCiudad() == direccion.getCiudad().getIdCiudad()) {
                ciudad.setSelectedIndex(i);
                break;
            }
        }
    }

    void habilitarCampos(boolean habilitados) {
        for (JComponent campo : List.of(nombres, apellidos, correo, ciudad, principal,
                secundaria, referencia, telefonos)) {
            campo.setEnabled(habilitados);
        }
    }

    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo) {
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridy = panel.getComponentCount() / 2;
        posicion.anchor = GridBagConstraints.WEST;
        posicion.insets = new Insets(3, 4, 3, 4);
        posicion.gridx = 0;
        JLabel label = new JLabel(etiqueta);
        label.setLabelFor(campo);
        panel.add(label, posicion);
        posicion.gridx = 1;
        posicion.weightx = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, posicion);
    }
}
