package mrzitrrone.api;

import mrzitrrone.CustomNamePlugin;
import mrzitrrone.gui.CustomNameGUI;
import mrzitrrone.util.SchedulerUtil;
import mrzitrrone.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Standard-Implementierung der {@link CustomNameAPI}.
 */
public class CustomNameAPIImpl implements CustomNameAPI {

    private final CustomNamePlugin plugin;

    public CustomNameAPIImpl(@NotNull CustomNamePlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    // ==================================================================
    //  CUSTOM NAME – LESEN
    // ==================================================================

    @Override
    public @Nullable String getRawCustomName(@NotNull UUID uuid) {
        return plugin.getNameManager().getCustomName(uuid);
    }

    @Override
    public boolean hasCustomName(@NotNull UUID uuid) {
        return plugin.getNameManager().hasCustomName(uuid);
    }

    @Override
    public boolean isNicked(@NotNull UUID uuid) {
        return plugin.getNameManager().isNicked(uuid);
    }

    @Override
    public @Nullable String getNickname(@NotNull UUID uuid) {
        return plugin.getNameManager().getNickname(uuid);
    }

    @Override
    public @NotNull NameChangeResult editPlayerNick(@NotNull Player player,
                                                    @NotNull String plainNickname,
                                                    boolean checkPermissions) {
        return plugin.getNameManager().validateAndSetNickname(player, plainNickname, checkPermissions);
    }

    @Override
    public boolean setNickname(@NotNull UUID uuid, @Nullable String plainNickname) {
        return plugin.getNameManager().setNickname(uuid, plainNickname);
    }

    @Override
    public boolean resetNickname(@NotNull UUID uuid) {
        return plugin.getNameManager().removeNickname(uuid);
    }

    @Override
    public @NotNull Component getDisplayNameComponent(@NotNull Player player) {
        return plugin.getNameManager().buildDisplayName(player);
    }

    @Override
    public @NotNull Component getNameOnlyComponent(@NotNull Player player) {
        return plugin.getNameManager().getNameOnlyComponent(player);
    }

    @Override
    public @NotNull String getLegacyDisplayName(@NotNull Player player) {
        return plugin.getNameManager().getDisplayName(player);
    }

    // ==================================================================
    //  CUSTOM NAME – BEARBEITEN
    // ==================================================================

    @Override
    public @NotNull NameChangeResult editPlayerName(@NotNull Player player,
                                                    @NotNull String miniMessageInput,
                                                    boolean checkPermissions) {
        return plugin.getNameManager().validateAndSetName(player, miniMessageInput, checkPermissions);
    }

    @Override
    public boolean setCustomName(@NotNull Player player, @NotNull String miniMessageFormat, boolean isNick) {
        return plugin.getNameManager().setCustomName(player, Text.toMiniMessage(miniMessageFormat), isNick);
    }

    @Override
    public boolean setCustomName(@NotNull UUID uuid, @NotNull String miniMessageFormat, boolean isNick) {
        return plugin.getNameManager().setCustomName(uuid, Text.toMiniMessage(miniMessageFormat), isNick);
    }

    @Override
    public boolean resetCustomName(@NotNull Player player) {
        return plugin.getNameManager().removeCustomName(player);
    }

    @Override
    public boolean resetCustomName(@NotNull UUID uuid) {
        return plugin.getNameManager().removeCustomName(uuid);
    }

    // ==================================================================
    //  PREFIX – LESEN & BEARBEITEN
    // ==================================================================

    @Override
    public @Nullable String getRawPrefix(@NotNull UUID uuid) {
        return plugin.getPrefixManager().getRawPrefix(uuid);
    }

    @Override
    public boolean hasPrefix(@NotNull UUID uuid) {
        return plugin.getPrefixManager().hasPrefix(uuid);
    }

    @Override
    public @NotNull Component getPrefixComponent(@NotNull UUID uuid) {
        return plugin.getPrefixManager().getPrefixComponent(uuid);
    }

    @Override
    public @NotNull NameChangeResult editPlayerPrefix(@NotNull Player player,
                                                      @NotNull String miniMessageInput,
                                                      boolean checkPermissions) {
        return plugin.getPrefixManager().validateAndSetPrefix(player, miniMessageInput, checkPermissions);
    }

    @Override
    public boolean setPrefix(@NotNull UUID uuid, @Nullable String miniMessagePrefix) {
        String normalized = (miniMessagePrefix == null || miniMessagePrefix.isBlank())
                ? null
                : Text.toMiniMessage(miniMessagePrefix);
        return plugin.getPrefixManager().setPrefix(uuid, normalized);
    }

    @Override
    public boolean resetPrefix(@NotNull UUID uuid) {
        return plugin.getPrefixManager().removePrefix(uuid);
    }

    // ==================================================================
    //  GUI & INTERAKTIVE EINGABE
    // ==================================================================

    @Override
    public void openNameEditor(@NotNull Player player) {
        openNameEditor(player, null);
    }

    @Override
    public void openNameEditor(@NotNull Player player, @Nullable Consumer<Player> onBackCallback) {
        SchedulerUtil.runForPlayer(plugin, player,
                () -> new CustomNameGUI(plugin, player, onBackCallback).open());
    }

    @Override
    public void openColorSelector(@NotNull Player player) {
        openColorSelector(player, null);
    }

    @Override
    public void openColorSelector(@NotNull Player player, @Nullable Consumer<Player> onBackCallback) {
        SchedulerUtil.runForPlayer(plugin, player,
                () -> new CustomNameGUI(plugin, player, onBackCallback).openColorMenu(onBackCallback != null));
    }

    @Override
    public void openGradientCreator(@NotNull Player player, @Nullable Consumer<Player> onBackCallback) {
        SchedulerUtil.runForPlayer(plugin, player,
                () -> new CustomNameGUI(plugin, player, onBackCallback).openGradientMenu(onBackCallback != null));
    }

    @Override
    public void promptNickInput(@NotNull Player player, @Nullable Consumer<NameChangeResult> onComplete) {
        SchedulerUtil.runForPlayer(plugin, player,
                () -> plugin.getGuiListener().startNickInput(player, onComplete));
    }

    @Override
    public void promptNameInput(@NotNull Player player, @Nullable Consumer<NameChangeResult> onComplete) {
        SchedulerUtil.runForPlayer(plugin, player,
                () -> plugin.getGuiListener().startNameInput(player, onComplete));
    }

    @Override
    public void promptPrefixInput(@NotNull Player player, @Nullable Consumer<NameChangeResult> onComplete) {
        SchedulerUtil.runForPlayer(plugin, player,
                () -> plugin.getGuiListener().startPrefixInput(player, onComplete));
    }

    @Override
    public void cancelInput(@NotNull UUID uuid) {
        plugin.getGuiListener().clearInput(uuid);
    }

    @Override
    public boolean isAwaitingInput(@NotNull UUID uuid) {
        return plugin.getGuiListener().isAwaitingInput(uuid);
    }

    // ==================================================================
    //  FARBEN / PRESETS & HILFSMETHODEN
    // ==================================================================

    @Override
    public @NotNull List<ColorPreset> getColorPresets() {
        return CustomNameGUI.loadColorPresets(plugin);
    }

    @Override
    public @NotNull List<ColorPreset> getAvailableColorPresets(@NotNull Player player) {
        return getColorPresets().stream()
                .filter(preset -> preset.permission().isEmpty() || player.hasPermission(preset.permission()))
                .toList();
    }

    @Override
    public @NotNull NameChangeResult applyColorPreset(@NotNull Player player,
                                                      @NotNull ColorPreset preset,
                                                      boolean checkPermissions) {
        if (checkPermissions
                && !preset.permission().isEmpty()
                && !player.hasPermission(preset.permission())
                && !player.hasPermission("customname.admin")) {
            return NameChangeResult.failure(NameChangeResult.Status.NO_PERMISSION,
                    plugin.getConfigManager().msg("no-permission"));
        }
        String resolved = preset.resolveFormat(player.getName());
        return editPlayerName(player, resolved, checkPermissions);
    }

    @Override
    public boolean isValidFormat(@NotNull String input) {
        return Text.isValid(input);
    }

    @Override
    public boolean isNickname(@NotNull String realPlayerName, @NotNull String input) {
        return plugin.getNameManager().isNickname(realPlayerName, input);
    }

    @Override
    public void refreshPlayer(@NotNull Player player) {
        SchedulerUtil.runForPlayer(plugin, player,
                () -> plugin.getNameManager().updatePlayerDisplayName(player));
    }
}
