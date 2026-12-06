package mrzitrrone.gui;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.api.ColorPreset;
import mrzitrrone.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Baut die GUIs des Plugins komplett aus der config.yml.
 * Jeder Slot, jedes Item und jede Lore-Zeile ist konfigurierbar.
 */
public class CustomNameGUI {

    private final CustomNamePlugin plugin;
    private final Player player;
    private final Consumer<Player> backCallback;

    public CustomNameGUI(CustomNamePlugin plugin, Player player) {
        this(plugin, player, null);
    }

    public CustomNameGUI(CustomNamePlugin plugin, Player player, @Nullable Consumer<Player> backCallback) {
        this.plugin = plugin;
        this.player = player;
        this.backCallback = backCallback;
    }

    // ==================================================================
    //  HAUPTMENÜ
    // ==================================================================
    public void open() {
        ConfigurationSection gui = section("gui");
        int rows = clampRows(gui == null ? 6 : gui.getInt("rows", 6));
        Component title = Text.parse(gui == null
                ? "<gray>CustomName"
                : gui.getString("title", "<gray>CustomName"), resolvers());

        CustomNameHolder holder = new CustomNameHolder(CustomNameHolder.MenuType.MAIN, backCallback);
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.bind(inv);

        Set<Integer> reserved = new HashSet<>();
        fill(inv, holder, gui == null ? null : gui.getConfigurationSection("filler"));

        if (gui != null) {
            ConfigurationSection items = gui.getConfigurationSection("items");
            if (items != null) {
                place(inv, holder, reserved, items.getConfigurationSection("preview"), MenuAction.of(MenuAction.Type.NONE), 4);
                place(inv, holder, reserved, items.getConfigurationSection("presets"), MenuAction.of(MenuAction.Type.OPEN_COLORS), 20);
                place(inv, holder, reserved, items.getConfigurationSection("minimessage"), MenuAction.of(MenuAction.Type.INPUT_NAME), 22);
                place(inv, holder, reserved, items.getConfigurationSection("prefix"), MenuAction.of(MenuAction.Type.INPUT_PREFIX), 24);
                place(inv, holder, reserved, items.getConfigurationSection("reset"), MenuAction.of(MenuAction.Type.RESET_NAME), 38);
                place(inv, holder, reserved, items.getConfigurationSection("reset-prefix"), MenuAction.of(MenuAction.Type.RESET_PREFIX), 42);

                // Optionaler Zurück-Button (z.B. wenn aus /settings via API geöffnet)
                if (backCallback != null) {
                    ConfigurationSection backSec = items.getConfigurationSection("back");
                    if (backSec != null) {
                        place(inv, holder, reserved, backSec, MenuAction.of(MenuAction.Type.BACK), 48);
                    } else {
                        int defaultBackSlot = rows * 9 - 6; // z.B. Slot 48 bei 6 Reihen
                        if (defaultBackSlot >= 0 && defaultBackSlot < inv.getSize() && !reserved.contains(defaultBackSlot)) {
                            ItemStack backItem = buildItem("ARROW", "<yellow>Zurück</yellow>", List.of(), resolvers(), false);
                            inv.setItem(defaultBackSlot, backItem);
                            reserved.add(defaultBackSlot);
                            holder.setAction(defaultBackSlot, MenuAction.of(MenuAction.Type.BACK));
                        }
                    }
                }

                place(inv, holder, reserved, items.getConfigurationSection("close"), MenuAction.of(MenuAction.Type.CLOSE), 49);
            }
        }

        player.openInventory(inv);
    }

    // ==================================================================
    //  FARB-AUSWAHL (Selector)
    // ==================================================================
    public void openColorMenu() {
        openColorMenu(false);
    }

