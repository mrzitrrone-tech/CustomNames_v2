package mrzitrrone.placeholder;

import mrzitrrone.CustomNamePlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CustomNamePlaceholder extends PlaceholderExpansion {

    private final CustomNamePlugin plugin;

    public CustomNamePlaceholder(CustomNamePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "customname";
    }

    @Override
    public @NotNull String getAuthor() {
        return "MrZitrrone";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String identifier) {
        if (player == null) return "";

        if (identifier.equals("name")) {
            return plugin.getNameManager().getDisplayName(player);
        }

        if (identifier.equals("raw")) {
            return plugin.getNameManager().getResolvedCustomName(player);
        }

        if (identifier.equals("nick")) {
            return plugin.getNameManager().getVisiblePlainName(player);
        }

        if (identifier.equals("nameonly")) {
            return plugin.getNameManager().getNameOnly(player);
        }

        if (identifier.equals("prefix")) {
            return mrzitrrone.util.Text.legacy(
                    plugin.getPrefixManager().getPrefixComponent(player.getUniqueId()));
        }

        if (identifier.equals("prefix_raw")) {
            String prefix = plugin.getPrefixManager().getRawPrefix(player.getUniqueId());
            return prefix != null ? prefix : "";
        }

        if (identifier.equals("hasprefix")) {
            return plugin.getPrefixManager().hasPrefix(player.getUniqueId()) ? "true" : "false";
        }

        if (identifier.equals("isnick")) {
            return plugin.getNameManager().isNicked(player.getUniqueId()) ? "true" : "false";
        }

        return null;
    }
}