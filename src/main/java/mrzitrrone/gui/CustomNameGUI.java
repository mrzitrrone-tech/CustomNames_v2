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
 * Baut die GUIs des Plugins komplett aus der config.yml:
 * <ul>
 *   <li><b>Hauptmenü (3 Reihen)</b>: Blue Dye (Color Picker) &amp; Oak Sign (Gradient / Hex-Menü) in Reihe 2 – ohne Prefix-Items</li>
 *   <li><b>Gradient-Menü (4 Reihen)</b>: 2x Oak Sign in Reihe 2 für Farbe #1 und Farbe #2 (Dialog ab 1.21.6+, Anvil unter 1.21.6)</li>
 *   <li><b>Farb-Auswahl (Color Picker)</b>: Alle Preset-Farben aus {@code color-menu.colors}</li>
 * </ul>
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
    //  HAUPTMENÜ (standardmäßig 3 Reihen: Blue Dye + Oak Sign in Reihe 2)
    // ==================================================================
    public void open() {
        ConfigurationSection gui = section("gui");
        int rows = clampRows(gui == null ? 3 : gui.getInt("rows", 3));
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
                // Reihe 2 (Slots 9..17): Blue Dye (Slot 11) = Color Picker, Oak Sign (Slot 15) = Gradient / Hex Creator
                place(inv, holder, reserved, items.getConfigurationSection("color-picker"), MenuAction.of(MenuAction.Type.OPEN_COLORS), 11);
                place(inv, holder, reserved, items.getConfigurationSection("gradient"), MenuAction.of(MenuAction.Type.OPEN_GRADIENT), 15);
                place(inv, holder, reserved, items.getConfigurationSection("reset"), MenuAction.of(MenuAction.Type.RESET_NAME), 18);

                // Optionaler Zurück-Button (z.B. wenn über die API aus /settings geöffnet)
                if (backCallback != null) {
                    ConfigurationSection backSec = items.getConfigurationSection("back");
                    int defaultBackSlot = rows * 9 - 6; // bei 3 Reihen = Slot 21
                    if (backSec != null) {
                        place(inv, holder, reserved, backSec, MenuAction.of(MenuAction.Type.BACK), defaultBackSlot);
                    } else if (defaultBackSlot >= 0 && defaultBackSlot < inv.getSize() && !reserved.contains(defaultBackSlot)) {
                        ItemStack backItem = buildItem("ARROW", "<yellow>Zurück</yellow>", List.of(), resolvers(), false);
                        inv.setItem(defaultBackSlot, backItem);
                        reserved.add(defaultBackSlot);
                        holder.setAction(defaultBackSlot, MenuAction.of(MenuAction.Type.BACK));
                    }
                }

                place(inv, holder, reserved, items.getConfigurationSection("close"), MenuAction.of(MenuAction.Type.CLOSE), 22);
            }
        }

        player.openInventory(inv);
    }

    // ==================================================================
    //  GRADIENT / HEX-MENÜ (4 Reihen, 2x Oak Sign in Reihe 2)
    // ==================================================================
    public void openGradientMenu() {
        openGradientMenu(false);
    }

    public void openGradientMenu(boolean directExternalBack) {
        ConfigurationSection menu = section("gradient-menu");
        int rows = clampRows(menu == null ? 4 : menu.getInt("rows", 4));
        Component title = Text.parse(menu == null
                ? "<gray>Gradient Farben"
                : menu.getString("title", "<gray>Gradient Farben"), resolvers());

        Consumer<Player> gradientBack = directExternalBack
                ? backCallback
                : p -> new CustomNameGUI(plugin, p, backCallback).open();

        CustomNameHolder holder = new CustomNameHolder(CustomNameHolder.MenuType.GRADIENT, gradientBack, backCallback);
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.bind(inv);

        Set<Integer> reserved = new HashSet<>();
        fill(inv, holder, menu == null ? null : menu.getConfigurationSection("filler"));

        if (menu != null) {
            place(inv, holder, reserved, menu.getConfigurationSection("preview"), MenuAction.of(MenuAction.Type.NONE), 4);
            // 2 Oak Signs in der 2. Reihe (Slots 11 und 15)
            place(inv, holder, reserved, menu.getConfigurationSection("color-1"), MenuAction.of(MenuAction.Type.PICK_HEX_COLOR_1), 11);
            place(inv, holder, reserved, menu.getConfigurationSection("color-2"), MenuAction.of(MenuAction.Type.PICK_HEX_COLOR_2), 15);
            place(inv, holder, reserved, menu.getConfigurationSection("back-button"), MenuAction.of(MenuAction.Type.BACK), 30);
            place(inv, holder, reserved, menu.getConfigurationSection("close-button"), MenuAction.of(MenuAction.Type.CLOSE), 32);
        } else {
            // Fallback falls Sektion in alter Config fehlt
            inv.setItem(11, buildItem("OAK_SIGN", "<gradient:#7688FF:#9584FF><b>Farbe #1</b></gradient>", List.of(), resolvers(), false));
            holder.setAction(11, MenuAction.of(MenuAction.Type.PICK_HEX_COLOR_1));
            inv.setItem(15, buildItem("OAK_SIGN", "<gradient:#7688FF:#9584FF><b>Farbe #2</b></gradient>", List.of(), resolvers(), false));
            holder.setAction(15, MenuAction.of(MenuAction.Type.PICK_HEX_COLOR_2));
            inv.setItem(31, buildItem("ARROW", "<yellow>Zurück</yellow>", List.of(), resolvers(), false));
            holder.setAction(31, MenuAction.of(MenuAction.Type.BACK));
        }

        player.openInventory(inv);
    }

    // ==================================================================
    //  FARB-AUSWAHL (Preset Color Picker)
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

            String visibleName = plugin.getNameManager().getVisiblePlainName(player);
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

                String previewResolved = preset.resolveFormat(visibleName);
                Component preview;
                try {
                    preview = Text.parse(previewResolved);
                } catch (Exception e) {
                    plugin.getLogger().warning("Ungültiges MiniMessage Format bei Farbe '"
                            + Text.plain(preset.name()) + "': " + preset.format());
                    continue;
                }
                TagResolver[] colorResolvers = new TagResolver[]{
                        Text.placeholder("player", visibleName),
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
                // Wichtig: Wir übergeben das Template (mit <player>), damit /nick später automatisch mitgefärbt wird!
                holder.setAction(slot, new MenuAction(MenuAction.Type.SELECT_COLOR, preset.format()));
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
        String visibleName = plugin.getNameManager().getVisiblePlainName(player);
        Component nameComponent = plugin.getNameManager().getNameOnlyComponent(player);
        String rawName = plugin.getNameManager().getResolvedCustomName(player);

        String c1 = plugin.getNameManager().getGradientColor1(player.getUniqueId());
        String c2 = plugin.getNameManager().getGradientColor2(player.getUniqueId());
        Component c1Comp = c1 == null
                ? Text.parse("<gray>Nicht gesetzt")
                : Text.parse("<color:" + c1 + ">" + c1 + "</color>");
        Component c2Comp = c2 == null
                ? Text.parse("<gray>Nicht gesetzt")
                : Text.parse("<color:" + c2 + ">" + c2 + "</color>");

        return new TagResolver[]{
                Text.placeholder("player", visibleName),
                Text.placeholder("real_player", player.getName()),
                Text.placeholder("name", nameComponent),
                Text.placeholder("raw_name", rawName),
                Text.placeholder("color_1", c1Comp),
                Text.placeholder("color_2", c2Comp),
                Text.placeholder("raw_color_1", c1 == null ? "-" : c1),
                Text.placeholder("raw_color_2", c2 == null ? "-" : c2),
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

        if (lore != null && !lore.isEmpty()) {
            meta.lore(Text.parseItemLore(lore, resolvers));
        } else {
            meta.lore(null);
        }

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
