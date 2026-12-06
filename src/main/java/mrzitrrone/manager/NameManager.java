package mrzitrrone.manager;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.NameChangeResult;
import mrzitrrone.api.event.CustomNameChangeEvent;
import mrzitrrone.api.event.CustomNameResetEvent;
import mrzitrrone.util.SchedulerUtil;
import mrzitrrone.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class NameManager {

    private final CustomNamePlugin plugin;
    private final Map<UUID, String> customNames = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> isNicked = new ConcurrentHashMap<>();

    public NameManager(CustomNamePlugin plugin) {
        this.plugin = plugin;
    }

    public void loadNames() {
        customNames.clear();
        isNicked.clear();

        for (String key : plugin.getNamesConfig().getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                String customName = plugin.getNamesConfig().getString(key + ".name");
                boolean nicked = plugin.getNamesConfig().getBoolean(key + ".nicked", false);
                if (customName != null) {
                    customNames.put(uuid, customName);
                    isNicked.put(uuid, nicked);
                }
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Ungültige UUID in names.yml: " + key);
            }
        }
    }

    public void saveNames() {
        syncToConfig();
        SchedulerUtil.runAsync(plugin, plugin::saveNamesConfig);
    }

    public void saveNamesSync() {
        syncToConfig();
        plugin.saveNamesConfig();
    }

    private void syncToConfig() {
        for (String key : plugin.getNamesConfig().getKeys(false)) {
            if (!customNames.containsKey(tryParseUuid(key))) {
                plugin.getNamesConfig().set(key, null);
            }
        }
        for (Map.Entry<UUID, String> entry : customNames.entrySet()) {
            String path = entry.getKey().toString();
            plugin.getNamesConfig().set(path + ".name", entry.getValue());
            plugin.getNamesConfig().set(path + ".nicked", isNicked.getOrDefault(entry.getKey(), false));
        }
    }

    private UUID tryParseUuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * Validiert und ändert den Namen eines Online-Spielers inkl. Permissions,
     * Maximallänge, Wortfilter und Bukkit-Event.
     */
    public NameChangeResult validateAndSetName(Player player, String input, boolean checkPermissions) {
        ConfigManager config = plugin.getConfigManager();

        if (checkPermissions
                && !player.hasPermission("customname.use")
                && !player.hasPermission("customname.admin")) {
            return NameChangeResult.failure(NameChangeResult.Status.NO_PERMISSION,
                    config.msg("no-permission"));
        }

        if (input == null || input.isBlank() || !Text.isValid(input)) {
            return NameChangeResult.failure(NameChangeResult.Status.INVALID_FORMAT,
                    config.msg("invalid-format"));
        }

        boolean nick = isNickname(player.getName(), input);
        if (checkPermissions && nick
                && !player.hasPermission("customname.nick")
                && !player.hasPermission("customname.admin")) {
            return NameChangeResult.failure(NameChangeResult.Status.NO_PERMISSION,
                    config.msg("no-permission-nick"));
        }

        String plainText = Text.plain(input);
        int max = plugin.getConfig().getInt("name.max-length", 32);
        if (plainText.isEmpty()) {
            return NameChangeResult.failure(NameChangeResult.Status.INVALID_FORMAT,
                    config.msg("invalid-format"));
        }
        if (plainText.length() > max) {
            return NameChangeResult.failure(NameChangeResult.Status.TOO_LONG,
                    config.msg("name-too-long", Text.placeholder("max", String.valueOf(max))));
        }

        List<String> blocked = plugin.getConfig().getStringList("name.blocked-words");
        if (!blocked.isEmpty()) {
            String lower = plainText.toLowerCase(Locale.ROOT);
            for (String word : blocked) {
                if (!word.isEmpty() && lower.contains(word.toLowerCase(Locale.ROOT))) {
                    Component msg = config.hasMessage("name-blocked")
                            ? config.msg("name-blocked")
                            : config.msg("prefix-blocked");
                    return NameChangeResult.failure(NameChangeResult.Status.BLOCKED_WORD, msg);
                }
            }
        }

        String normalized = Text.toMiniMessage(input);
        if (!setCustomName(player, normalized, nick)) {
            Component msg = config.hasMessage("change-cancelled")
                    ? config.msg("change-cancelled")
                    : config.msg("chat-cancelled");
            return NameChangeResult.failure(NameChangeResult.Status.CANCELLED, msg);
        }

        String finalRaw = customNames.getOrDefault(player.getUniqueId(), normalized);
        Component parsed = Text.parse(finalRaw);
        Component message = config.msg("name-changed", Text.placeholder("name", parsed));
        return NameChangeResult.success(finalRaw, parsed, message);
    }

    public boolean isNickname(String realName, String miniMessage) {
        String plainText = Text.plain(miniMessage).toLowerCase(Locale.ROOT).trim();
        return !plainText.equals(realName.toLowerCase(Locale.ROOT));
    }

    public boolean setCustomName(Player player, String miniMessageFormat, boolean isNick) {
        return setCustomName(player.getUniqueId(), player, miniMessageFormat, isNick);
    }

    public boolean setCustomName(UUID uuid, String miniMessageFormat, boolean isNick) {
        return setCustomName(uuid, Bukkit.getPlayer(uuid), miniMessageFormat, isNick);
    }

    private boolean setCustomName(UUID uuid, Player onlinePlayer, String miniMessageFormat, boolean isNick) {
        String oldRaw = customNames.get(uuid);
        CustomNameChangeEvent event = new CustomNameChangeEvent(
                uuid, onlinePlayer, oldRaw, miniMessageFormat, isNick);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        customNames.put(uuid, event.getNewRawName());
        isNicked.put(uuid, event.isNick());

        if (onlinePlayer != null && onlinePlayer.isOnline()) {
            SchedulerUtil.runForPlayer(plugin, onlinePlayer, () -> updatePlayerDisplayName(onlinePlayer));
        }
        saveNames();
        return true;
    }

    public boolean removeCustomName(Player player) {
        return removeCustomName(player.getUniqueId(), player);
    }

    public boolean removeCustomName(UUID uuid) {
        return removeCustomName(uuid, Bukkit.getPlayer(uuid));
    }

    private boolean removeCustomName(UUID uuid, Player onlinePlayer) {
        String oldRaw = customNames.get(uuid);
        CustomNameResetEvent event = new CustomNameResetEvent(uuid, onlinePlayer, oldRaw);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        customNames.remove(uuid);
        isNicked.remove(uuid);

        plugin.getNamesConfig().set(uuid.toString(), null);
        SchedulerUtil.runAsync(plugin, plugin::saveNamesConfig);

        if (onlinePlayer != null && onlinePlayer.isOnline()) {
            SchedulerUtil.runForPlayer(plugin, onlinePlayer, () -> updatePlayerDisplayName(onlinePlayer));
        }
        return true;
    }

    /**
     * Baut den kompletten Anzeigenamen: Prefix + (Nick-Prefix) + Name.
     */
    public Component buildDisplayName(Player player) {
        Component nameComponent = getNameOnlyComponent(player);

        if (isNicked.getOrDefault(player.getUniqueId(), false)
                && !player.hasPermission("customname.bypass.prefix")) {
            String nickPrefix = plugin.getConfig().getString("nick-prefix", "~");
            if (nickPrefix != null && !nickPrefix.isEmpty()) {
                nameComponent = Text.parse(nickPrefix).append(nameComponent);
            }
        }

        if (plugin.getConfig().getBoolean("prefix.enabled", true)
                && plugin.getPrefixManager() != null) {
            Component prefix = plugin.getPrefixManager().getPrefixComponent(player.getUniqueId());
            if (!Text.plain(prefix).isEmpty()) {
                nameComponent = prefix.append(nameComponent);
            }
        }

        return nameComponent;
    }

    /**
     * Baut nur den Namensteil (ohne Prefix / Nick-Prefix) als Component.
     */
    public Component getNameOnlyComponent(Player player) {
        String customName = customNames.get(player.getUniqueId());
        if (customName == null) {
            return Component.text(player.getName());
        }
        try {
            return Text.parse(customName);
        } catch (Exception e) {
            plugin.getLogger().warning("Ungültiger CustomName für " + player.getName() + ": " + customName);
            return Component.text(player.getName());
        }
    }

    public void updatePlayerDisplayName(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        try {
            Component display = buildDisplayName(player);
            player.displayName(display);
            if (plugin.getConfig().getBoolean("update-tablist", true)) {
                player.playerListName(display);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Fehler beim Setzen des Anzeigenamens für " + player.getName()
                    + ": " + e.getMessage());
        }
    }

    public String getCustomName(UUID uuid) {
        return customNames.get(uuid);
    }

    public boolean hasCustomName(UUID uuid) {
        return customNames.containsKey(uuid);
    }

    public boolean isNicked(UUID uuid) {
        return isNicked.getOrDefault(uuid, false);
    }

    /** Anzeigename in Legacy-Form (z.B. für PlaceholderAPI). */
    public String getDisplayName(Player player) {
        try {
            return Text.legacy(buildDisplayName(player));
        } catch (Exception e) {
            return player.getName();
        }
    }

    /** Nur der Name (ohne Prefix) in Legacy-Form. */
    public String getNameOnly(Player player) {
        return Text.legacy(getNameOnlyComponent(player));
    }

    public String stripMiniMessage(String text) {
        return Text.plain(text);
    }
}
