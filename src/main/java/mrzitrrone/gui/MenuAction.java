package mrzitrrone.gui;

/**
 * Eine Aktion, die an einem GUI-Slot hängt.
 */
public record MenuAction(Type type, String value) {

    public enum Type {
        /** Öffnet das Farb-Auswahl-Menü (Preset Color Picker) */
        OPEN_COLORS,
        /** Öffnet das 4-Row Gradient/Hex-Farb-Menü (mit 2x Oak Sign) */
        OPEN_GRADIENT,
        /** Öffnet Dialog (1.21.6+) bzw. Anvil (<1.21.6) für Hex-Farbe 1 */
        PICK_HEX_COLOR_1,
        /** Öffnet Dialog (1.21.6+) bzw. Anvil (<1.21.6) für Hex-Farbe 2 */
        PICK_HEX_COLOR_2,
        /** Startet die MiniMessage Chat-Eingabe für den Namen (API/Optional) */
        INPUT_NAME,
        /** Startet die MiniMessage Chat-Eingabe für das Prefix (API/Optional) */
        INPUT_PREFIX,
        /** Setzt den Namen zurück */
        RESET_NAME,
        /** Entfernt das Prefix */
        RESET_PREFIX,
        /** Schließt das GUI */
        CLOSE,
        /** Zurück ins vorherige Menü / Settings-Callback */
        BACK,
        /** Wählt eine Preset-Farbe (value = MiniMessage Format Template) */
        SELECT_COLOR,
        /** Keine Aktion (Deko / Vorschau) */
        NONE
    }

    public static MenuAction of(Type type) {
        return new MenuAction(type, null);
    }
}
