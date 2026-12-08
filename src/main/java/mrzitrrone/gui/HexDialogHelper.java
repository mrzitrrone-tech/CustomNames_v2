package mrzitrrone.gui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import mrzitrrone.CustomNamePlugin;
import mrzitrrone.util.ColorInputUtil;
import mrzitrrone.util.SchedulerUtil;
import mrzitrrone.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/**
 * Öffnet den nativen Minecraft 1.21.6+ Dialog zur Eingabe eines Hex-Farbcodes
 * (z.B. {@code #FF0000}) mit einem "Save"- und einem "Abbrechen"-Button.
 *
 * <p>Diese Klasse wird nur geladen, wenn {@link ColorInputUtil#supportsDialog(Player)}
 * {@code true} liefert, sodass das Plugin auch auf Servern unter 1.21.6 ohne
 * {@code NoClassDefFoundError} problemlos läuft.</p>
 */
public final class HexDialogHelper {

    private static final String INPUT_KEY = "hex_color";
    private static final Duration CALLBACK_LIFETIME = Duration.ofMinutes(10);

    private HexDialogHelper() {
    }

    public static void openHexDialog(CustomNamePlugin plugin,
                                     Player player,
                                     int colorIndex,
                                     @Nullable Consumer<Player> externalReturnCallback) {
        String current = colorIndex == 1
                ? plugin.getNameManager().getGradientColor1(player.getUniqueId())
                : plugin.getNameManager().getGradientColor2(player.getUniqueId());
        String initial = current != null ? current : (colorIndex == 1 ? "#EE2466" : "#CFB1B9");

        String titleStr = plugin.getConfig().getString(
                "gradient-menu.dialog.title",
                "<gradient:#7688FF:#9584FF><b>Farbcode #" + colorIndex + "</b></gradient>")
                .replace("<index>", String.valueOf(colorIndex));
        String bodyStr = plugin.getConfig().getString(
                "gradient-menu.dialog.body",
                "<gray>Gib deinen Hex-Farbcode ein (z.B. <white>#FF0000</white>):");
        String labelStr = plugin.getConfig().getString(
                "gradient-menu.dialog.input-label",
                "<gray>Farbcode (#RRGGBB)");
        String saveStr = plugin.getConfig().getString(
                "gradient-menu.dialog.save-button",
                "<green>Save</green>");
        String cancelStr = plugin.getConfig().getString(
                "gradient-menu.dialog.cancel-button",
                "<red>Abbrechen</red>");

        Component title = Text.parse(titleStr, Text.placeholder("index", String.valueOf(colorIndex)));
        Component body = Text.parse(bodyStr, Text.placeholder("index", String.valueOf(colorIndex)));
        Component inputLabel = Text.parse(labelStr);
        Component saveLabel = Text.parse(saveStr);
        Component cancelLabel = Text.parse(cancelStr);

        ClickCallback.Options options = ClickCallback.Options.builder()
                .uses(1)
                .lifetime(CALLBACK_LIFETIME)
                .build();

        ActionButton saveButton = ActionButton.builder(saveLabel)
                .width(120)
                .action(DialogAction.customClick((responseView, audience) -> {
                    if (!(audience instanceof Player clickedPlayer)) {
                        return;
                    }
                    String rawInput = responseView.getText(INPUT_KEY);
                    SchedulerUtil.runForPlayer(plugin, clickedPlayer, () -> {
                        String normalized = ColorInputUtil.normalizeHexColor(rawInput);
                        if (normalized == null) {
                            ColorInputUtil.playVillagerNo(clickedPlayer);
                            clickedPlayer.sendMessage(plugin.getConfigManager().msg("invalid-hex-color"));
                            // Zurück ins Gradient-Menü nach einem kurzen Tick
                            SchedulerUtil.runForPlayerLater(plugin, clickedPlayer,
                                    () -> new CustomNameGUI(plugin, clickedPlayer, externalReturnCallback).openGradientMenu(), 1L);
                            return;
                        }

                        ColorInputUtil.playClickSound(clickedPlayer);
                        plugin.getNameManager().setGradientColor(clickedPlayer, colorIndex, normalized);
                        clickedPlayer.sendMessage(plugin.getConfigManager().msg("hex-color-saved",
                                Text.placeholder("index", String.valueOf(colorIndex)),
                                Text.placeholder("color", Text.parse("<color:" + normalized + ">" + normalized + "</color>")),
                                Text.placeholder("name", plugin.getNameManager().getNameOnlyComponent(clickedPlayer))));

                        SchedulerUtil.runForPlayerLater(plugin, clickedPlayer,
                                () -> new CustomNameGUI(plugin, clickedPlayer, externalReturnCallback).openGradientMenu(), 1L);
                    });
                }, options))
                .build();

        ActionButton cancelButton = ActionButton.builder(cancelLabel)
                .width(120)
                .action(DialogAction.customClick((responseView, audience) -> {
                    if (!(audience instanceof Player clickedPlayer)) {
                        return;
                    }
                    SchedulerUtil.runForPlayer(plugin, clickedPlayer, () -> {
                        ColorInputUtil.playClickSound(clickedPlayer);
                        SchedulerUtil.runForPlayerLater(plugin, clickedPlayer,
                                () -> new CustomNameGUI(plugin, clickedPlayer, externalReturnCallback).openGradientMenu(), 1L);
                    });
                }, options))
                .build();

        DialogBase base = DialogBase.builder(title)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .body(List.of(DialogBody.plainMessage(body)))
                .inputs(List.of(
                        DialogInput.text(INPUT_KEY, inputLabel)
                                .width(200)
                                .labelVisible(true)
                                .initial(initial)
                                .maxLength(7)
                                .build()
                ))
                .build();

        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.confirmation(saveButton, cancelButton)));

        player.closeInventory();
        player.showDialog(dialog);
    }
}
