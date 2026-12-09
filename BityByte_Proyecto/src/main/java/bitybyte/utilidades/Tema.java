package bitybyte.utilidades;

import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;

import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.util.prefs.Preferences;

public final class Tema {

    private static final String PREFERENCIA_TEMA = "temaOscuro";

    public record PaletaAcceso(Color fondo, Color texto, Color textoSecundario,
                               Color textoHover,
                               Color inicioAccion, Color finAccion,
                               Color inicioAccionHover, Color finAccionHover) {}

    private static final PaletaAcceso ACCESO_CLARO = new PaletaAcceso(
            Color.decode("#FDFDFD"), Color.decode("#10182C"), Color.decode("#595E68"),
            Color.decode("#087C99"),
            Color.decode("#051127"), Color.BLACK, Color.decode("#087C99"), Color.decode("#174268"));
    private static final PaletaAcceso ACCESO_OSCURO = new PaletaAcceso(
            Color.decode("#0F1624"), Color.decode("#F9FAFC"), Color.decode("#B6BBC5"),
            Color.decode("#6FE2F7"),
            Color.decode("#D82E7E"), Color.decode("#701F47"),
            Color.decode("#EB4498"), Color.decode("#9C2867"));

    // Colores principales
    public static final Color PRINCIPAL = Color.decode("#1A1F4F");
    public static final Color MARINO_OSCURO = Color.decode("#11163A");
    public static final Color ROSA = Color.decode("#C81F7A");
    public static final Color CELESTE = Color.decode("#27B4D1");

    // Fondos y superficies
    public static final Color FONDO = Color.decode("#F4F7FB");
    public static final Color GRIS_CLARO = Color.decode("#E9EEF5");
    public static final Color BLANCO = Color.WHITE;
    public static final Color BORDE = Color.decode("#DCE2EC");

    // Textos
    public static final Color TEXTO_PRINCIPAL = PRINCIPAL;
    public static final Color TEXTO_SECUNDARIO = Color.decode("#526078");
    public static final Color TEXTO_SOBRE_OSCURO = Color.decode("#8E97B3");

    // Estados
    public static final Color EXITO = Color.decode("#16A34A");
    public static final Color ERROR = Color.decode("#DC2626");
    public static final Color ADVERTENCIA = Color.decode("#D97706");

    // Colores de interacción
    public static final Color HOVER_PRINCIPAL = Color.decode("#232A63");
    public static final Color HOVER_ROSA = Color.decode("#D92B88");
    public static final Color HOVER_CELESTE = Color.decode("#33C0DD");

    // Tipografías
    public static final int TAMANO_TITULO_TIENDA = 48;

    static {
        FlatInterFont.installBasic();
    }

    public static final Font FUENTE_NORMAL =
            fuenteInter(14);

    public static final Font FUENTE_NEGRITA =
            fuenteInter(14).deriveFont(Font.BOLD);

    public static final Font FUENTE_TITULO =
            fuenteInter(26).deriveFont(Font.BOLD);

    public static final Font FUENTE_SUBTITULO =
            fuenteInter(18).deriveFont(Font.BOLD);

    public static final Font FUENTE_PEQUENA =
            fuenteInter(12);

    private Tema() {
    }

    public static void configurar() {

        FlatLightLaf.setup();

        // Configuración general
        configurarTipografiaSwing();
        UIManager.put("OptionPane.yesButtonText", "Sí");
        UIManager.put("OptionPane.noButtonText", "No");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        UIManager.put("Panel.background", FONDO);
        UIManager.put("Label.foreground", TEXTO_PRINCIPAL);

        // Bordes redondeados
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 12);

        // Foco y bordes
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", CELESTE);
        UIManager.put("Component.borderColor", BORDE);

        // Botones secundarios
        UIManager.put("Button.background", BLANCO);
        UIManager.put("Button.foreground", PRINCIPAL);
        UIManager.put("Button.hoverBackground", GRIS_CLARO);
        UIManager.put("Button.focusedBackground", GRIS_CLARO);
        UIManager.put("Button.pressedBackground", BORDE);

