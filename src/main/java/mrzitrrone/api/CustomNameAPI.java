package mrzitrrone.api;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Öffentliche Entwickler-API für CustomName.
 *
 * <p>Damit können externe Plugins – z.B. ein {@code /settings}-Plugin – direkt
 * Namen und Prefixe bearbeiten, das CustomName-GUI öffnen (mit Zurück-Callback
 * ins Settings-Menü) oder eigene Chat-Eingaben mit voller Validierung starten.</p>
 *
 * <h3>Zugriff über Bukkit ServicesManager (empfohlen)</h3>
 * <pre>{@code
 * CustomNameAPI api = CustomNameAPI.get();
 * if (api != null) {
 *     // z.B. im /settings GUI: öffnet das CustomName-Menü und springt bei "Zurück"
 *     // automatisch wieder ins eigene Settings-Inventar zurück:
 *     api.openNameEditor(player, p -> settingsGui.open(p));
 * }
 * }</pre>
 */
public interface CustomNameAPI {

    /**
     * Liefert die registrierte {@link CustomNameAPI}-Instanz über den Bukkit
     * {@code ServicesManager}, oder {@code null}, falls CustomName nicht aktiv ist.
     */
    static @Nullable CustomNameAPI get() {
        RegisteredServiceProvider<CustomNameAPI> registration =
                Bukkit.getServicesManager().getRegistration(CustomNameAPI.class);
        return registration != null ? registration.getProvider() : null;
    }

    /**
     * Liefert die registrierte {@link CustomNameAPI}-Instanz als {@link Optional}.
     */
    static @NotNull Optional<CustomNameAPI> find() {
        return Optional.ofNullable(get());
    }

    /**
     * Prüft, ob die CustomNameAPI aktuell verfügbar ist.
     */
    static boolean isAvailable() {
        return get() != null;
    }

    // ==================================================================
    //  CUSTOM NAME – LESEN
    // ==================================================================

    /**
     * Gibt den gespeicherten MiniMessage-CustomName eines Spielers zurück,
     * oder {@code null}, wenn keiner gesetzt ist.
     */
    @Nullable String getRawCustomName(@NotNull UUID uuid);

    /**
     * Prüft, ob der Spieler einen eigenen CustomName gesetzt hat.
     */
    boolean hasCustomName(@NotNull UUID uuid);

    /**
     * Prüft, ob der Spieler einen Nickname über {@code /nick} gesetzt hat.
     */
    boolean isNicked(@NotNull UUID uuid);

    /**
     * Gibt den aktuellen Klartext-Nickname ({@code /nick}) eines Spielers zurück,
     * oder {@code null}, falls kein Nickname gesetzt ist.
     */
    @Nullable String getNickname(@NotNull UUID uuid);

    /**
     * Validiert und setzt den reinen Klartext-Nickname eines Spielers (wie {@code /nick <Name>}:
     * keine Farbcodes erlaubt, übernimmt automatisch die Farbe aus {@code /customname}).
     */
    @NotNull NameChangeResult editPlayerNick(@NotNull Player player,
                                             @NotNull String plainNickname,
                                             boolean checkPermissions);

    /**
     * Setzt den Klartext-Nickname einer UUID direkt (oder entfernt ihn bei {@code null}/leer).
     */
    boolean setNickname(@NotNull UUID uuid, @Nullable String plainNickname);

    /**
     * Entfernt den aktiven Nickname einer UUID (Farbe aus {@code /customname} bleibt erhalten!).
     */
    boolean resetNickname(@NotNull UUID uuid);

    /**
     * Baut den kompletten Anzeigenamen (Prefix + optionales Nick-Prefix + Name)
     * für einen Online-Spieler als Adventure {@link Component}.
     */
    @NotNull Component getDisplayNameComponent(@NotNull Player player);

    /**
     * Baut nur den Namensteil (ohne Prefix) für einen Online-Spieler als {@link Component}.
     */
    @NotNull Component getNameOnlyComponent(@NotNull Player player);

    /**
     * Gibt den kompletten Anzeigenamen im Legacy-Format ({@code §}) zurück.
     */
    @NotNull String getLegacyDisplayName(@NotNull Player player);

