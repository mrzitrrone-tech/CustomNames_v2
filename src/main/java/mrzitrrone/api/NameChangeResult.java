package mrzitrrone.api;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Ergebnis einer Namens- oder Prefix-Änderung über die {@link CustomNameAPI}.
 */
public record NameChangeResult(
        @NotNull Status status,
        @Nullable String rawValue,
        @Nullable Component formattedValue,
        @Nullable Component message
) {

    public enum Status {
        /** Änderung war erfolgreich. */
        SUCCESS,
        /** Keine Berechtigung (z.B. customname.use, customname.nick oder customname.prefix.use). */
        NO_PERMISSION,
        /** Ungültiges MiniMessage-Format oder leerer Text. */
        INVALID_FORMAT,
        /** Bei /customname wurde versucht, den Klartext-Namen zu ändern (statt /nick zu nutzen). */
        NAME_MISMATCH,
        /** Bei /nick wurden unerlaubte Farbcodes / MiniMessage-Tags verwendet. */
        COLORS_NOT_ALLOWED,
        /** Der Text überschreitet die konfigurierte Maximallänge. */
        TOO_LONG,
        /** Der Text enthält ein gesperrtes Wort aus der Config. */
        BLOCKED_WORD,
        /** Das Feature (z.B. Prefix-System) ist in der Config deaktiviert. */
        FEATURE_DISABLED,
        /** Die Änderung wurde durch ein Bukkit-Event abgebrochen. */
        CANCELLED
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public static @NotNull NameChangeResult success(@Nullable String rawValue,
                                                    @Nullable Component formattedValue,
                                                    @Nullable Component message) {
        return new NameChangeResult(Status.SUCCESS, rawValue, formattedValue, message);
    }

    public static @NotNull NameChangeResult failure(@NotNull Status status, @Nullable Component message) {
        return new NameChangeResult(status, null, null, message);
    }
}
