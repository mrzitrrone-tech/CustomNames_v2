package mrzitrrone.manager;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.NameChangeResult;
import mrzitrrone.api.event.CustomNameChangeEvent;
import mrzitrrone.api.event.CustomNameResetEvent;
import mrzitrrone.api.event.CustomNickChangeEvent;
import mrzitrrone.util.ColorInputUtil;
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

/**
 * Verwaltet Namens-Farben/Styles (/customname) sowie das separate Nick-System (/nick).
 *
 * <p>Wichtiges Prinzip:
 * {@code customFormats} speichert ein MiniMessage-Template mit {@code <player>}
 * (z.B. {@code <gradient:#EE2466:#CFB1B9><player></gradient>}).
 * Wenn der Spieler anschließend {@code /nick Zitrone} ausführt, wird automatisch
 * {@code Zitrone} in genau diesen Farbverlauf eingesetzt!</p>
 */
public class NameManager {

    private final CustomNamePlugin plugin;
    /** MiniMessage-Format-Template (mit {@code <player>}). */
    private final Map<UUID, String> customFormats = new ConcurrentHashMap<>();
    /** Reiner Klartext-Nickname aus /nick (ohne Farbcodes). */
    private final Map<UUID, String> nicknames = new ConcurrentHashMap<>();
    /** Gespeicherte 1. und 2. Gradient-Farbe (#RRGGBB) für das Gradient-GUI. */
    private final Map<UUID, String> gradientColor1 = new ConcurrentHashMap<>();
    private final Map<UUID, String> gradientColor2 = new ConcurrentHashMap<>();

    public NameManager(CustomNamePlugin plugin) {
        this.plugin = plugin;
    }

