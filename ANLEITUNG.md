# Create: Third-Rail-Systems – Anleitung für den Start

Diese Mod fügt Create (Minecraft 1.20.1, Forge, Create 6) **Stromschienen** in drei Bauarten hinzu – seitlich bestrichen (wie die Hamburger S-Bahn), von unten bestrichen (wie die Berliner S-Bahn) und von oben bestrichen (wie London oder New York) –, dazu passende Drehgestelle mit Schleifschuhen und Bahnhofs-Deko.

Die Stromschiene ist ein Item, das du auf **bereits gebaute Create-Gleise** legst, egal welcher Gleistyp.

---

## 1. Einmalig installieren

1. **IntelliJ IDEA Community Edition** herunterladen und installieren (kostenlos):
   https://www.jetbrains.com/idea/download/ → unten „Community Edition“.
2. Sonst nichts. Java 17 und alle Minecraft-Dateien lädt das Projekt beim ersten Öffnen selbst herunter.

## 2. Projekt öffnen

1. Die ZIP-Datei entpacken, z. B. nach `Dokumente/create-third-rail-systems`.
2. IntelliJ starten → **Open** → den entpackten Ordner `create-third-rail-systems` auswählen (den Ordner, in dem `build.gradle` liegt).
3. Falls gefragt wird „Trust project?“ → **Trust Project**.
4. Jetzt warten. Unten rechts läuft ein Ladebalken („Gradle sync“). Beim ersten Mal dauert das **5–15 Minuten**, weil Minecraft heruntergeladen und vorbereitet wird. Danach geht es schnell.

## 3. Minecraft mit der Mod starten

1. Rechts am Rand auf das **Elefanten-Symbol (Gradle)** klicken.
2. Aufklappen: `create-third-rail-systems` → `Tasks` → `mod development` → **runClient** doppelklicken.
3. Minecraft startet mit Create und deiner Mod. Neue Welt im Kreativmodus anlegen.
4. Alles aus der Mod findest du im eigenen Kreativ-Reiter **„Create: Third-Rail-Systems“** (Symbol: Stromschiene). Falls er nicht auf der ersten Seite ist: mit den Pfeilen oben im Kreativ-Inventar weiterblättern.

Zum Beenden einfach Minecraft schließen.

## 4. Die fertige .jar-Datei bauen (für CurseForge, Server, Freunde)

Im Gradle-Fenster: `Tasks` → `build` → **build** doppelklicken.
Die fertige Mod liegt danach in `build/libs/create-third-rail-systems-1.20.1-0.15.0.jar`.
Die kommt zusammen mit Create in den `mods`-Ordner.

## 5. Benutzung im Spiel

Nimm eine **Stromschiene** in die Hand. Über der Hotbar steht immer, was du gerade tun kannst.

### Die drei Bauarten

| Item | Aufbau | Vorbild |
|---|---|---|
| **Stromschiene (seitlich bestrichen)** | Schiene mit weißer Haube, Schuh drückt von der Gleisseite gegen die blanke Fläche | S-Bahn Hamburg |
| **Stromschiene (von unten bestrichen)** | Schiene hängt kopfüber an einem Ausleger, oben und außen abgedeckt, Schuh drückt von unten | S-Bahn Berlin, U-Bahn Hamburg |
| **Stromschiene (von oben bestrichen)** | Schiene steht auf Isolatoren, darüber ein Schutzbrett, Schuh gleitet oben drauf | London, New York |

- Alle drei werden **genau gleich verlegt** (siehe Tabelle unten) und haben automatische Auflaufschrägen: seitlich bestrichen biegt nach außen weg, von unten bestrichen biegt nach oben, von oben bestrichen nach unten. So kommt der Schuh jeweils sanft auf die Schiene.
- **Umwandeln:** Eine Stromschiene einzeln in die Werkbank legen macht daraus die nächste Bauart (seitlich → von unten → von oben → seitlich).
- Legst du eine andere Bauart über eine vorhandene Stromschiene, wird die alte ersetzt und du bekommst sie zurück. Verschiedene Bauarten gehen **nicht ineinander über**: Wo sie aneinanderstoßen, bekommt jede ihre eigene Auflaufschräge.
- Die Abdeckung (bzw. das Schutzbrett) lässt sich bei allen drei Bauarten wie Copycat-Blöcke gestalten.

