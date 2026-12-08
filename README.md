# CustomName v2

Custom Names, **Gradient-Creator (Dialog 1.21.6+ / Anvil Fallback)**, separates **`/nick`-System** und **`/prefix`** mit vollem MiniMessage-, Folia- und **Developer-API**-Support (z.B. für `/settings`-Plugins).

---

## Befehle (ohne Tab-Complete!)

Alle Hauptbefehle (`/customname`, `/prefix`, `/nick`) schlagen **keine** Tab-Completions vor.

| Befehl | Beschreibung | Permission |
|---|---|---|
| `/customname` | Öffnet das **3-Reihen Haupt-GUI** | `customname.use` |
| `/customname <MiniMessage>` | Setzt deine Namensfarbe (eigener Name muss enthalten sein!) | `customname.use` |
| `/customname reset` | Eigene Namensfarbe zurücksetzen | `customname.use` |
| `/customname set <Spieler> <Format>` | Format eines anderen setzen | `customname.others` |
| `/customname reset <Spieler>` | Format eines anderen zurücksetzen | `customname.others` |
| `/customname reload` | Configs neu laden | `customname.admin` |
| `/nick <Name>` | Ändert deinen Namen (**keine Farben erlaubt** – übernimmt deine `/customname`-Farbe automatisch!) | `customname.nick` |
| `/nick reset` / `/unnick` | Setzt deinen Nickname zurück (Farbe bleibt erhalten) | `customname.nick` |
| `/prefix <MiniMessage>` | Setzt dein eigenes Prefix (nur per Befehl, nicht im GUI) | `customname.prefix.use` |
| `/prefix reset` | Entfernt dein eigenes Prefix | `customname.prefix.use` |
| `/prefix set <Spieler> <Prefix>` | Prefix eines anderen setzen | `customname.prefix.others` |
| `/prefix reset <Spieler>` | Prefix eines anderen entfernen | `customname.prefix.others` |

### Beispiel: Zusammenspiel von `/customname` & `/nick`

1. Du färbst deinen Namen:
   ```
   /customname <gradient:#EE2466:#CFB1B9>MrZitrrone</gradient>
   ```
   *(Hinweis: `/customname` ist kein Nick-Befehl – dein echter Name muss darin stehen.)*
2. Danach änderst du mit entsprechender Permission deinen Nicknamen (ohne Farbcodes):
   ```
   /nick Zitrone
   ```
   -> `Zitrone` wird **automatisch** mit `<gradient:#EE2466:#CFB1B9>Zitrone</gradient>` angezeigt!

---

## Überarbeitetes GUI-System & Sounds

Bei jedem Button-Klick ertönt der **Wooden-Button-On** Sound (`BLOCK_WOODEN_BUTTON_CLICK_ON`), bei ungültigen Eingaben der **Villager-No** Sound (`ENTITY_VILLAGER_NO`).

1. **Hauptmenü (`/customname` – 3 Reihen)**
   * **Reihe 2, Slot 11 (`BLUE_DYE`)**: Öffnet den **Color Picker** (alle fertigen Farben aus `color-menu.colors`).
   * **Reihe 2, Slot 15 (`OAK_SIGN`)**: Öffnet das **4-Reihen Farbverlauf-Menü**.
   * *Kein Prefix-Item im GUI (`/`prefix läuft rein über den Befehl).*

2. **Farbverlauf-Menü (4 Reihen)**
   * **Reihe 2, Slot 11 & Slot 15 (2x `OAK_SIGN`)**: Auswahl für **Farbe #1** und **Farbe #2**.
   * **Ab Minecraft 1.21.6+**: Klick auf ein Schild öffnet einen nativen **Minecraft-Dialog** zur Eingabe des Hex-Codes (z.B. `#FF0000`) mit **Save**-Button.
   * **Unter Minecraft 1.21.6**: Klick öffnet automatisch ein **Anvil-GUI**:
     * **Slot 1 (links)**: `PAPER`
     * **Slot 2 (Mitte)**: `NAME_TAG`
     * **Slot 3 (Ergebnis)**: `LIME_STAINED_GLASS_PANE` bei gültigem Hex-Code (`#RRGGBB`), ansonsten `RED_STAINED_GLASS_PANE` (+ Villager-No Sound beim Klicken).

---

## Developer API (z.B. für dein `/settings`-Plugin)

`CustomName` registriert beim Start automatisch eine `CustomNameAPI` im **Bukkit `ServicesManager`**.

```java
CustomNameAPI api = CustomNameAPI.get();
if (api != null) {
    // Öffnet das 3-Row CustomName-Menü inkl. "Zurück"-Button zurück in dein /settings-GUI:
    api.openNameEditor(player, p -> settingsGui.open(p));

    // Oder direkt den Color Picker / das 4-Row Gradient-Menü öffnen:
    api.openColorSelector(player, p -> settingsGui.open(p));
    api.openGradientCreator(player, p -> settingsGui.open(p));

    // Namen, Nick oder Prefix programmatisch bearbeiten:
    api.editPlayerName(player, "<gradient:#EE2466:#CFB1B9>" + player.getName() + "</gradient>", true);
    api.editPlayerNick(player, "Zitrone", true);
    api.editPlayerPrefix(player, "<b><gradient:#7688FF:#9584FF>Gooner</gradient></b>", true);
}
```

### Events (`mrzitrrone.api.event`)
* `CustomNameChangeEvent`
* `CustomNameResetEvent`
* `CustomNickChangeEvent`
* `CustomPrefixChangeEvent`

---

## PlaceholderAPI

`%customname_name%`, `%customname_nameonly%`, `%customname_raw%`, `%customname_nick%`,
`%customname_prefix%`, `%customname_prefix_raw%`, `%customname_hasprefix%`, `%customname_isnick%`

## Build

```
mvn clean install
```

Benötigt JDK 21 (kompiliert gegen Paper API 1.21.8 für nativen 1.21.6+ Dialog-Support, abwärtskompatibel auf 1.21.x Servern durch automatischen Anvil-Fallback).
