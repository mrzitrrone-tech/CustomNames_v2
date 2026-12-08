package mrzitrrone.util;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hilfsklasse für Versions-Checks (1.21.6+ Dialog vs. Anvil Fallback),
 * Hex-Farb-Validierung und GUI-Sounds.
 */
public final class ColorInputUtil {

    /** Protokoll-Version von Minecraft 1.21.6 (Einführung des Dialog-Systems). */
    public static final int PROTOCOL_1_21_6 = 771;

    private static final Pattern HEX_PATTERN = Pattern.compile("^#?[0-9A-Fa-f]{6}$");
    private static final Pattern MC_VERSION_PATTERN = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?");

    private static final boolean DIALOG_CLASS_AVAILABLE = classExists("io.papermc.paper.dialog.Dialog");

    private ColorInputUtil() {
    }

    private static boolean classExists(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Prüft, ob sowohl Server als auch der verbundene Spieler-Client
     * mindestens auf Minecraft 1.21.6 laufen und die Paper Dialog-API verfügbar ist.
     */
    public static boolean supportsDialog(Player player) {
        if (!DIALOG_CLASS_AVAILABLE || !isServerAtLeast(1, 21, 6)) {
            return false;
        }
        try {
            int proto = player.getProtocolVersion();
            // Wenn ProtocolVersion bekannt ist (> 0), muss der Client >= 1.21.6 (771) sein
            if (proto > 0 && proto < PROTOCOL_1_21_6) {
                return false;
            }
        } catch (Throwable ignored) {
        }
        return true;
    }

    /**
     * Prüft die Minecraft-Version des Servers (z.B. 1.21.6 oder 26.1+).
     */
    public static boolean isServerAtLeast(int reqMajor, int reqMinor, int reqPatch) {
        try {
            String mc = Bukkit.getMinecraftVersion();
            Matcher m = MC_VERSION_PATTERN.matcher(mc);
            if (!m.find()) {
                return false;
            }
            int major = Integer.parseInt(m.group(1));
            int minor = Integer.parseInt(m.group(2));
            int patch = m.group(3) != null ? Integer.parseInt(m.group(3)) : 0;

            if (major != reqMajor) return major > reqMajor;
            if (minor != reqMinor) return minor > reqMinor;
            return patch >= reqPatch;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Prüft, ob eine Eingabe ein gültiger 6-stelliger Hex-Farbcode ist
     * (z.B. {@code #FF0000} oder {@code FF0000}).
     */
    public static boolean isValidHexColor(String input) {
        if (input == null) {
            return false;
        }
        return HEX_PATTERN.matcher(input.trim()).matches();
    }

    /**
     * Normalisiert einen gültigen Hex-Farbcode auf das Format {@code #RRGGBB} (Großbuchstaben).
     * Gibt {@code null} zurück, wenn der Code ungültig ist.
     */
    public static String normalizeHexColor(String input) {
        if (!isValidHexColor(input)) {
            return null;
        }
        String trimmed = input.trim().toUpperCase(Locale.ROOT);
        return trimmed.startsWith("#") ? trimmed : "#" + trimmed;
    }

    /** Spielt den Wooden-Button-Click-On Sound ab. */
    public static void playClickSound(Player player) {
        if (player == null) return;
        player.playSound(player.getLocation(), Sound.BLOCK_WOODEN_BUTTON_CLICK_ON, 1.0f, 1.0f);
    }

    /** Spielt den Villager-No Fehler-Sound ab. */
    public static void playVillagerNo(Player player) {
        if (player == null) return;
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
    }
}