| Aktion | Was passiert |
|---|---|
| **Shift + Mausrad** | Seite wechseln (A ↔ B). Das gelbe Vorschau-Kästchen springt auf die andere Gleisseite. |
| **Rechtsklick auf ein Gleis** | Anfang setzen |
| **Nochmal Rechtsklick** auf dasselbe Gleis weiter vorne/hinten | Ende setzen, die Stromschiene wird verlegt. Vorher siehst du die Vorschau: **grün** = passt, **rot** = geht nicht (Grund steht über der Hotbar). |
| **Shift + Rechtsklick in die Luft** | Gesetzten Anfang verwerfen |
| **Shift + Rechtsklick auf ein Gleis** | Stromschiene an diesem Block entfernen (du bekommst das Item zurück) |
| **Auf eine Kurve zielen** | Gelbe Linien zeigen, wo die Stromschiene auf der ganzen Kurve liegen würde. Mit Shift+Mausrad Seite wechseln. Grau = dort liegt schon eine. |
| **Rechtsklick auf eine Kurve** | Die **ganze Kurve** bekommt eine Stromschiene (verbraucht etwa 1 Item pro Block Kurvenlänge) |
| **Shift + Rechtsklick auf eine Kurve** | Stromschiene von der Kurve entfernen (Linien werden rot, solange Shift gedrückt ist) |

### Abdeckung gestalten (wie Copycat-Blöcke)

| Aktion | Was passiert |
|---|---|
| **Block in die Hand nehmen** (z. B. Beton, Eisenblock, Holz) und **auf die Abdeckung zielen** | Hellblauer Umriss um das Stück, über der Hotbar steht ein Hinweis |
| **Rechtsklick** | Dieses Stück bekommt die Abdeckung im Aussehen des Blocks |
| **Shift + Rechtsklick** | Der **ganze zusammenhängende Abschnitt** (bis zu den Auflaufschrägen, inkl. Kurven) |
| **Create-Schraubenschlüssel**, Rechtsklick / Shift + Rechtsklick | Zurück zur weißen Standard-Abdeckung |

- Erlaubt sind volle, einfache Blöcke (keine Truhen, Treppen, Glasscheiben usw.).
- Der Block wird dabei **nicht verbraucht**, er dient nur als Vorlage.
- Seite A und B lassen sich unterschiedlich gestalten.

### S-Bahn-Drehgestell (mit Stromabnehmern)

- Vier Varianten: **„S-Bahn-Drehgestell (Stromabnehmer seitlich)“**, **„… (Stromabnehmer von unten)“**, **„… (Stromabnehmer von oben)“** – passend zu den drei Stromschienen – und **„S-Bahn-Drehgestell (ohne Stromabnehmer)“** für Wagen ohne Stromabnehmer.
- Ein normales **Create-Drehgestell** setzen (klein oder groß) und mit dem **Create-Schraubenschlüssel** anklicken, bis über der Hotbar der gewünschte Name steht.
- **Mit Steam 'n' Rails** geht es bequemer über dessen **Drehgestell-Menü**: Dort gibt es die Kategorie **„Third-Rail-Systems“** mit allen vier Varianten (der kleine Pfeil im Symbol zeigt, von wo der Schuh an die Schiene drückt).
- Die Varianten mit Stromabnehmer haben **auf beiden Seiten Schleifschuhe**, die genau an der Kontaktfläche der passenden Stromschiene anliegen – egal auf welcher Seite die Stromschiene liegt.
- Gibt es bisher nur in der kleinen Größe (ein großes Drehgestell wird beim Umschalten automatisch klein).
- Bisher **nur Optik**.

### Stromabnehmer (Deko)

- Den **Stromabnehmer** an die **Seitenfläche eines Drehgestells** setzen, bevor der Zug zusammengebaut wird. Er dreht sich automatisch nach außen.
- Er sitzt dann einen Block über dem Gleis neben dem Drehgestell, und sein Schleifschuh liegt genau an der Kontaktfläche der Stromschiene an (auf der Seite, auf der du ihn angebracht hast).
- Bisher **nur Optik**: Der Zug fährt auch ohne Stromschiene.
- Passt bisher nur zur **seitlich bestrichenen** Stromschiene. Für die anderen Bauarten nimm die passenden S-Bahn-Drehgestelle.
- Rezept: **Andesitlegierung + Eisenblech + Kupferblech** ergibt 2 Stromabnehmer.

### Bahnhofs-Deko

Alles neutral gestaltet (keine echten Firmenlogos).

