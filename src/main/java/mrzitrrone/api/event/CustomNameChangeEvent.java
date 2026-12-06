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
 * Wird ausgelöst, wenn der CustomName eines Spielers geändert wird.
 * Kann durch andere Plugins (z.B. ein Settings- oder Moderations-Plugin)
 * angepasst oder abgebrochen werden.
 */
public class CustomNameChangeEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerUuid;
    private final Player player;
    private final String oldRawName;
    private String newRawName;
    private boolean nick;
    private boolean cancelled;

    public CustomNameChangeEvent(@NotNull UUID playerUuid,
                                 @Nullable Player player,
                                 @Nullable String oldRawName,
                                 @NotNull String newRawName,
                                 boolean nick) {
        super(!Bukkit.isPrimaryThread());
        this.playerUuid = playerUuid;
        this.player = player;
        this.oldRawName = oldRawName;
        this.newRawName = newRawName;
        this.nick = nick;
    }

    public @NotNull UUID getPlayerUuid() {
        return playerUuid;
    }

    public @Nullable Player getPlayer() {
        return player;
    }

    public @Nullable String getOldRawName() {
        return oldRawName;
    }

    public @NotNull String getNewRawName() {
        return newRawName;
    }

    public void setNewRawName(@NotNull String newRawName) {
        this.newRawName = newRawName;
    }

    public boolean isNick() {
        return nick;
    }

    public void setNick(boolean nick) {
        this.nick = nick;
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