    public void loadNames() {
        customFormats.clear();
        nicknames.clear();
        gradientColor1.clear();
        gradientColor2.clear();

        for (String key : plugin.getNamesConfig().getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                String format = plugin.getNamesConfig().getString(key + ".format");
                if (format == null) {
                    // Rückwärtskompatibilität zu alter names.yml ("name")
                    format = plugin.getNamesConfig().getString(key + ".name");
                }
                String nick = plugin.getNamesConfig().getString(key + ".nick");
                String c1 = plugin.getNamesConfig().getString(key + ".gradient.color1");
                String c2 = plugin.getNamesConfig().getString(key + ".gradient.color2");

                if (format != null && !format.isEmpty()) {
                    customFormats.put(uuid, format);
                }
                if (nick != null && !nick.isBlank()) {
                    nicknames.put(uuid, nick);
                }
                if (ColorInputUtil.isValidHexColor(c1)) {
                    gradientColor1.put(uuid, ColorInputUtil.normalizeHexColor(c1));
                }
                if (ColorInputUtil.isValidHexColor(c2)) {
                    gradientColor2.put(uuid, ColorInputUtil.normalizeHexColor(c2));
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
            plugin.getNamesConfig().set(key, null);
        }

        // Alle bekannten Spieler-UUIDs zusammenführen
        java.util.Set<UUID> allUuids = new java.util.HashSet<>();
        allUuids.addAll(customFormats.keySet());
        allUuids.addAll(nicknames.keySet());
        allUuids.addAll(gradientColor1.keySet());
        allUuids.addAll(gradientColor2.keySet());

        for (UUID uuid : allUuids) {
            String path = uuid.toString();
            String format = customFormats.get(uuid);
            String nick = nicknames.get(uuid);
            String c1 = gradientColor1.get(uuid);
            String c2 = gradientColor2.get(uuid);

            if (format != null) {
                plugin.getNamesConfig().set(path + ".format", format);
                plugin.getNamesConfig().set(path + ".name", format);
            }
            if (nick != null) {
                plugin.getNamesConfig().set(path + ".nick", nick);
                plugin.getNamesConfig().set(path + ".nicked", true);
            } else {
                plugin.getNamesConfig().set(path + ".nicked", false);
            }
            if (c1 != null) {
                plugin.getNamesConfig().set(path + ".gradient.color1", c1);
            }
            if (c2 != null) {
                plugin.getNamesConfig().set(path + ".gradient.color2", c2);
            }
        }
    }

    // ==================================================================
    //  SICHTBARER KLARTEXT-NAME (Echter Name vs. /nick)
    // ==================================================================

    /**
     * Liefert den aktuellen sichtbaren Klartext-Namen des Spielers:
     * seinen {@code /nick}, falls gesetzt, sonst {@code player.getName()}.
     */
    public String getVisiblePlainName(Player player) {
        String nick = nicknames.get(player.getUniqueId());
        return (nick != null && !nick.isBlank()) ? nick : player.getName();
    }

    public String getNickname(UUID uuid) {
        return nicknames.get(uuid);
    }

    public boolean isNicked(UUID uuid) {
        String nick = nicknames.get(uuid);
        return nick != null && !nick.isBlank();
    }

    // ==================================================================
    //  /customname – NUR FARBE / MINIMESSAGE FORMAT (KEIN NICK!)
    // ==================================================================

    /**
     * Validiert und setzt das Namens-Format über {@code /customname <MiniMessage>} oder die API.
     *
     * <p>Wichtig: {@code /customname} ist KEIN Nick-Plugin! Der Klartext im angegebenen
     * MiniMessage-String muss entweder {@code <player>}, dem echten Spielernamen
     * (z.B. {@code <gradient:#EE2466:#CFB1B9>MrZitrrone</gradient>}) oder dem aktuell
     * aktiven {@code /nick} entsprechen.</p>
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

        String realName = player.getName();
        String activeNick = nicknames.get(player.getUniqueId());

        // Prüfen, ob <player> genutzt wurde oder der eigene Name / aktuelle Nick im Text steht
        String normalizedInput = Text.toMiniMessage(input);
        String testWithRealName = normalizedInput
                .replace("%player%", realName)
                .replace("<player>", realName);

        String plain = Text.plain(testWithRealName).trim();
        if (plain.isEmpty()) {
            return NameChangeResult.failure(NameChangeResult.Status.INVALID_FORMAT,
                    config.msg("invalid-format"));
        }

        boolean matchesReal = plain.equalsIgnoreCase(realName);
        boolean matchesNick = activeNick != null && plain.equalsIgnoreCase(activeNick);

        if (!matchesReal && !matchesNick) {
            return NameChangeResult.failure(NameChangeResult.Status.NAME_MISMATCH,
                    config.msg("customname-not-nick", Text.placeholder("player", realName)));
        }

        // Template mit <player> erzeugen, damit ein späteres /nick automatisch mitgefärbt wird!
        String matchedTarget = matchesReal ? realName : activeNick;
        String template = Text.toPlayerTemplate(normalizedInput, matchedTarget);

        if (!setCustomName(player, template, isNicked(player.getUniqueId()))) {
            Component msg = config.hasMessage("change-cancelled")
                    ? config.msg("change-cancelled")
                    : config.msg("chat-cancelled");
            return NameChangeResult.failure(NameChangeResult.Status.CANCELLED, msg);
        }

        Component rendered = getNameOnlyComponent(player);
        Component message = config.msg("name-changed", Text.placeholder("name", rendered));
        return NameChangeResult.success(customFormats.get(player.getUniqueId()), rendered, message);
    }

    public boolean isNickname(String realName, String miniMessage) {
        String resolved = miniMessage
                .replace("%player%", realName)
                .replace("<player>", realName);
        String plainText = Text.plain(resolved).toLowerCase(Locale.ROOT).trim();
        return !plainText.equals(realName.toLowerCase(Locale.ROOT));
    }

    public boolean setCustomName(Player player, String miniMessageFormat, boolean isNick) {
        String template = Text.toPlayerTemplate(miniMessageFormat, player.getName());
        String activeNick = nicknames.get(player.getUniqueId());
        if (activeNick != null && !template.contains("<player>")) {
            template = Text.toPlayerTemplate(template, activeNick);
        }
        return setCustomNameInternal(player.getUniqueId(), player, template, isNick);
    }

    public boolean setCustomName(UUID uuid, String miniMessageFormat, boolean isNick) {
        Player online = Bukkit.getPlayer(uuid);
        String template = online != null
                ? Text.toPlayerTemplate(miniMessageFormat, online.getName())
                : miniMessageFormat;
        return setCustomNameInternal(uuid, online, template, isNick);
    }

    private boolean setCustomNameInternal(UUID uuid, Player onlinePlayer, String templateFormat, boolean nickFlag) {
        String oldRaw = customFormats.get(uuid);
        CustomNameChangeEvent event = new CustomNameChangeEvent(
                uuid, onlinePlayer, oldRaw, templateFormat, nickFlag);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        customFormats.put(uuid, event.getNewRawName());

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
        String oldRaw = customFormats.get(uuid);
        CustomNameResetEvent event = new CustomNameResetEvent(uuid, onlinePlayer, oldRaw);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        customFormats.remove(uuid);
        gradientColor1.remove(uuid);
        gradientColor2.remove(uuid);

        saveNames();

        if (onlinePlayer != null && onlinePlayer.isOnline()) {
            SchedulerUtil.runForPlayer(plugin, onlinePlayer, () -> updatePlayerDisplayName(onlinePlayer));
        }
        return true;
    }

    // ==================================================================
    //  GRADIENT FARBEN (für 2x Oak-Sign Gradient-Creator)
    // ==================================================================

    public String getGradientColor1(UUID uuid) {
        return gradientColor1.get(uuid);
    }

    public String getGradientColor2(UUID uuid) {
        return gradientColor2.get(uuid);
    }

    /**
     * Speichert Farbe 1 oder 2 (1-basiert: {@code index = 1} oder {@code 2}) für den Spieler.
     * Wenn beide Farben gesetzt sind, wird automatisch {@code <gradient:C1:C2><player></gradient>}
     * als aktiver CustomName übernommen!
     */
    public boolean setGradientColor(Player player, int index, String hexColor) {
        String normalized = ColorInputUtil.normalizeHexColor(hexColor);
        if (normalized == null) {
            return false;
        }
        UUID uuid = player.getUniqueId();
        if (index == 1) {
            gradientColor1.put(uuid, normalized);
        } else {
            gradientColor2.put(uuid, normalized);
        }

        String c1 = gradientColor1.get(uuid);
        String c2 = gradientColor2.get(uuid);

        if (c1 != null && c2 != null) {
            String format = "<gradient:" + c1 + ":" + c2 + "><player></gradient>";
            return setCustomName(player, format, isNicked(uuid));
        } else {
            // Solange erst eine Farbe gewählt wurde, zumindest diese Farbe schon anwenden/speichern
            String single = "<color:" + normalized + "><player></color>";
            return setCustomName(player, single, isNicked(uuid));
        }
    }

    // ==================================================================
    //  /nick – REINER KLARTEXT-NICKNAME (ÜBERNIMMT FARBE AUTOMATISCH!)
    // ==================================================================

    /**
     * Validiert und setzt einen Nickname über {@code /nick <Name>}.
     * Es dürfen KEINE Farben oder MiniMessage-Tags eingegeben werden!
     * Vorhandene Farben aus {@code /customname} bleiben automatisch erhalten.
     */
    public NameChangeResult validateAndSetNickname(Player player, String rawNick, boolean checkPermissions) {
        ConfigManager config = plugin.getConfigManager();

        if (!plugin.getConfig().getBoolean("nick.enabled", true)) {
            return NameChangeResult.failure(NameChangeResult.Status.FEATURE_DISABLED,
                    config.msg("nick-disabled"));
        }

        if (checkPermissions
                && !player.hasPermission("customname.nick")
                && !player.hasPermission("customname.admin")) {
            return NameChangeResult.failure(NameChangeResult.Status.NO_PERMISSION,
                    config.msg("no-permission-nick"));
        }

        if (rawNick == null || rawNick.isBlank()) {
            return NameChangeResult.failure(NameChangeResult.Status.INVALID_FORMAT,
                    config.msg("nick-usage"));
        }

        String trimmed = rawNick.trim();

        // Keine Farbcodes (&a, §a, &#FF0000) und keine MiniMessage-Tags (<red>, <gradient:...>) erlaubt!
        if (Text.containsFormattingCodes(trimmed) || trimmed.contains(" ")) {
            return NameChangeResult.failure(NameChangeResult.Status.COLORS_NOT_ALLOWED,
                    config.msg("nick-no-colors"));
        }

        int min = plugin.getConfig().getInt("nick.min-length", 3);
        int max = plugin.getConfig().getInt("nick.max-length", 16);
        if (trimmed.length() < min) {
            return NameChangeResult.failure(NameChangeResult.Status.INVALID_FORMAT,
                    config.msg("nick-too-short", Text.placeholder("min", String.valueOf(min))));
        }
        if (trimmed.length() > max) {
            return NameChangeResult.failure(NameChangeResult.Status.TOO_LONG,
                    config.msg("nick-too-long", Text.placeholder("max", String.valueOf(max))));
        }

        String allowedRegex = plugin.getConfig().getString("nick.allowed-regex", "^[A-Za-z0-9_]+$");
        if (allowedRegex != null && !allowedRegex.isEmpty() && !trimmed.matches(allowedRegex)) {
            return NameChangeResult.failure(NameChangeResult.Status.INVALID_FORMAT,
                    config.msg("nick-invalid-chars"));
        }

        List<String> blocked = plugin.getConfig().getStringList("nick.blocked-words");
        if (blocked.isEmpty()) {
            blocked = plugin.getConfig().getStringList("name.blocked-words");
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        for (String word : blocked) {
            if (!word.isEmpty() && lower.contains(word.toLowerCase(Locale.ROOT))) {
                return NameChangeResult.failure(NameChangeResult.Status.BLOCKED_WORD,
                        config.msg("name-blocked"));
            }
        }

        // Wenn jemand seinen echten Spielernamen eingibt -> Nick entfernen
        if (trimmed.equalsIgnoreCase(player.getName())) {
            removeNickname(player);
            Component rendered = getNameOnlyComponent(player);
            Component msg = config.msg("nick-reset");
            return NameChangeResult.success(null, rendered, msg);
        }

        if (!setNickname(player.getUniqueId(), trimmed)) {
            return NameChangeResult.failure(NameChangeResult.Status.CANCELLED,
                    config.msg("chat-cancelled"));
        }

        Component rendered = getNameOnlyComponent(player);
        Component msg = config.msg("nick-changed", Text.placeholder("name", rendered));
        return NameChangeResult.success(trimmed, rendered, msg);
    }

    public boolean setNickname(UUID uuid, String plainNick) {
        if (plainNick == null || plainNick.isBlank()) {
            return removeNickname(uuid);
        }
        Player onlinePlayer = Bukkit.getPlayer(uuid);
        String oldNick = nicknames.get(uuid);

        CustomNickChangeEvent event = new CustomNickChangeEvent(uuid, onlinePlayer, oldNick, plainNick.trim());
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        if (event.isReset()) {
            nicknames.remove(uuid);
        } else {
            nicknames.put(uuid, event.getNewNickname());
        }

        if (onlinePlayer != null && onlinePlayer.isOnline()) {
            SchedulerUtil.runForPlayer(plugin, onlinePlayer, () -> updatePlayerDisplayName(onlinePlayer));
        }
        saveNames();
        return true;
    }

    public boolean removeNickname(Player player) {
        return removeNickname(player.getUniqueId());
    }

    public boolean removeNickname(UUID uuid) {
        Player onlinePlayer = Bukkit.getPlayer(uuid);
        String oldNick = nicknames.get(uuid);

        CustomNickChangeEvent event = new CustomNickChangeEvent(uuid, onlinePlayer, oldNick, null);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        nicknames.remove(uuid);
        saveNames();

        if (onlinePlayer != null && onlinePlayer.isOnline()) {
            SchedulerUtil.runForPlayer(plugin, onlinePlayer, () -> updatePlayerDisplayName(onlinePlayer));
        }
        return true;
    }

    // ==================================================================
    //  ANZEIGENAME AUFBAUEN (Prefix + Nick-Prefix + Gefärbter Name/Nick)
    // ==================================================================

    /**
     * Baut den kompletten Anzeigenamen: Prefix + (Nick-Prefix) + Name.
     */
    public Component buildDisplayName(Player player) {
        Component nameComponent = getNameOnlyComponent(player);

        if (isNicked(player.getUniqueId())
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
     * Nutzt den aktiven {@code /nick} (falls vorhanden) und wendet automatisch
     * das gespeicherte {@code /customname}-Farbtemplate darauf an!
     */
    public Component getNameOnlyComponent(Player player) {
        String visibleName = getVisiblePlainName(player);
        String formatTemplate = customFormats.get(player.getUniqueId());
        if (formatTemplate == null || formatTemplate.isEmpty()) {
            return Component.text(visibleName);
        }
        try {
            String resolved = buildResolvedFormat(player.getUniqueId(), player.getName(), visibleName);
            return Text.parse(resolved);
        } catch (Exception e) {
            plugin.getLogger().warning("Ungültiger CustomName für " + player.getName() + ": " + formatTemplate);
            return Component.text(visibleName);
        }
    }

    private String buildResolvedFormat(UUID uuid, String realName, String visibleName) {
        String formatTemplate = customFormats.get(uuid);
        if (formatTemplate == null) {
            return visibleName;
        }
        if (formatTemplate.contains("<player>") || formatTemplate.contains("%player%")) {
            return Text.applyPlayerName(formatTemplate, visibleName);
        }
        // Falls ein alter Eintrag ohne <player> geladen wurde -> automatisch migrieren
        String migrated = Text.toPlayerTemplate(formatTemplate, realName);
        return Text.applyPlayerName(migrated, visibleName);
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
        return customFormats.get(uuid);
    }

    /** Liefert den aufgelösten MiniMessage-String für einen Online-Spieler. */
    public String getResolvedCustomName(Player player) {
        String visibleName = getVisiblePlainName(player);
        if (!hasCustomName(player.getUniqueId())) {
            return visibleName;
        }
        return buildResolvedFormat(player.getUniqueId(), player.getName(), visibleName);
    }

    public boolean hasCustomName(UUID uuid) {
        return customFormats.containsKey(uuid);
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