| Block | Setzen | Rezept |
|---|---|---|
| **Warnschild Stromschiene** („1200 V“ mit Warndreieck) | Seitenfläche einer Wand, Mauer oder eines Zauns anklicken | Eisenblech + gelber + schwarzer Farbstoff → 4 |
| **Fahrkartenautomat** (2 Blöcke hoch) | Vorderseite zeigt zu dir, Rückseite an die Wand | Eisenbleche, Glasscheibe, Andesitgehäuse, Redstone |
| **Snackautomat** / **Getränkeautomat** (2 Blöcke hoch) | wie oben | Eisenbleche, Glasscheiben, Andesitgehäuse, roter bzw. blauer Farbstoff |
| **Mülleimer** (am Mast) | Vorderseite zeigt zu dir | 2× Eisenblech + Welle |
| **Abfalltrennstation** (Papier / Verpackung / Restmüll) | Vorderseite zeigt zu dir | 3× Eisenblech + blauer, gelber, grauer Farbstoff |
| **Standaschenbecher** | frei stehend | Eisenblech + Welle + Eisengitter |
| **Wandaschenbecher** | Seitenfläche einer Wand anklicken | Eisenblech + Eisengitter → 2 |

- Die Auflaufschrägen haben jetzt außen einen **gelb-schwarzen Warnanstrich**.
- Die Automaten werden wie Türen als Ganzes gesetzt und abgebaut (oben braucht es einen freien Block).

### Allgemein

- Ein Item reicht für einen Gleisblock. Im Kreativmodus kostet es nichts.
- Bis zu 64 Blöcke auf einmal. Längere Strecken einfach in mehreren Abschnitten verlegen.
- Wird das Gleis abgebaut, fällt die Stromschiene als Item heraus.
- Rezept: **2× Eisenblech + 1× Andesitlegierung + 1× weißer Farbstoff** ergibt 8 Stromschienen (seitlich bestrichen), die du in der Werkbank in die anderen Bauarten umwandeln kannst.

**Stand dieser Version (0.15.0):**

- Funktioniert auf **geraden, diagonalen und gebogenen** Gleisen. Gerade Stücke verlegst du mit Anfang/Ende, Kurven mit einem Klick.
- **Steam 'n' Rails:** Auf dessen normalspurigen Gleisen (alle Holz-/Stein-Varianten) funktioniert alles. Auf **Breitspur, Schmalspur und Monorail** lässt sich keine Stromschiene setzen (Meldung über der Hotbar), weil sie dort nicht passt.
- **Auflaufschrägen kommen automatisch:** Wo eine Stromschiene endet und auf derselben Seite nicht weitergeht, biegt sie auf etwa einem Block weg (je nach Bauart nach außen, oben oder unten). Willst du eine Unterbrechung (Weiche, Bahnübergang), lass einfach ein paar Gleisblöcke frei – beide Enden bekommen ihre Schräge.
- **A und B bei Kurven:** Die Buchstaben bedeuten bei Kurven nicht zwingend dieselbe Seite wie auf dem geraden Stück davor. Verlass dich auf die gelbe Vorschau und wechsle mit Shift+Mausrad, bis sie auf der richtigen Seite liegt.
- Lege die Stromschiene wie beim Vorbild auf die **vom Bahnsteig abgewandte Seite**, sonst ragt sie in die Bahnsteigkante.
- Ihre Oberkante liegt knapp unter dem Block neben dem Drehgestell. Dort soll später der Stromabnehmer sitzen.
- Bisher ist sie **nur Optik**. Züge fahren auch ohne sie.

---

## Wo ist was?

