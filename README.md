# CustomName v2

Custom Names **und Prefixe** mit vollem MiniMessage-, Folia- und **Developer-API**-Support (z.B. zur Integration in ein `/settings`-Plugin).

## Befehle

| Befehl | Beschreibung | Permission |
|---|---|---|
| `/customname` | Öffnet das GUI | `customname.use` |
| `/customname <MiniMessage>` | Setzt den Namen | `customname.use` / `customname.nick` |
| `/customname reset` | Name zurücksetzen | `customname.use` |
| `/customname set <Spieler> <Name>` | Namen eines anderen setzen | `customname.others` |
| `/customname reset <Spieler>` | Namen eines anderen zurücksetzen | `customname.others` |
| `/customname reload` | Configs neu laden | `customname.admin` |
| `/prefix` | Öffnet das GUI | `customname.prefix.use` |
| `/prefix <MiniMessage>` | Setzt das eigene Prefix | `customname.prefix.use` |
| `/prefix reset` | Entfernt das eigene Prefix | `customname.prefix.use` |
| `/prefix set <Spieler> <Prefix>` | Prefix eines anderen setzen | `customname.prefix.others` |
| `/prefix reset <Spieler>` | Prefix eines anderen entfernen | `customname.prefix.others` |
| `/prefix reload` | Configs neu laden | `customname.admin` |

### Beispiel

```
/prefix <b><gradient:#7688FF:#9584FF><shadow:#183931:1>Gooner</shadow></gradient></b>
```

Das Prefix wird vor dem Namen in Chat-Anzeigenamen und Tab-Liste gesetzt.
`<shadow>` benötigt Minecraft **1.21.4+** (Adventure 4.18+). Auf älteren
Servern wird der Tag automatisch entfernt, statt als Text angezeigt zu werden.

---

## Developer API (z.B. für ein `/settings`-Plugin)

`CustomName` registriert beim Start automatisch eine `CustomNameAPI` im **Bukkit `ServicesManager`** (und stellt außerdem Bukkit-Events bereit).

### 1. Abhängigkeit einbinden

**`plugin.yml` deines Settings-Plugins:**
```yaml
softdepend: [CustomName]
```

**`pom.xml` (lokal installiert via `mvn clean install` oder über JitPack):**
```xml
<dependency>
    <groupId>mrzitrrone</groupId>
    <artifactId>CustomName</artifactId>
    <version>1.0.0</version>
    <scope>provided</scope>
</dependency>
```

### 2. API abrufen

```java
import mrzitrrone.api.CustomNameAPI;
import mrzitrrone.api.NameChangeResult;

CustomNameAPI api = CustomNameAPI.get();
if (api == null) {
    // CustomName ist nicht installiert / geladen
    return;
}
```

### 3. Beispiele für dein `/settings`-Plugin

#### A) Im `/settings`-GUI das CustomName-Menü öffnen (mit Zurück-Button!)
Wenn ein Spieler in `/settings` auf „Namen bearbeiten“ klickt, öffnet sich das CustomName-GUI inkl. **Zurück-Button** (`gui.items.back`), der wieder zurück in dein Settings-GUI führt:

```java
// Öffnet das komplette CustomName-Menü; "Zurück" (oder Abschluss einer Aktion) öffnet wieder dein Settings-GUI:
api.openNameEditor(player, p -> settingsGui.open(p));

// Oder direkt die Farb-Auswahl öffnen:
api.openColorSelector(player, p -> settingsGui.open(p));
```

#### B) Eigene Chat-Eingabe direkt aus deinem `/settings`-GUI starten
Wenn dein `/settings`-Plugin ein eigenes Item hat und nur die Chat-Eingabe von CustomName nutzen möchte:

```java
api.promptNameInput(player, result -> {
    // Wird nach der Eingabe (oder bei "cancel") Folia-sicher im Spieler-Kontext aufgerufen:
    settingsGui.open(player);
});

// Analog für Prefixe:
api.promptPrefixInput(player, result -> settingsGui.open(player));
```

