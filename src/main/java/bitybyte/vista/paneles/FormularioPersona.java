package bitybyte.vista.paneles;

import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.personas.Persona;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

class FormularioPersona extends JPanel {

    private final String cedula;
    private final boolean dosColumnas;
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
        this(cedula, correoVerificado, ciudades, false);
    }

    FormularioPersona(String cedula, String correoVerificado, List<Ciudad> ciudades, boolean dosColumnas) {
        super(new GridBagLayout());
        this.cedula = cedula;
        this.dosColumnas = dosColumnas;
        setBorder(dosColumnas ? BorderFactory.createEmptyBorder()
                : BorderFactory.createEmptyBorder(12, 16, 4, 16));
        JTextField cedulaFija = new JTextField(cedula, 24);
        cedulaFija.setEditable(false);
        if (dosColumnas) {
            ((GridBagLayout) getLayout()).columnWidths = new int[]{230, 230};
            for (JTextField campo : List.of(cedulaFija, nombres, apellidos, correo, principal, secundaria, referencia)) {
                campo.setColumns(20);
            }
        }
        if (correoVerificado != null) {
            correo.setText(correoVerificado);
            correo.setEditable(false);
        }
        for (Ciudad opcion : ciudades) {
            ciudad.addItem(new OpcionCiudad(opcion));
        }
        ciudad.setSelectedIndex(-1);

        agregarCampo(this, dosColumnas ? "Cédula de identidad" : "Cédula", cedulaFija);
        if (dosColumnas) {
            agregarCampo(this, "Correo electrónico", correo);
        }
        agregarCampo(this, "Nombres", nombres);
        agregarCampo(this, "Apellidos", apellidos);
        if (!dosColumnas) {
            agregarCampo(this, "Correo electrónico", correo);
        }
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

    void aplicarTemaPerfil(boolean oscuro) {
        aplicarTemaPerfil(oscuro, Color.decode(oscuro ? "#18243D" : "#FFFFFF"));
    }

    void aplicarTemaPerfil(boolean oscuro, Color superficie) {
        Color campo = Color.decode(oscuro ? "#202E47" : "#FFFFFF");
        Color lectura = Color.decode(oscuro ? "#1B283E" : "#F4F7FB");
        Color texto = Color.decode(oscuro ? "#F1F5F9" : "#172033");
        Color secundario = Color.decode(oscuro ? "#CBD5E1" : "#526078");
        Color borde = Color.decode(oscuro ? "#43536D" : "#DCE2EC");
        Color seleccionado = Color.decode(oscuro ? "#304866" : "#E7EEF6");
        setBackground(superficie);
        setForeground(texto);

        for (Component componente : getComponents()) {
            componente.setFont(Tema.fuenteInter(dosColumnas && componente instanceof JLabel ? 14 : 15));
            componente.setForeground(texto);
            if (componente instanceof JTextField entrada) {
                entrada.putClientProperty("FlatLaf.style", Map.of("disabledBackground", lectura,
                        "inactiveBackground", lectura, "focusedBackground", campo, "borderColor", borde));
                aplicarColoresEdicion(entrada, campo, lectura, texto, secundario, seleccionado);
            } else if (componente instanceof JScrollPane areaTelefonos) {
                areaTelefonos.putClientProperty("FlatLaf.style", Map.of("arc", 12, "borderColor", borde));
                areaTelefonos.getViewport().setBackground(campo);
                telefonos.putClientProperty("FlatLaf.style", Map.of("disabledBackground", lectura,
                        "focusedBackground", campo));
                aplicarColoresEdicion(telefonos, campo, lectura, texto, secundario, seleccionado);
            }
        }

        ciudad.setBackground(campo);
        ciudad.putClientProperty("FlatLaf.style", Map.of("disabledBackground", lectura,
                "disabledForeground", secundario, "focusedBackground", campo, "popupBackground", campo,
                "buttonBackground", campo, "buttonFocusedBackground", campo,
                "buttonArrowColor", secundario, "borderColor", borde));
        DefaultListCellRenderer renderizador = new DefaultListCellRenderer();
        ciudad.setRenderer((lista, valor, indice, seleccionadoEnLista, foco) -> {
            Component opcion = renderizador.getListCellRendererComponent(lista, valor,
                    indice, seleccionadoEnLista, foco);
            opcion.setBackground(seleccionadoEnLista ? seleccionado : campo);
            opcion.setForeground(ciudad.isEnabled() ? texto : secundario);
            opcion.setFont(ciudad.getFont());
            return opcion;
        });
    }

    private static void aplicarColoresEdicion(JTextComponent entrada, Color fondo, Color lectura,
                                              Color texto, Color secundario, Color seleccionado) {
        entrada.setFont(Tema.fuenteInter(15));
        entrada.setBackground(entrada.isEnabled() && entrada.isEditable() ? fondo : lectura);
        entrada.setForeground(texto);
        entrada.setDisabledTextColor(secundario);
        entrada.setCaretColor(texto);
        entrada.setSelectionColor(seleccionado);
        entrada.setSelectedTextColor(texto);
    }

    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo) {
        int indice = panel.getComponentCount() / 2;
        if (dosColumnas) {
            agregarCampoEnColumna(indice % 2, indice / 2 * 2, etiqueta, campo);
            return;
        }
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridy = indice;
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

    void agregarClavesRegistro(JLabel indicacion, JPasswordField contrasena, JPasswordField confirmacion) {
        GridBagLayout distribucion = (GridBagLayout) getLayout();
        int fila = distribucion.getConstraints(getComponent(getComponentCount() - 1)).gridy + 1;
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridx = 0;
        posicion.gridy = fila;
        posicion.gridwidth = 2;
        posicion.anchor = GridBagConstraints.WEST;
        posicion.insets = new Insets(8, 0, 5, 0);
        add(indicacion, posicion);
        agregarCampoEnColumna(0, fila + 1, "Contraseña", contrasena);
        agregarCampoEnColumna(1, fila + 1, "Confirmar contraseña", confirmacion);
    }

    private void agregarCampoEnColumna(int columna, int fila, String etiqueta, JComponent campo) {
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridx = columna;
        posicion.gridy = fila;
        posicion.anchor = GridBagConstraints.WEST;
        posicion.insets = new Insets(2, 0, 2, 16);
        JLabel rotulo = new JLabel(etiqueta);
        rotulo.setFont(Tema.fuenteInter(14));
        rotulo.setForeground(getForeground());
        rotulo.setLabelFor(campo);
        add(rotulo, posicion);
        posicion.gridy++;
        posicion.insets = new Insets(0, 0, 8, 16);
        posicion.weightx = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        campo.setPreferredSize(new Dimension(220, campo instanceof JScrollPane ? campo.getPreferredSize().height : 32));
        add(campo, posicion);
    }
}
