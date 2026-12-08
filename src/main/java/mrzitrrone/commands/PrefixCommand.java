package mrzitrrone.commands;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.NameChangeResult;
import mrzitrrone.manager.ConfigManager;
import mrzitrrone.manager.PrefixManager;
import mrzitrrone.util.ColorInputUtil;
import mrzitrrone.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * /prefix &lt;MiniMessage&gt;
 *
 * <p>Ähnliches Prinzip wie {@code /customname <MiniMessage>}, jedoch komplett
 * eigenständig per Befehl (nicht im {@code /customname}-GUI) und ohne Tab-Complete.</p>
 */
public class PrefixCommand implements CommandExecutor, TabCompleter {

    private final CustomNamePlugin plugin;

    public PrefixCommand(CustomNamePlugin plugin) {
        this.plugin = plugin;
    }

    private PrefixManager prefixManager() {
        return plugin.getPrefixManager();
    }

    private ConfigManager config() {
        return plugin.getConfigManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!plugin.getConfig().getBoolean("prefix.enabled", true)) {
            sender.sendMessage(config().msg("prefix-disabled"));
            return true;
        }

        // ===== /prefix reload =====
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("customname.admin")) {
                sender.sendMessage(config().msg("no-permission"));
                return true;
            }
            config().reloadConfigs();
            prefixManager().load();
            Bukkit.getOnlinePlayers().forEach(p -> plugin.getNameManager().updatePlayerDisplayName(p));
            sender.sendMessage(config().msg("reload-success"));
            return true;
        }

        // ===== /prefix set <spieler> <prefix...> =====
        if (args.length >= 3 && args[0].equalsIgnoreCase("set")) {
            if (!sender.hasPermission("customname.prefix.others") && !sender.hasPermission("customname.admin")) {
                sender.sendMessage(config().msg("no-permission"));
                return true;
            }
            OfflinePlayer target = resolve(args[1]);
            if (target == null) {
                sender.sendMessage(config().msg("player-not-found", Text.placeholder("player", args[1])));
                return true;
            }
            String raw = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            NameChangeResult res = prefixManager().validateAndSetPrefixForUuid(target.getUniqueId(), raw);
            if (!res.isSuccess()) {
                if (res.message() != null) {
                    sender.sendMessage(res.message());
                }
                return true;
            }
            sender.sendMessage(config().msg("prefix-changed-other",
                    Text.placeholder("player", target.getName() == null ? args[1] : target.getName()),
                    Text.placeholder("prefix", res.formattedValue() != null ? res.formattedValue() : Text.parse(raw))));
            return true;
        }

        // ===== /prefix reset [spieler] =====
        if (args.length >= 1 && (args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("remove"))) {
            if (args.length >= 2) {
                if (!sender.hasPermission("customname.prefix.others") && !sender.hasPermission("customname.admin")) {
                    sender.sendMessage(config().msg("no-permission"));
                    return true;
                }
                OfflinePlayer target = resolve(args[1]);
                if (target == null) {
                    sender.sendMessage(config().msg("player-not-found", Text.placeholder("player", args[1])));
                    return true;
                }
                if (prefixManager().removePrefix(target.getUniqueId())) {
                    sender.sendMessage(config().msg("prefix-reset-other",
                            Text.placeholder("player", target.getName() == null ? args[1] : target.getName())));
                }
                return true;
            }

            if (!(sender instanceof Player player)) {
                sender.sendMessage(config().msg("players-only"));
                return true;
            }
            if (prefixManager().removePrefix(player.getUniqueId())) {
                player.sendMessage(config().msg("prefix-reset"));
            }
            return true;
        }

        // ===== Ab hier nur Spieler =====
        if (!(sender instanceof Player player)) {
            sender.sendMessage(config().msg("players-only"));
            return true;
        }

        if (!player.hasPermission("customname.prefix.use") && !player.hasPermission("customname.admin")) {
            ColorInputUtil.playVillagerNo(player);
            player.sendMessage(config().msg("no-permission-prefix"));
            return true;
        }

        // ===== /prefix (ohne Argumente -> zeigt Hilfe, da /prefix nicht mehr im GUI ist) =====
        if (args.length == 0) {
            player.sendMessage(config().msg("prefix-usage"));
            player.sendMessage(config().msgRaw("enter-prefix-example"));
            return true;
        }

        // ===== /prefix <MiniMessage> =====
        String raw = String.join(" ", args);
        NameChangeResult res = prefixManager().validateAndSetPrefix(player, raw, true);
        if (!res.isSuccess()) {
            ColorInputUtil.playVillagerNo(player);
        }
        if (res.message() != null) {
            player.sendMessage(res.message());
        }
        return true;
    }

    private OfflinePlayer resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
        return offline.hasPlayedBefore() ? offline : null;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        // Absichtlich KEIN Tab-Complete!
        return Collections.emptyList();
    }
}
