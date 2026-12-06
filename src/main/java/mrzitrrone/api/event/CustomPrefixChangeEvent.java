package mrzitrrone.api.event;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Wird ausgelöst, wenn das Prefix eines Spielers gesetzt oder entfernt wird.
 * Ist {@link #getNewRawPrefix()} {@code null}, handelt es sich um ein Entfernen/Reset.
 */
public class CustomPrefixChangeEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerUuid;
    private final Player player;
    private final String oldRawPrefix;
    private String newRawPrefix;
    private boolean cancelled;

    public CustomPrefixChangeEvent(@NotNull UUID playerUuid,
                                   @Nullable Player player,
                                   @Nullable String oldRawPrefix,
                                   @Nullable String newRawPrefix) {
        super(!Bukkit.isPrimaryThread());
        this.playerUuid = playerUuid;
        this.player = player;
        this.oldRawPrefix = oldRawPrefix;
        this.newRawPrefix = newRawPrefix;
    }

    public @NotNull UUID getPlayerUuid() {
        return playerUuid;
    }

    public @Nullable Player getPlayer() {
        return player;
    }

    public @Nullable String getOldRawPrefix() {
        return oldRawPrefix;
    }

    public @Nullable String getNewRawPrefix() {
        return newRawPrefix;
    }

    public void setNewRawPrefix(@Nullable String newRawPrefix) {
        this.newRawPrefix = newRawPrefix;
    }

    public boolean isReset() {
        return newRawPrefix == null || newRawPrefix.isBlank();
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
