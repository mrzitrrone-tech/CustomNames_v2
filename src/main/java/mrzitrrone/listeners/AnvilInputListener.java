package mrzitrrone.listeners;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.gui.CustomNameGUI;
import mrzitrrone.util.ColorInputUtil;
import mrzitrrone.util.SchedulerUtil;
import mrzitrrone.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Verwaltet das Anvil-GUI für Server oder Clients unter Minecraft 1.21.6:
 * <ul>
 *   <li>Slot 0: {@link Material#PAPER} (Startwert: Hex-Code wie {@code #FF0000})</li>
 *   <li>Slot 1: {@link Material#NAME_TAG}</li>
 *   <li>Slot 2 (Ergebnis): {@link Material#LIME_STAINED_GLASS_PANE} wenn gültig,
 *       sonst {@link Material#RED_STAINED_GLASS_PANE} (+ Villager-No Sound beim Klick)</li>
 * </ul>
 */
@SuppressWarnings("UnstableApiUsage")
public class AnvilInputListener implements Listener {

    public record AnvilSession(int colorIndex, @Nullable Consumer<Player> externalReturnCallback) {
    }

    private final CustomNamePlugin plugin;
    private final Map<UUID, AnvilSession> sessions = new ConcurrentHashMap<>();

    public AnvilInputListener(CustomNamePlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Öffnet das Anvil-GUI zur Hex-Farb-Eingabe für den Spieler.
     */
    public void openHexAnvil(Player player, int colorIndex, @Nullable Consumer<Player> externalReturnCallback) {
        String current = colorIndex == 1
                ? plugin.getNameManager().getGradientColor1(player.getUniqueId())
                : plugin.getNameManager().getGradientColor2(player.getUniqueId());
        String initial = current != null ? current : "#FF0000";

        String titleStr = plugin.getConfig().getString(
                "gradient-menu.anvil.title",
                "<dark_gray>Farbcode #<index> (#FF0000)")
                .replace("<index>", String.valueOf(colorIndex));
        Component title = Text.parse(titleStr, Text.placeholder("index", String.valueOf(colorIndex)));

        AnvilView view = MenuType.ANVIL.builder()
                .title(title)
                .checkReachable(false)
                .build(player);

        AnvilInventory anvil = view.getTopInventory();

        // Slot 0: Paper mit initialem Hex-Code als Itemname (landet direkt im Textfeld!)
        ItemStack paper = createItem(
                Material.PAPER,
                initial,
                plugin.getConfig().getStringList("gradient-menu.anvil.paper-lore")
        );

        // Slot 1: Name Tag
        String nameTagTitle = plugin.getConfig().getString(
                "gradient-menu.anvil.nametag-name",
                "<gray>Gib z.B. <white>#FF0000</white> ein");
        ItemStack nameTag = createFormattedItem(
                Material.NAME_TAG,
                nameTagTitle,
                plugin.getConfig().getStringList("gradient-menu.anvil.nametag-lore")
        );

        // Slot 2: Initiales Ergebnis (Lime oder Red Stained Glass Pane)
        ItemStack resultItem = buildResultGlass(initial);

        anvil.setFirstItem(paper);
        anvil.setSecondItem(nameTag);
        anvil.setResult(resultItem);

        sessions.put(player.getUniqueId(), new AnvilSession(colorIndex, externalReturnCallback));
        player.openInventory(view);
        view.setRepairCost(0);
        player.updateInventory();
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (!(event.getView().getPlayer() instanceof Player player)) {
            return;
        }
        if (!sessions.containsKey(player.getUniqueId())) {
            return;
        }

        AnvilView view = event.getView();
        String renameText = view.getRenameText();
        ItemStack glass = buildResultGlass(renameText);

        event.setResult(glass);
        view.setRepairCost(0);

        // Sicherstellen, dass der Client das aktualisierte Result-Item sofort sieht
        SchedulerUtil.runForPlayer(plugin, player, () -> {
            if (sessions.containsKey(player.getUniqueId())
                    && player.getOpenInventory() instanceof AnvilView openAnvil) {
                openAnvil.getTopInventory().setResult(glass);
                openAnvil.setRepairCost(0);
                player.updateInventory();
            }
        });
    }

    @EventHandler
    public void onAnvilClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        AnvilSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }

        // Alle Klicks in unserem virtuellen Anvil canceln, damit keine Items herausgenommen werden
        event.setCancelled(true);

        if (!(event.getView() instanceof AnvilView anvilView)) {
            return;
        }
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(anvilView.getTopInventory())) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot != 2) {
            return;
        }

        String typed = anvilView.getRenameText();
        String normalized = ColorInputUtil.normalizeHexColor(typed);

        if (normalized == null) {
            // Ungültiger Farbcode -> Rotes Glas bleibt & Villager-No Sound!
            ColorInputUtil.playVillagerNo(player);
            anvilView.getTopInventory().setResult(buildResultGlass(typed));
            return;
        }

        // Gültiger Farbcode -> Wooden Button Sound, speichern & zurück ins 4-Row Gradient-Menü!
        sessions.remove(player.getUniqueId());
        anvilView.getTopInventory().clear();

        ColorInputUtil.playClickSound(player);
        plugin.getNameManager().setGradientColor(player, session.colorIndex(), normalized);
        player.sendMessage(plugin.getConfigManager().msg("hex-color-saved",
                Text.placeholder("index", String.valueOf(session.colorIndex())),
                Text.placeholder("color", Text.parse("<color:" + normalized + ">" + normalized + "</color>")),
                Text.placeholder("name", plugin.getNameManager().getNameOnlyComponent(player))));

        SchedulerUtil.runForPlayerLater(plugin, player,
                () -> new CustomNameGUI(plugin, player, session.externalReturnCallback()).openGradientMenu(), 1L);
    }

    @EventHandler
    public void onAnvilDrag(InventoryDragEvent event) {
        if (sessions.containsKey(event.getWhoClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onAnvilClose(InventoryCloseEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        AnvilSession removed = sessions.remove(uuid);
        if (removed != null && event.getInventory() instanceof AnvilInventory anvil) {
            // Verhindert, dass die virtuellen Items (Paper / NameTag) gedroppt werden
            anvil.clear();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
    }

    private ItemStack buildResultGlass(@Nullable String input) {
        String normalized = ColorInputUtil.normalizeHexColor(input);
        if (normalized != null) {
            String validName = plugin.getConfig().getString(
                    "gradient-menu.anvil.valid-name",
                    "<green><b>Speichern:</b></green> <color:" + normalized + ">" + normalized + "</color>")
                    .replace("<hex>", normalized);
            List<String> validLore = plugin.getConfig().getStringList("gradient-menu.anvil.valid-lore");
            return createFormattedItem(Material.LIME_STAINED_GLASS_PANE, validName, validLore);
        } else {
            String invalidName = plugin.getConfig().getString(
                    "gradient-menu.anvil.invalid-name",
                    "<red><b>Ungültiger Farbcode!</b></red>");
            List<String> invalidLore = plugin.getConfig().getStringList("gradient-menu.anvil.invalid-lore");
            return createFormattedItem(Material.RED_STAINED_GLASS_PANE, invalidName, invalidLore);
        }
    }

    private ItemStack createItem(Material material, String plainDisplayName, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(plainDisplayName)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            if (lore != null && !lore.isEmpty()) {
                meta.lore(Text.parseItemLore(lore));
            } else {
                meta.lore(null);
            }
            meta.addItemFlags(ItemFlag.values());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack createFormattedItem(Material material, String miniMessageName, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.parseItem(miniMessageName));
            if (lore != null && !lore.isEmpty()) {
                meta.lore(Text.parseItemLore(lore));
            } else {
                meta.lore(null);
            }
            meta.addItemFlags(ItemFlag.values());
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
