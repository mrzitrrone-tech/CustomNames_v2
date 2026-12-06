package mrzitrrone.listeners;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.NameChangeResult;
import mrzitrrone.gui.CustomNameGUI;
import mrzitrrone.gui.CustomNameHolder;
import mrzitrrone.gui.MenuAction;
import mrzitrrone.manager.ConfigManager;
import mrzitrrone.util.SchedulerUtil;
import mrzitrrone.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class GUIListener implements Listener {

    /** Art der erwarteten Chat-Eingabe. */
    public enum InputType {
        NAME,
        PREFIX
    }

    /** Aktive Eingabe-Session eines Spielers inkl. optionalem API-Callback. */
    public record PendingInput(InputType type, @Nullable Consumer<NameChangeResult> callback) {
    }

    private final CustomNamePlugin plugin;
    private final ConfigManager config;
    private final Map<UUID, PendingInput> awaitingInput = new ConcurrentHashMap<>();

    public GUIListener(CustomNamePlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CustomNameHolder holder)) {
            return;
        }
        // Immer canceln – auch Shift-Klicks aus dem eigenen Inventar
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null
                || !(event.getClickedInventory().getHolder() instanceof CustomNameHolder)) {
            return;
        }

        MenuAction action = holder.getAction(event.getSlot());
        if (action == null || action.type() == MenuAction.Type.NONE) {
            return;
        }

        Consumer<Player> backCallback = holder.getBackCallback();
        Consumer<Player> externalReturn = holder.getExternalReturnCallback();

        switch (action.type()) {
            case OPEN_COLORS -> new CustomNameGUI(plugin, player, externalReturn).openColorMenu();

            case BACK -> {
                if (backCallback != null) {
                    backCallback.accept(player);
                } else {
                    new CustomNameGUI(plugin, player).open();
                }
            }

            case CLOSE -> {
                player.closeInventory();
                if (config.hasMessage("gui-closed")) {
                    player.sendMessage(config.msg("gui-closed"));
                }
            }

            case INPUT_NAME -> {
                Consumer<NameChangeResult> onComplete = createInputFollowUp(player, externalReturn);
                startNameInput(player, onComplete);
            }

            case INPUT_PREFIX -> {
                Consumer<NameChangeResult> onComplete = createInputFollowUp(player, externalReturn);
                startPrefixInput(player, onComplete);
            }

            case RESET_NAME -> {
                if (plugin.getNameManager().removeCustomName(player)) {
                    player.sendMessage(config.msg("name-reset"));
                }
                reopenOrClose(player, holder);
            }

            case RESET_PREFIX -> {
                if (plugin.getPrefixManager().removePrefix(player.getUniqueId())) {
                    player.sendMessage(config.msg("prefix-reset"));
                }
                reopenOrClose(player, holder);
            }

            case SELECT_COLOR -> {
                String format = action.value();
                if (format == null || !Text.isValid(format)) {
                    player.sendMessage(config.msg("invalid-format"));
                    return;
                }
                if (plugin.getNameManager().setCustomName(player, format, false)) {
                    player.sendMessage(config.msg("name-changed",
                            Text.placeholder("name", Text.parse(format))));
                }
                reopenOrClose(player, holder);
            }

            default -> {
            }
        }
    }

    private @Nullable Consumer<NameChangeResult> createInputFollowUp(Player player,
                                                                     @Nullable Consumer<Player> backCallback) {
        if (backCallback != null) {
            return result -> {
                if (player.isOnline()) {
                    backCallback.accept(player);
                }
            };
        }
        return null;
    }

    /** Startet die Chat-Eingabe für den Namen (auch direkt von der API nutzbar). */
    public void startNameInput(Player player, @Nullable Consumer<NameChangeResult> callback) {
        if (!player.hasPermission("customname.use") && !player.hasPermission("customname.admin")) {
            NameChangeResult res = NameChangeResult.failure(
                    NameChangeResult.Status.NO_PERMISSION, config.msg("no-permission"));
            player.sendMessage(res.message());
            if (callback != null) {
                callback.accept(res);
            }
            return;
        }
        player.closeInventory();
        awaitingInput.put(player.getUniqueId(), new PendingInput(InputType.NAME, callback));
        player.sendMessage(config.msg("enter-minimessage"));
        player.sendMessage(config.msgRaw("enter-minimessage-example"));
        player.sendMessage(config.msgRaw("input-cancel-hint"));
    }

    /** Startet die Chat-Eingabe für das Prefix (auch direkt von der API nutzbar). */
    public void startPrefixInput(Player player, @Nullable Consumer<NameChangeResult> callback) {
        if (!plugin.getConfig().getBoolean("prefix.enabled", true)) {
            NameChangeResult res = NameChangeResult.failure(
                    NameChangeResult.Status.FEATURE_DISABLED, config.msg("prefix-disabled"));
            player.sendMessage(res.message());
            if (callback != null) {
                callback.accept(res);
            }
            return;
        }
        if (!player.hasPermission("customname.prefix.use")
                && !player.hasPermission("customname.admin")) {
            NameChangeResult res = NameChangeResult.failure(
                    NameChangeResult.Status.NO_PERMISSION, config.msg("no-permission-prefix"));
            player.sendMessage(res.message());
            if (callback != null) {
                callback.accept(res);
            }
            return;
        }
        player.closeInventory();
        awaitingInput.put(player.getUniqueId(), new PendingInput(InputType.PREFIX, callback));
        player.sendMessage(config.msg("enter-prefix"));
        player.sendMessage(config.msgRaw("enter-prefix-example"));
        player.sendMessage(config.msgRaw("input-cancel-hint"));
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof CustomNameHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        awaitingInput.remove(event.getPlayer().getUniqueId());
    }

    private void reopenOrClose(Player player, CustomNameHolder holder) {
        Consumer<Player> externalReturn = holder.getExternalReturnCallback();
        if (plugin.getConfig().getBoolean("gui.close-after-action", true)) {
            if (externalReturn != null) {
                SchedulerUtil.runForPlayerLater(plugin, player,
                        () -> externalReturn.accept(player), 1L);
            } else {
                player.closeInventory();
            }
        } else {
            SchedulerUtil.runForPlayerLater(plugin, player,
                    () -> new CustomNameGUI(plugin, player, externalReturn).open(), 1L);
        }
    }

    // ===== Chat-Eingabe =====
    public boolean isAwaitingInput(UUID uuid) {
        return awaitingInput.containsKey(uuid);
    }

    public @Nullable InputType getInputType(UUID uuid) {
        PendingInput pending = awaitingInput.get(uuid);
        return pending == null ? null : pending.type();
    }

    public @Nullable PendingInput pollPendingInput(UUID uuid) {
        return awaitingInput.remove(uuid);
    }

    public void clearInput(UUID uuid) {
        awaitingInput.remove(uuid);
    }

    public void setInput(UUID uuid, InputType type) {
        setInput(uuid, type, null);
    }

    public void setInput(UUID uuid, InputType type, @Nullable Consumer<NameChangeResult> callback) {
        if (type == null) {
            awaitingInput.remove(uuid);
        } else {
            awaitingInput.put(uuid, new PendingInput(type, callback));
        }
    }
}