    /**
     * Öffnet das Farb-Auswahl-Menü.
     *
     * @param directExternalBack {@code true}, wenn der Zurück-Button direkt den
     *                           {@code backCallback} (z.B. {@code /settings}) aufrufen soll
     *                           statt ins CustomName-Hauptmenü zu wechseln.
     */
    public void openColorMenu(boolean directExternalBack) {
        ConfigurationSection menu = section("color-menu");
        int rows = clampRows(menu == null ? 6 : menu.getInt("rows", 6));
        Component title = Text.parse(menu == null
                ? "<gray>Farben"
                : menu.getString("title", "<gray>Farben"), resolvers());

        Consumer<Player> colorBack = directExternalBack
                ? backCallback
                : p -> new CustomNameGUI(plugin, p, backCallback).open();

        CustomNameHolder holder = new CustomNameHolder(CustomNameHolder.MenuType.COLORS, colorBack, backCallback);
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.bind(inv);

        Set<Integer> reserved = new HashSet<>();
        fill(inv, holder, menu == null ? null : menu.getConfigurationSection("filler"));

        if (menu != null) {
            place(inv, holder, reserved, menu.getConfigurationSection("preview"), MenuAction.of(MenuAction.Type.NONE), 4);
            place(inv, holder, reserved, menu.getConfigurationSection("back-button"), MenuAction.of(MenuAction.Type.BACK), 48);
            place(inv, holder, reserved, menu.getConfigurationSection("close-button"), MenuAction.of(MenuAction.Type.CLOSE), 50);

            // Farben: beliebig viele, einfach in der config.yml ergänzen
            List<ColorPreset> presets = loadColorPresets(plugin);
            int auto = 0;
            int[] layout = autoSlots(rows);

            for (ColorPreset preset : presets) {
                if (!preset.permission().isEmpty() && !player.hasPermission(preset.permission())) {
                    continue;
                }

                int slot;
                if (preset.slot() != null) {
                    slot = preset.slot();
                } else {
                    while (auto < layout.length && reserved.contains(layout[auto])) {
                        auto++;
                    }
                    if (auto >= layout.length) {
                        plugin.getLogger().warning("Nicht genug freie Slots im Farb-Menü – "
                                + "erhöhe 'color-menu.rows' oder setze feste Slots.");
                        break;
                    }
                    slot = layout[auto++];
                }

                if (slot < 0 || slot >= inv.getSize()) {
                    plugin.getLogger().warning("Farbe '" + Text.plain(preset.name()) + "' hat einen ungültigen Slot: " + slot);
                    continue;
                }

                String resolvedFormat = preset.resolveFormat(player.getName());
                Component preview;
                try {
                    preview = Text.parse(resolvedFormat);
                } catch (Exception e) {
                    plugin.getLogger().warning("Ungültiges MiniMessage Format bei Farbe '"
                            + Text.plain(preset.name()) + "': " + preset.format());
                    continue;
                }
                TagResolver[] colorResolvers = new TagResolver[]{
                        Text.placeholder("player", player.getName()),
                        Text.placeholder("preview", preview)
                };

                ItemStack item = buildItem(
                        preset.material(),
                        preset.name(),
                        preset.lore(),
                        colorResolvers,
                        preset.glow()
                );
                inv.setItem(slot, item);
                reserved.add(slot);
                holder.setAction(slot, new MenuAction(MenuAction.Type.SELECT_COLOR, resolvedFormat));
            }
        }

        player.openInventory(inv);
    }

    /**
     * Liest alle konfigurierten {@link ColorPreset}s aus {@code color-menu.colors}.
     */
    public static List<ColorPreset> loadColorPresets(CustomNamePlugin plugin) {
        ConfigurationSection menu = plugin.getConfig().getConfigurationSection("color-menu");
        if (menu == null) {
            return List.of();
        }
        List<Map<?, ?>> colors = menu.getMapList("colors");
        List<ColorPreset> result = new ArrayList<>(colors.size());
        for (Map<?, ?> raw : colors) {
            String name = string(raw.get("name"), "<white>Farbe");
            String format = string(raw.get("format"), "<white><player>");
            String materialName = string(raw.get("material"), "WHITE_DYE");
            String permission = string(raw.get("permission"), "");
            Object slotObj = raw.get("slot");
            Integer slot = (slotObj instanceof Number number) ? number.intValue() : null;
            List<String> lore = stringList(raw.get("lore"));
            boolean glow = toBoolean(raw.get("glow"));

            result.add(new ColorPreset(name, materialName, format, slot, permission, lore, glow));
        }
        return List.copyOf(result);
    }

    // ==================================================================
    //  Helfer
    // ==================================================================
    private ConfigurationSection section(String path) {
        return plugin.getConfig().getConfigurationSection(path);
    }

    private int clampRows(int rows) {
        return Math.max(1, Math.min(6, rows));
    }