    // ==================================================================
    //  CUSTOM NAME – BEARBEITEN
    // ==================================================================

    /**
     * Validiert und setzt den Namen eines Online-Spielers unter Berücksichtigung
     * von Format, Maximallänge, gesperrten Wörtern und (optional) Berechtigungen.
     *
     * <p>Ideal für {@code /settings}-Plugins, die einen eigenen Button oder Dialog haben.</p>
     *
     * @param player           der Spieler
     * @param miniMessageInput der gewünschte Name (MiniMessage oder {@code &}-Codes)
     * @param checkPermissions {@code true}, um {@code customname.use} und {@code customname.nick} zu prüfen
     * @return detailliertes {@link NameChangeResult} inkl. lokalisierter Nachricht aus {@code messages.yml}
     */
    @NotNull NameChangeResult editPlayerName(@NotNull Player player,
                                             @NotNull String miniMessageInput,
                                             boolean checkPermissions);

    /**
     * Setzt den CustomName eines Online-Spielers direkt (ohne Permission-/Längenprüfung,
     * löst aber {@link mrzitrrone.api.event.CustomNameChangeEvent} aus).
     *
     * @param player            der Spieler
     * @param miniMessageFormat gültiger MiniMessage-String
     * @param isNick            ob der Name als Nickname gewertet werden soll
     * @return {@code true}, wenn die Änderung durchgeführt (nicht gecancelt) wurde
     */
    boolean setCustomName(@NotNull Player player, @NotNull String miniMessageFormat, boolean isNick);

    /**
     * Setzt den CustomName anhand einer {@link UUID} (auch für Offline-Spieler geeignet).
     * Falls der Spieler online ist, wird sein Anzeigename sofort Folia-sicher aktualisiert.
     *
     * @return {@code true}, wenn die Änderung durchgeführt (nicht gecancelt) wurde
     */
    boolean setCustomName(@NotNull UUID uuid, @NotNull String miniMessageFormat, boolean isNick);

    /**
     * Setzt den CustomName eines Online-Spielers auf den normalen Minecraft-Namen zurück.
     *
     * @return {@code true}, wenn der Reset durchgeführt (nicht gecancelt) wurde
     */
    boolean resetCustomName(@NotNull Player player);

    /**
     * Setzt den CustomName anhand einer {@link UUID} zurück (auch offline).
     *
     * @return {@code true}, wenn der Reset durchgeführt (nicht gecancelt) wurde
     */
    boolean resetCustomName(@NotNull UUID uuid);

    // ==================================================================
    //  PREFIX – LESEN & BEARBEITEN
    // ==================================================================

    /**
     * Gibt das gespeicherte (oder Standard-)MiniMessage-Prefix zurück, oder {@code null}.
     */
    @Nullable String getRawPrefix(@NotNull UUID uuid);

    /**
     * Prüft, ob für die UUID ein Prefix aktiv ist.
     */
    boolean hasPrefix(@NotNull UUID uuid);

    /**
     * Liefert das Prefix als {@link Component} inklusive konfiguriertem Trennzeichen.
     */
    @NotNull Component getPrefixComponent(@NotNull UUID uuid);

    /**
     * Validiert und setzt das Prefix eines Spielers (inkl. Max-Länge, Wortfilter
     * und optionaler Permission-Prüfung).
     */
    @NotNull NameChangeResult editPlayerPrefix(@NotNull Player player,
                                               @NotNull String miniMessageInput,
                                               boolean checkPermissions);

    /**
     * Setzt das Prefix einer UUID direkt (oder entfernt es bei leerem/null Wert).
     *
     * @return {@code true}, wenn die Änderung durchgeführt (nicht gecancelt) wurde
     */
    boolean setPrefix(@NotNull UUID uuid, @Nullable String miniMessagePrefix);

    /**
     * Entfernt das Prefix einer UUID.
     *
     * @return {@code true}, wenn das Entfernen durchgeführt (nicht gecancelt) wurde
     */
    boolean resetPrefix(@NotNull UUID uuid);

    // ==================================================================
    //  GUI & INTERAKTIVE EINGABE (optimal für /settings Plugins!)
    // ==================================================================