| Datei / Ordner | Was steckt drin |
|---|---|
| `gradle.properties` | Name, Version, Autor der Mod und Versionen von Forge/Create |
| `src/main/java/com/thirdrailsystems/` | Der Java-Code (gut kommentiert) |
| `…/ThirdRailSystems.java` | Hauptklasse, wird beim Spielstart geladen |
| `…/ThirdRailItem.java` | Das Stromschienen-Item |
| `…/ThirdRailPath.java` | Prüft, ob zwischen Anfang und Ende ein durchgehendes Gleis liegt; Abstand der Halterungen |
| `…/CommonEvents.java` | Server: Entfernen, Abbauen, Aufräumen |
| `…/data/ThirdRailSavedData.java` | Speichert, wo Stromschienen liegen (im Weltordner) |
| `…/network/` | Nachrichten zwischen Spieler und Server |
| `…/network/CurveRailPacket.java` | Stromschiene auf eine Kurve legen/entfernen (Server prüft und zieht Items ab) |
| `…/client/` | Alles, was nur beim Spieler läuft: Shift+Mausrad, Vorschau, Zeichnen |
| `…/client/CurveGeometry.java` | Rechnet aus, wo die Stromschiene entlang einer Kurve liegt |
| `…/client/ThirdRailEnds.java` | Findet die Enden, an denen eine Auflaufschräge hingehört |
| `…/RailGeometry.java`, `…/RailSections.java` | Wo die Enden liegen und welche Stücke zu einem Abschnitt gehören |
| `…/network/SetCoverPacket.java` | Abdeckung gestalten (welche Blöcke erlaubt sind, steht in `isValidCover`) |
| `…/client/CoverRetexturer.java` | Legt die Textur des gewählten Blocks auf die Abdeckung |
| `…/client/CoverPicker.java` | Erkennt, auf welche Abdeckung du schaust |
| `…/CurrentCollectorBlock.java`, `…/ModBlocks.java` | Der Stromabnehmer-Block (Form, Ausrichtung beim Setzen) und alle Deko-Blöcke |
| `…/RailType.java` | Die drei Bauarten (seitlich, von unten, von oben) und ihre Umrisse |
| `…/bogey/ModBogeyStyles.java` | Meldet die vier S-Bahn-Drehgestelle als Stile bei Create an |
| `…/compat/RailwaysCompat.java` | Trägt sie (nur wenn Steam 'n' Rails installiert ist) in dessen Drehgestell-Menü ein |
| `…/client/bogey/` | Zeichnet das S-Bahn-Drehgestell (normal und über Flywheel) |
| `…/deco/` | Deko-Blockarten: an der Wand (`WallDecoBlock`), frei stehend (`StandingDecoBlock`), 2 Blöcke hoch (`TallDecoBlock`) |
| `…/ModCreativeTab.java` | Der eigene Kreativ-Reiter und die Reihenfolge der Sachen darin |
| `tools/generate_deco.py` | Zeichnet Texturen und baut Modelle der Deko (wird von `generate_resources.py` mit ausgeführt) |
| `src/main/resources/assets/create_third_rail_systems/` | Aussehen: Modelle, Texturen, Namen (de/en) |
| `src/main/resources/data/` | Rezept |
| `tools/generate_resources.py` | Erzeugt alle Modelle neu, falls du Maße/Farben ändern willst |

**Kleine Dinge selbst ändern:**

- **Name im Spiel:** `src/main/resources/assets/create_third_rail_systems/lang/de_de.json`
- **Farben der Stromschiene:** die Textur `textures/block/third_rail.png` mit einem Bildprogramm bearbeiten (jede 4 Pixel breite Spalte ist ein Bauteil: Schiene, Kontaktfläche, Abdeckung, Isolator, Schwelle).
- **Lizenz:** MIT (Datei `LICENSE`, Eintrag `mod_license` in `gradle.properties`). Wird automatisch mit in die .jar gepackt.

## Wenn etwas nicht klappt

- **Gradle sync schlägt fehl:** Internetverbindung prüfen, dann im Gradle-Fenster oben auf das **Neu-laden-Symbol** (Pfeile im Kreis) klicken.
- **Minecraft stürzt ab:** Im unteren IntelliJ-Fenster („Run“) steht der Fehler. Kopiere die roten Zeilen und schick sie an Claude.
- **Stromschiene unsichtbar oder lila-schwarz kariert:** Im Run-Fenster nach Zeilen mit `create_third_rail_systems` oder `Unable to load model` suchen und an Claude schicken.
- **Abstand der Halterungen ändern:** In `ThirdRailPath.java` die Zahlen bei `BRACKET_SPACING_STRAIGHT` (gerade), `BRACKET_SPACING_DIAGONAL` (diagonal) und `CURVE_BRACKET_SPACING` (Kurven) anpassen.
- **Aussehen der Automaten/Schilder ändern:** Entweder die PNGs in `assets/create_third_rail_systems/textures/block/deco/` direkt mit einem Bildprogramm bearbeiten (32×32 Pixel), oder die Zeichenfunktionen in `tools/generate_deco.py` anpassen. Achtung: Das Skript überschreibt beim nächsten Lauf von Hand bearbeitete PNGs.
- **Drehgestell-Form ändern:** In `tools/generate_resources.py` die Liste `BOGEY_PARTS` (eckige Teile) und `BOGEY_ROUND` (runde Teile wie Motoren, Federn) bzw. `bogey_wheels_obj` (Räder) anpassen und das Skript neu ausführen.
- **Stromabnehmer-Form ändern:** In `tools/generate_resources.py` die Liste `PICKUP_PARTS` anpassen und das Skript neu ausführen.
- **Form einer Bauart ändern:** In `tools/generate_resources.py` steht im Abschnitt `RAIL_TYPES` je Bauart, aus welchen Teilen Schiene, Abdeckung und Halter bestehen und wie sich die Auflaufschräge bewegt. Die passenden Schleifschuhe stehen in `BOGEY_SHOES`. Nach dem Ändern das Skript neu ausführen.
- **Form der Auflaufschräge ändern:** In `tools/generate_resources.py` die Werte `RAMP_LEN` (Länge), `RAMP_SHIFT` (wie weit sie nach außen biegt) und `RAMP_COVER_DROP` ändern und das Skript neu ausführen.