#### C) Namen oder Prefix direkt per Code ändern (mit Validierung & Permissions)
```java
// Prüft Format, Max-Länge, Wortfilter und Permissions (customname.use / customname.nick)
NameChangeResult result = api.editPlayerName(player, "<gradient:#7688FF:#9584FF>" + player.getName() + "</gradient>", true);

if (result.isSuccess()) {
    player.sendMessage(result.message()); // fertige Nachricht aus messages.yml
} else {
    // Mögliche Status-Werte: NO_PERMISSION, INVALID_FORMAT, TOO_LONG, BLOCKED_WORD, FEATURE_DISABLED, CANCELLED
    if (result.message() != null) {
        player.sendMessage(result.message());
    }
}

// Ohne Permission-Check direkt setzen (auch für Offline-Spieler per UUID möglich):
api.setCustomName(player, "<rainbow>" + player.getName() + "</rainbow>", false);

// Namen oder Prefix zurücksetzen:
api.resetCustomName(player);
api.resetPrefix(player.getUniqueId());
```

#### D) Aktuellen Namen, Vorschau & Farb-Presets für eigene Settings-Items auslesen
```java
Component fullPreview = api.getDisplayNameComponent(player); // Prefix + Name (z.B. für Lore in /settings)
String rawName = api.getRawCustomName(player.getUniqueId()); // MiniMessage-String oder null
boolean hasName = api.hasCustomName(player.getUniqueId());

// Alle verfügbaren Farben aus der config.yml für ein eigenes Menü auslesen:
for (ColorPreset preset : api.getAvailableColorPresets(player)) {
    api.applyColorPreset(player, preset, true);
}
```

### 4. Events (Bukkit Event-System)

Alle Events sind `Cancellable` und Folia-/Async-kompatibel:

* `CustomNameChangeEvent` – wird beim Setzen/Ändern eines Namens gefeuert (`getNewRawName()`, `setNewRawName(...)`, `isNick()`)
* `CustomNameResetEvent` – wird beim Zurücksetzen eines Namens gefeuert
* `CustomPrefixChangeEvent` – wird beim Setzen oder Entfernen eines Prefixes gefeuert (`isReset()`, `setNewRawPrefix(...)`)

---

## GUI

* Haupt-GUI standardmäßig **6 Reihen** (`gui.rows`).
* **Vorschau-Item**: Slot und Material frei einstellbar unter `gui.items.preview`
  (ebenso im Farb-Menü unter `color-menu.preview`).
* **Zurück-Button**: `gui.items.back` (erscheint automatisch, wenn das Menü über `CustomNameAPI#openNameEditor(player, callback)` geöffnet wurde).
* **Schließen-Button**: `gui.items.close` (Slot/Material/Name konfigurierbar).
* **Keine fest einprogrammierten Item-Beschreibungen mehr** – Lore kommt zu 100 %
  aus der `config.yml`. Leere `lore: []` = gar keine Lore. Zusätzliche
  Vanilla-Tooltips (Attribute etc.) werden ausgeblendet.
* Jeder Button hat `enabled`, `slot`, `material`, `name`, `lore`, `glow`.

### Farben ergänzen

Im Selector-GUI (`color-menu.colors`) können beliebig viele Farben ergänzt werden:

```yaml
color-menu:
  colors:
    - name: '<gradient:#7688FF:#9584FF>Gooner</gradient>'
      material: AMETHYST_SHARD
      format: '<b><gradient:#7688FF:#9584FF><shadow:#183931:1><player></shadow></gradient></b>'
      slot: 22          # optional, sonst automatische Platzierung
      permission: ''    # optional
      lore: []          # optional
```

`<player>` wird durch den Spielernamen ersetzt.

### Platzhalter in GUI-Texten

`<player>`, `<name>`, `<prefix>`, `<raw_name>`, `<raw_prefix>`, `<preview>`

## PlaceholderAPI

`%customname_name%`, `%customname_nameonly%`, `%customname_raw%`,
`%customname_prefix%`, `%customname_prefix_raw%`, `%customname_hasprefix%`,
`%customname_isnick%`

## Folia

Alle Aufgaben laufen über `SchedulerUtil` (GlobalRegionScheduler /
EntityScheduler / AsyncScheduler auf Folia, klassischer BukkitScheduler
auf Paper/Spigot). Dateien werden asynchron gespeichert.

## Build

```
mvn clean install
```

Benötigt JDK 21 (Paper API 1.21.4). Mit `mvn clean install` liegt das Plugin anschließend sowohl in `target/` als auch im lokalen Maven-Repository für andere Plugins (z.B. dein `/settings`-Plugin) bereit.
