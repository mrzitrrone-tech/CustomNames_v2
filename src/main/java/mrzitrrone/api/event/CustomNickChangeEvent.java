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
 * Wird ausgelöst, wenn ein Spieler seinen Nickname über {@code /nick}
 * oder die {@link mrzitrrone.api.CustomNameAPI} setzt oder zurücksetzt.
 */
public class CustomNickChangeEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerUuid;
    private final Player player;
    private final String oldNickname;
    private String newNickname;
    private boolean cancelled;

    public CustomNickChangeEvent(@NotNull UUID playerUuid,
                                 @Nullable Player player,
                                 @Nullable String oldNickname,
                                 @Nullable String newNickname) {
        super(!Bukkit.isPrimaryThread());
        this.playerUuid = playerUuid;
        this.player = player;
        this.oldNickname = oldNickname;
        this.newNickname = newNickname;
    }

    public @NotNull UUID getPlayerUuid() {
        return playerUuid;
    }

    public @Nullable Player getPlayer() {
        return player;
    }

    public @Nullable String getOldNickname() {
        return oldNickname;
    }

    public @Nullable String getNewNickname() {
        return newNickname;
    }

    public void setNewNickname(@Nullable String newNickname) {
        this.newNickname = newNickname;
    }

    public boolean isReset() {
        return newNickname == null || newNickname.isBlank();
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
