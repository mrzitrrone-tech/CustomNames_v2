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
 * Wird ausgelöst, wenn der CustomName eines Spielers zurückgesetzt wird.
 */
public class CustomNameResetEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerUuid;
    private final Player player;
    private final String previousRawName;
    private boolean cancelled;

    public CustomNameResetEvent(@NotNull UUID playerUuid,
                                @Nullable Player player,
                                @Nullable String previousRawName) {
        super(!Bukkit.isPrimaryThread());
        this.playerUuid = playerUuid;
        this.player = player;
        this.previousRawName = previousRawName;
    }

    public @NotNull UUID getPlayerUuid() {
        return playerUuid;
    }

    public @Nullable Player getPlayer() {
        return player;
    }

    public @Nullable String getPreviousRawName() {
        return previousRawName;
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
