package mrzitrrone.gui;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * InventoryHolder für alle GUIs des Plugins.
 * Dadurch ist keine (fehleranfällige) Titel-Prüfung mehr nötig und
 * MiniMessage-Titel funktionieren problemlos.
 */
public class CustomNameHolder implements InventoryHolder {

    public enum MenuType {
        MAIN,
        COLORS,
        GRADIENT
    }

    private final MenuType menuType;
    private final Consumer<Player> backCallback;
    private final Consumer<Player> externalReturnCallback;
    private final Map<Integer, MenuAction> actions = new HashMap<>();
    private Inventory inventory;

    public CustomNameHolder(MenuType menuType) {
        this(menuType, null, null);
    }

    public CustomNameHolder(MenuType menuType, @Nullable Consumer<Player> backCallback) {
        this(menuType, backCallback, backCallback);
    }

    public CustomNameHolder(MenuType menuType,
                            @Nullable Consumer<Player> backCallback,
                            @Nullable Consumer<Player> externalReturnCallback) {
        this.menuType = menuType;
        this.backCallback = backCallback;
        this.externalReturnCallback = externalReturnCallback;
    }

    public MenuType getMenuType() {
        return menuType;
    }

    public @Nullable Consumer<Player> getBackCallback() {
        return backCallback;
    }

    public @Nullable Consumer<Player> getExternalReturnCallback() {
        return externalReturnCallback;
    }

    public void bind(Inventory inventory) {
        this.inventory = inventory;
    }

    public void setAction(int slot, MenuAction action) {
        actions.put(slot, action);
    }

    public MenuAction getAction(int slot) {
        return actions.get(slot);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