    /** Platzhalter für Titel, Namen und Lore. */
    private TagResolver[] resolvers() {
        String rawName = plugin.getNameManager().getCustomName(player.getUniqueId());
        Component nameComponent;
        try {
            nameComponent = rawName == null ? Component.text(player.getName()) : Text.parse(rawName);
        } catch (Exception e) {
            nameComponent = Component.text(player.getName());
        }
        Component prefixComponent = plugin.getPrefixManager().getPrefixComponent(player.getUniqueId());

        return new TagResolver[]{
                Text.placeholder("player", player.getName()),
                Text.placeholder("name", nameComponent),
                Text.placeholder("prefix", prefixComponent),
                Text.placeholder("raw_name", rawName == null ? player.getName() : rawName),
                Text.placeholder("raw_prefix",
                        plugin.getPrefixManager().getRawPrefix(player.getUniqueId()) == null
                                ? "-" : plugin.getPrefixManager().getRawPrefix(player.getUniqueId())),
                Text.placeholder("preview", plugin.getNameManager().buildDisplayName(player))
        };
    }

    private void fill(Inventory inv, CustomNameHolder holder, ConfigurationSection filler) {
        if (filler == null || !filler.getBoolean("enabled", false)) {
            return;
        }
        ItemStack item = buildItem(
                filler.getString("material", "BLACK_STAINED_GLASS_PANE"),
                filler.getString("name", " "),
                filler.getStringList("lore"),
                resolvers(),
                false
        );
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, item.clone());
            holder.setAction(i, MenuAction.of(MenuAction.Type.NONE));
        }
    }

    private void place(Inventory inv, CustomNameHolder holder, Set<Integer> reserved,
                       ConfigurationSection sec, MenuAction action, int defaultSlot) {
        if (sec == null || !sec.getBoolean("enabled", true)) {
            return;
        }
        int slot = sec.getInt("slot", defaultSlot);
        if (slot < 0 || slot >= inv.getSize()) {
            plugin.getLogger().warning("Ungültiger Slot " + slot + " in '" + sec.getCurrentPath()
                    + "' (GUI hat " + inv.getSize() + " Slots) – Item wird übersprungen.");
            return;
        }

        ItemStack item = buildItem(
                sec.getString("material", "PAPER"),
                sec.getString("name", " "),
                sec.getStringList("lore"),
                resolvers(),
                sec.getBoolean("glow", false)
        );
        inv.setItem(slot, item);
        reserved.add(slot);
        holder.setAction(slot, action);
    }

    private ItemStack buildItem(String materialName, String name, List<String> lore,
                                TagResolver[] resolvers, boolean glow) {
        Material material = Material.matchMaterial(materialName == null ? "" : materialName.toUpperCase());
        if (material == null || material.isAir()) {
            plugin.getLogger().warning("Unbekanntes Material: " + materialName + " – nutze PAPER");
            material = Material.PAPER;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        if (name != null && !name.isEmpty()) {
            meta.displayName(Text.parseItem(name, resolvers));
        }

        // Lore kommt ausschließlich aus der Config – keine fest einprogrammierten
        // Beschreibungstexte mehr.
        if (lore != null && !lore.isEmpty()) {
            meta.lore(Text.parseItemLore(lore, resolvers));
        } else {
            meta.lore(null);
        }

        // Versteckt Attribute / zusätzliche Item-Beschreibungen (z.B. Trank- oder
        // Verzauberungs-Tooltips) damit nur Name + Config-Lore sichtbar sind.
        meta.addItemFlags(ItemFlag.values());

        if (meta instanceof SkullMeta skullMeta) {
            skullMeta.setOwningPlayer(player);
        }

        item.setItemMeta(meta);

        if (glow) {
            item.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.UNBREAKING, 1);
        }

        return item;
    }

    /** Standard-Slots für automatisch platzierte Farben (Innenbereich). */
    private int[] autoSlots(int rows) {
        int size = rows * 9;
        int count = 0;
        int[] tmp = new int[size];
        for (int row = 1; row < rows - 1; row++) {
            for (int col = 1; col <= 7; col++) {
                int slot = row * 9 + col;
                if (slot < size) {
                    tmp[count++] = slot;
                }
            }
        }
        int[] result = new int[count];
        System.arraycopy(tmp, 0, result, 0, count);
        return result;
    }

    private static String string(Object value, String def) {
        return value == null ? def : String.valueOf(value);
    }

    private static boolean toBoolean(Object value) {
        return value instanceof Boolean b && b;
    }

    @SuppressWarnings("unchecked")
    private static List<String> stringList(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }
}