    /**
     * Öffnet das CustomName-Hauptmenü für den Spieler.
     */
    void openNameEditor(@NotNull Player player);

    /**
     * Öffnet das CustomName-Hauptmenü mit einem optionalen Zurück-Callback
     * (z.B. um bei Klick auf einen Zurück-Button wieder ins {@code /settings}-GUI zu wechseln).
     *
     * @param player         der Spieler
     * @param onBackCallback wird ausgeführt, wenn der Spieler zurückkehrt (darf {@code null} sein)
     */
    void openNameEditor(@NotNull Player player, @Nullable Consumer<Player> onBackCallback);

    /**
     * Öffnet direkt das Farb-Auswahl-Menü für den Spieler.
     */
    void openColorSelector(@NotNull Player player);

    /**
     * Öffnet direkt das Farb-Auswahl-Menü mit einem Zurück-Callback
     * (z.B. zurück ins {@code /settings}-GUI statt ins CustomName-Hauptmenü).
     */
    void openColorSelector(@NotNull Player player, @Nullable Consumer<Player> onBackCallback);

    /**
     * Öffnet direkt das 4-Reihen Gradient-/Hex-Farb-Menü (mit den 2 Oak Signs)
     * und einem optionalen Zurück-Callback.
     */
    void openGradientCreator(@NotNull Player player, @Nullable Consumer<Player> onBackCallback);

    /**
     * Startet die interaktive Chat-Eingabe zum Ändern des eigenen Nicknames ({@code /nick}).
     */
    void promptNickInput(@NotNull Player player, @Nullable Consumer<NameChangeResult> onComplete);

    /**
     * Startet die interaktive Chat-Eingabe zum Ändern des eigenen Namens
     * (inkl. Hinweisnachrichten im Chat und {@code cancel}-Abbruch).
     *
     * @param player       der Spieler
     * @param onComplete   optionaler Callback nach Abschluss oder Abbruch der Eingabe
     *                     (z.B. um das {@code /settings}-Menü wieder zu öffnen)
     */
    void promptNameInput(@NotNull Player player, @Nullable Consumer<NameChangeResult> onComplete);

    /**
     * Startet die interaktive Chat-Eingabe zum Ändern des eigenen Prefixes.
     *
     * @param player     der Spieler
     * @param onComplete optionaler Callback nach Abschluss oder Abbruch der Eingabe
     */
    void promptPrefixInput(@NotNull Player player, @Nullable Consumer<NameChangeResult> onComplete);

    /**
     * Bricht eine laufende Chat-Eingabe für den Spieler ab, falls aktiv.
     */
    void cancelInput(@NotNull UUID uuid);

    /**
     * Prüft, ob der Spieler sich gerade in einer Chat-Eingabe von CustomName befindet.
     */
    boolean isAwaitingInput(@NotNull UUID uuid);

    // ==================================================================
    //  FARBEN / PRESETS & HILFSMETHODEN
    // ==================================================================

    /**
     * Liefert alle in der {@code config.yml} konfigurierten Farb-Presets.
     */
    @NotNull List<ColorPreset> getColorPresets();

    /**
     * Liefert alle Farb-Presets, für die der angegebene Spieler die nötige Permission besitzt.
     */
    @NotNull List<ColorPreset> getAvailableColorPresets(@NotNull Player player);

    /**
     * Wendet ein {@link ColorPreset} auf den Spieler an (ersetzt {@code <player>} automatisch).
     */
    @NotNull NameChangeResult applyColorPreset(@NotNull Player player,
                                               @NotNull ColorPreset preset,
                                               boolean checkPermissions);

    /**
     * Prüft, ob ein MiniMessage-/Legacy-String syntaktisch gültig ist.
     */
    boolean isValidFormat(@NotNull String input);

    /**
     * Prüft, ob eine Eingabe für den echten Spielernamen als Nickname zählt
     * (d.h. der reine Text ohne Formatierung weicht vom Spielernamen ab).
     */
    boolean isNickname(@NotNull String realPlayerName, @NotNull String input);

    /**
     * Aktualisiert Displayname und Tablisten-Name eines Online-Spielers sofort (Folia-sicher).
     */
    void refreshPlayer(@NotNull Player player);
}
