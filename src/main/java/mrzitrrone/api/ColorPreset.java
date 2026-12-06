package mrzitrrone.api;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Repräsentiert ein konfigurierbares Farb-Preset aus {@code color-menu.colors}.
 */
public record ColorPreset(
        @NotNull String name,
        @NotNull String material,
        @NotNull String format,
        @Nullable Integer slot,
        @NotNull String permission,
        @NotNull List<String> lore,
        boolean glow
) {

    /**
     * Ersetzt {@code <player>} und {@code %player%} im Format mit dem Spielernamen.
     */
    public @NotNull String resolveFormat(@NotNull String playerName) {
        return format
                .replace("%player%", playerName)
                .replace("<player>", playerName);
    }
}