    // Botones predeterminados
        UIManager.put("Button.default.background", PRINCIPAL);
        UIManager.put("Button.default.foreground", BLANCO);
        UIManager.put("Button.default.hoverBackground", HOVER_PRINCIPAL);
        UIManager.put("Button.default.focusedBackground", PRINCIPAL);
        UIManager.put("Button.default.pressedBackground", MARINO_OSCURO);

        UIManager.put("Button.default.hoverForeground", BLANCO);
        UIManager.put("Button.default.focusedForeground", BLANCO);
        UIManager.put("Button.default.pressedForeground", BLANCO);

        // Campos de texto
        UIManager.put("TextField.background", BLANCO);
        UIManager.put("TextField.foreground", TEXTO_PRINCIPAL);

        UIManager.put("PasswordField.background", BLANCO);
        UIManager.put("PasswordField.foreground", TEXTO_PRINCIPAL);

        UIManager.put("ComboBox.background", BLANCO);
        UIManager.put("ComboBox.foreground", TEXTO_PRINCIPAL);

        // Tablas
        UIManager.put("Table.background", BLANCO);
        UIManager.put("Table.foreground", TEXTO_PRINCIPAL);
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", GRIS_CLARO);
        UIManager.put("Table.selectionBackground", GRIS_CLARO);
        UIManager.put("Table.selectionForeground", PRINCIPAL);

        // Encabezados de tablas
        UIManager.put("TableHeader.background", PRINCIPAL);
        UIManager.put("TableHeader.foreground", BLANCO);
        UIManager.put("TableHeader.height", 42);

        // Barras de desplazamiento
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
    }

    private static void configurarTipografiaSwing() {
        FontUIResource fuente = new FontUIResource(FUENTE_NORMAL);
        UIManager.put("defaultFont", fuente);
        // Los diálogos y el selector de archivos crean estos controles de Swing internamente.
        for (String clave : new String[]{
                "OptionPane.font", "OptionPane.messageFont", "OptionPane.buttonFont", "FileChooser.font",
                "Label.font", "Button.font", "ToggleButton.font", "CheckBox.font", "RadioButton.font",
                "TextField.font", "PasswordField.font", "TextArea.font", "TextPane.font", "EditorPane.font",
                "FormattedTextField.font", "ComboBox.font", "List.font", "Table.font", "TableHeader.font",
                "PopupMenu.font", "Menu.font", "MenuItem.font", "CheckBoxMenuItem.font",
                "RadioButtonMenuItem.font", "ToolTip.font"}) {
            UIManager.put(clave, fuente);
        }
    }

    public static PaletaAcceso paletaAcceso(boolean oscuro) {
        return oscuro ? ACCESO_OSCURO : ACCESO_CLARO;
    }

    public static boolean leerModoOscuro() {
        return Preferences.userNodeForPackage(Tema.class).getBoolean(PREFERENCIA_TEMA, false);
    }

    public static void guardarModoOscuro(boolean oscuro) {
        Preferences.userNodeForPackage(Tema.class).putBoolean(PREFERENCIA_TEMA, oscuro);
    }

    public static Font fuenteInter(float tamano) {
        return new Font(FlatInterFont.FAMILY, Font.PLAIN, 14).deriveFont(tamano);
    }

    public static Font fuenteTechnoma(float tamano) {
        Font fuente = new Font("Technoma", Font.PLAIN, 14).deriveFont(tamano);
        return fuente.getFamily().equalsIgnoreCase("Technoma") ? fuente : fuenteInter(tamano).deriveFont(Font.BOLD);
    }

    public static void aplicarBotonPrincipal(JButton boton) {

        boton.setBackground(PRINCIPAL);
        boton.setForeground(BLANCO);
        boton.setFont(FUENTE_NEGRITA);

        boton.setCursor(Cursor.getPredefinedCursor(
                Cursor.HAND_CURSOR));

        boton.putClientProperty(
                "FlatLaf.style",
                "hoverBackground: #232A63;" +
                        "focusedBackground: #1A1F4F;" +
                        "pressedBackground: #11163A;" +
                        "hoverForeground: #FFFFFF;" +
                        "focusedForeground: #FFFFFF;" +
                        "pressedForeground: #FFFFFF;"
        );
    }
}
