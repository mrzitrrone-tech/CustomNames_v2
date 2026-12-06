package mrzitrrone.commands;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.NameChangeResult;
import mrzitrrone.gui.CustomNameGUI;
import mrzitrrone.manager.ConfigManager;
import mrzitrrone.manager.NameManager;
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class CustomNameCommand implements CommandExecutor, TabCompleter {

    private final CustomNamePlugin plugin;

    public CustomNameCommand(CustomNamePlugin plugin) {
        this.plugin = plugin;
    }

    private NameManager nameManager() {
        return plugin.getNameManager();
    }

    private ConfigManager config() {
        return plugin.getConfigManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("customname.admin")) {
                sender.sendMessage(config().msg("no-permission"));
                return true;
            }
            config().reloadConfigs();
            plugin.getPrefixManager().load();
            Bukkit.getOnlinePlayers().forEach(p -> nameManager().updatePlayerDisplayName(p));
            sender.sendMessage(config().msg("reload-success"));
            return true;
        }

        // ===== /customname set <spieler> <name...> =====
        if (args.length >= 3 && args[0].equalsIgnoreCase("set")) {
            if (!sender.hasPermission("customname.others") && !sender.hasPermission("customname.admin")) {
                sender.sendMessage(config().msg("no-permission"));
                return true;
            }
            OfflinePlayer target = resolve(args[1]);
            if (target == null) {
                sender.sendMessage(config().msg("player-not-found", Text.placeholder("player", args[1])));
                return true;
            }
            String raw = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            if (!Text.isValid(raw) || Text.plain(raw).isEmpty()) {
                sender.sendMessage(config().msg("invalid-format"));
                return true;
            }
            String targetName = target.getName() == null ? args[1] : target.getName();
            boolean isNick = nameManager().isNickname(targetName, raw);
            if (nameManager().setCustomName(target.getUniqueId(), Text.toMiniMessage(raw), isNick)) {
                sender.sendMessage(config().msg("name-changed-other",
                        Text.placeholder("player", targetName),
                        Text.placeholder("name", Text.parse(raw))));
            }
            return true;
        }

        // ===== /customname reset <spieler> =====
        if (args.length >= 2 && (args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("remove"))) {
            if (!sender.hasPermission("customname.others") && !sender.hasPermission("customname.admin")) {
                sender.sendMessage(config().msg("no-permission"));
                return true;
            }
            OfflinePlayer target = resolve(args[1]);
            if (target == null) {
                sender.sendMessage(config().msg("player-not-found", Text.placeholder("player", args[1])));
                return true;
            }
            String targetName = target.getName() == null ? args[1] : target.getName();
            if (nameManager().removeCustomName(target.getUniqueId())) {
                sender.sendMessage(config().msg("name-reset-other",
                        Text.placeholder("player", targetName)));
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(config().msg("players-only"));
            return true;
        }

        if (!player.hasPermission("customname.use") && !player.hasPermission("customname.admin")) {
            player.sendMessage(config().msg("no-permission"));
            return true;
        }

        if (args.length == 0) {
            new CustomNameGUI(plugin, player).open();
            return true;
        }

        if (args[0].equalsIgnoreCase("reset")) {
            if (nameManager().removeCustomName(player)) {
                player.sendMessage(config().msg("name-reset"));
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("gui") || args[0].equalsIgnoreCase("menu")) {
            new CustomNameGUI(plugin, player).open();
            return true;
        }

        String fullMessage = String.join(" ", args);
        NameChangeResult result = nameManager().validateAndSetName(player, fullMessage, true);
        if (result.message() != null) {
            player.sendMessage(result.message());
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
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("reset");
            completions.add("gui");
            if (sender.hasPermission("customname.others") || sender.hasPermission("customname.admin")) {
                completions.add("set");
            }
            if (sender.hasPermission("customname.admin")) {
                completions.add("reload");
            }
            if (sender instanceof Player player) {
                completions.add("<gradient:#7688FF:#9584FF>" + player.getName() + "</gradient>");
                completions.add("<rainbow>" + player.getName() + "</rainbow>");
            }

            return filter(completions, args[0]);
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("reset"))
                && (sender.hasPermission("customname.others") || sender.hasPermission("customname.admin"))) {
            Bukkit.getOnlinePlayers().forEach(p -> completions.add(p.getName()));
            return filter(completions, args[1]);
        }

        return completions;
    }

    private List<String> filter(List<String> input, String start) {
        String lower = start.toLowerCase(Locale.ROOT);
        List<String> filtered = new ArrayList<>();
        for (String s : input) {
            if (s.toLowerCase(Locale.ROOT).startsWith(lower)) {
                filtered.add(s);
            }
        }
        return filtered;
    }
}
