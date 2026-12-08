package mrzitrrone.commands;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.NameChangeResult;
import mrzitrrone.manager.ConfigManager;
import mrzitrrone.manager.NameManager;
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

import java.util.Collections;
import java.util.List;

/**
 * Eigenes {@code /nick <Name>} System (benötigt {@code customname.nick}):
 * <ul>
 *   <li>Erlaubt KEINE Farbcodes oder MiniMessage-Tags in der Eingabe.</li>
 *   <li>Übernimmt automatisch die bereits über {@code /customname} gesetzten Farben/Gradients!</li>
 *   <li>Beispiel: {@code /customname <gradient:#EE2466:#CFB1B9>MrZitrrone</gradient>}
 *       und danach {@code /nick Zitrone} -&gt; {@code Zitrone} hat exakt denselben Gradient!</li>
 * </ul>
 */
public class NickCommand implements CommandExecutor, TabCompleter {

    private final CustomNamePlugin plugin;

    public NickCommand(CustomNamePlugin plugin) {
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

        if (!plugin.getConfig().getBoolean("nick.enabled", true)) {
            sender.sendMessage(config().msg("nick-disabled"));
            return true;
        }

        // ===== /nick set <spieler> <nick> (Admin / Others) =====
        if (args.length >= 3 && args[0].equalsIgnoreCase("set")) {
            if (!sender.hasPermission("customname.nick.others") && !sender.hasPermission("customname.admin")) {
                sender.sendMessage(config().msg("no-permission"));
                return true;
            }
            OfflinePlayer target = resolve(args[1]);
            if (target == null) {
                sender.sendMessage(config().msg("player-not-found", Text.placeholder("player", args[1])));
                return true;
            }
            String rawNick = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)).trim();
            if (Text.containsFormattingCodes(rawNick) || rawNick.contains(" ")) {
                sender.sendMessage(config().msg("nick-no-colors"));
                return true;
            }
            String targetName = target.getName() == null ? args[1] : target.getName();
            if (nameManager().setNickname(target.getUniqueId(), rawNick)) {
                sender.sendMessage(config().msg("nick-changed-other",
                        Text.placeholder("player", targetName),
                        Text.placeholder("name", rawNick)));
            }
            return true;
        }

        // ===== /nick reset [spieler] | /unnick =====
        boolean isUnnickAlias = label.equalsIgnoreCase("unnick");
        if (isUnnickAlias || (args.length >= 1
                && (args[0].equalsIgnoreCase("reset")
                || args[0].equalsIgnoreCase("off")
                || args[0].equalsIgnoreCase("remove")
                || args[0].equalsIgnoreCase("unnick")))) {

            int targetIndex = isUnnickAlias ? 0 : 1;
            if (args.length > targetIndex) {
                if (!sender.hasPermission("customname.nick.others") && !sender.hasPermission("customname.admin")) {
                    sender.sendMessage(config().msg("no-permission"));
                    return true;
                }
                OfflinePlayer target = resolve(args[targetIndex]);
                if (target == null) {
                    sender.sendMessage(config().msg("player-not-found", Text.placeholder("player", args[targetIndex])));
                    return true;
                }
                String targetName = target.getName() == null ? args[targetIndex] : target.getName();
                if (nameManager().removeNickname(target.getUniqueId())) {
                    sender.sendMessage(config().msg("nick-reset-other",
                            Text.placeholder("player", targetName)));
                }
                return true;
            }

            if (!(sender instanceof Player player)) {
                sender.sendMessage(config().msg("players-only"));
                return true;
            }
            if (!player.hasPermission("customname.nick") && !player.hasPermission("customname.admin")) {
                ColorInputUtil.playVillagerNo(player);
                player.sendMessage(config().msg("no-permission-nick"));
                return true;
            }
            if (nameManager().removeNickname(player)) {
                player.sendMessage(config().msg("nick-reset"));
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(config().msg("players-only"));
            return true;
        }

        if (!player.hasPermission("customname.nick") && !player.hasPermission("customname.admin")) {
            ColorInputUtil.playVillagerNo(player);
            player.sendMessage(config().msg("no-permission-nick"));
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(config().msg("nick-usage"));
            return true;
        }

        String rawNick = String.join(" ", args);
        NameChangeResult result = nameManager().validateAndSetNickname(player, rawNick, true);
        if (!result.isSuccess()) {
            ColorInputUtil.playVillagerNo(player);
        }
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
        return Collections.emptyList();
    }
}
