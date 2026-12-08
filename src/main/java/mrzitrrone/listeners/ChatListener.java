package mrzitrrone.listeners;

import io.papermc.paper.event.player.AsyncChatEvent;
import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.NameChangeResult;
import mrzitrrone.util.SchedulerUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.function.Consumer;

public class ChatListener implements Listener {

    private final CustomNamePlugin plugin;
    private final GUIListener guiListener;

    public ChatListener(CustomNamePlugin plugin, GUIListener guiListener) {
        this.plugin = plugin;
        this.guiListener = guiListener;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        GUIListener.PendingInput pending = guiListener.pollPendingInput(player.getUniqueId());
        if (pending == null) {
            return;
        }

        event.setCancelled(true);

        String message = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Consumer<NameChangeResult> callback = pending.callback();

        if (message.equalsIgnoreCase("cancel") || message.equalsIgnoreCase("abbrechen")) {
            Component cancelledMsg = plugin.getConfigManager().msg("chat-cancelled");
            player.sendMessage(cancelledMsg);
            if (callback != null) {
                NameChangeResult result = NameChangeResult.failure(
                        NameChangeResult.Status.CANCELLED, cancelledMsg);
                SchedulerUtil.runForPlayer(plugin, player, () -> callback.accept(result));
            }
            return;
        }

        // Chat ist async – Ausführung Folia-sicher im Kontext des Spielers
        SchedulerUtil.runForPlayer(plugin, player, () -> {
            NameChangeResult result;
            switch (pending.type()) {
                case PREFIX -> {
                    if (message.equalsIgnoreCase("reset") || message.equalsIgnoreCase("remove")) {
                        if (plugin.getPrefixManager().removePrefix(player.getUniqueId())) {
                            Component msg = plugin.getConfigManager().msg("prefix-reset");
                            player.sendMessage(msg);
                            result = NameChangeResult.success(null, Component.empty(), msg);
                        } else {
                            Component msg = plugin.getConfigManager().msg("chat-cancelled");
                            result = NameChangeResult.failure(NameChangeResult.Status.CANCELLED, msg);
                        }
                    } else {
                        result = plugin.getPrefixManager().validateAndSetPrefix(player, message, true);
                        if (result.message() != null) {
                            player.sendMessage(result.message());
                        }
                    }
                }
                case NICK -> {
                    if (message.equalsIgnoreCase("reset") || message.equalsIgnoreCase("unnick")) {
                        if (plugin.getNameManager().removeNickname(player)) {
                            Component msg = plugin.getConfigManager().msg("nick-reset");
                            player.sendMessage(msg);
                            result = NameChangeResult.success(null,
                                    plugin.getNameManager().getNameOnlyComponent(player), msg);
                        } else {
                            Component msg = plugin.getConfigManager().msg("chat-cancelled");
                            result = NameChangeResult.failure(NameChangeResult.Status.CANCELLED, msg);
                        }
                    } else {
                        result = plugin.getNameManager().validateAndSetNickname(player, message, true);
                        if (result.message() != null) {
                            player.sendMessage(result.message());
                        }
                    }
                }
                default -> {
                    if (message.equalsIgnoreCase("reset")) {
                        if (plugin.getNameManager().removeCustomName(player)) {
                            Component msg = plugin.getConfigManager().msg("name-reset");
                            player.sendMessage(msg);
                            result = NameChangeResult.success(null,
                                    plugin.getNameManager().getNameOnlyComponent(player), msg);
                        } else {
                            Component msg = plugin.getConfigManager().msg("chat-cancelled");
                            result = NameChangeResult.failure(NameChangeResult.Status.CANCELLED, msg);
                        }
                    } else {
                        result = plugin.getNameManager().validateAndSetName(player, message, true);
                        if (result.message() != null) {
                            player.sendMessage(result.message());
                        }
                    }
                }
            }

            if (callback != null) {
                callback.accept(result);
            }
        });
    }
}
