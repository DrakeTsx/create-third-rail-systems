"""
Erzeugt Texturen, Modelle und Daten für die Bahnhofs-Deko:
  - Warnschild "1200 V" (an Wände/Zäune)
  - Fahrkartenautomat (2 Blöcke hoch)
  - Snackautomat und Getränkeautomat (je 2 Blöcke hoch)

Wird automatisch von generate_resources.py mit ausgeführt. Alle Designs sind neutral gehalten
(keine Logos oder Namen echter Verkehrsunternehmen).

Koordinaten der Modelle in Pixeln (0..16). Die Vorderseite zeigt nach Norden (z = 0),
die Rückseite liegt an der Wand (z = 16). Der Blockstate dreht das Modell in die anderen Richtungen.
"""
import io
import json
import os

from PIL import Image, ImageDraw

MOD = "create_third_rail_systems"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", MOD)
DATA = os.path.join(ROOT, "data")


# ---------------------------------------------------------------------------
# Hilfsfunktionen
# ---------------------------------------------------------------------------
def write(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    mode = "wb" if isinstance(content, bytes) else "w"
    with open(path, mode, **({} if mode == "wb" else {"encoding": "utf-8", "newline": "\n"})) as f:
        f.write(content)


def write_json(path, data):
    write(path, json.dumps(data, indent=2, ensure_ascii=False) + "\n")


def merge_json(path, update, list_key=None):
    """Ergänzt eine bestehende JSON-Datei (Sprachdateien, Tags), statt sie zu überschreiben."""
    data = {}
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
    if list_key:
        values = data.setdefault(list_key, [])
        for v in update.get(list_key, []):
            if v not in values:
                values.append(v)
        for k, v in update.items():
            if k != list_key:
                data[k] = v
    else:
        data.update(update)
    write_json(path, data)


def png(img):
    b = io.BytesIO()
    img.save(b, format="PNG")
    return b.getvalue()


def tex(name, img):
    write(os.path.join(ASSETS, "textures", "block", "deco", name + ".png"), png(img))
    return f"{MOD}:block/deco/{name}"


# Kleine Pixelschrift (3x5) für Ziffern und ein paar Buchstaben
FONT = {
    "0": ["111", "101", "101", "101", "111"], "1": ["010", "110", "010", "010", "111"],
    "2": ["111", "001", "111", "100", "111"], "V": ["101", "101", "101", "101", "010"],
    " ": ["000", "000", "000", "000", "000"],
}


def text(draw, x, y, s, color):
    for ch in s:
        for row, line in enumerate(FONT[ch]):
            for col, c in enumerate(line):
                if c == "1":
                    draw.point((x + col, y + row), fill=color)
        x += 4


def noise(img, amount=6, seed=1):
    """Leichtes Rauschen, damit Flächen nicht wie Plastik aussehen."""
    px = img.load()
    w, h = img.size
    for x in range(w):
        for y in range(h):
            r, g, b, a = px[x, y]
            d = ((x * 7 + y * 13 + seed * 5) % 5 - 2) * amount // 2
            px[x, y] = (max(0, min(255, r + d)), max(0, min(255, g + d)), max(0, min(255, b + d)), a)
    return img


# Farbfelder (4x4 Pixel) für kleine Bauteile; uv(i) liefert den passenden Ausschnitt
PARTS = [
    (52, 56, 62), (22, 22, 24), (150, 155, 160), (40, 110, 170),   # Anthrazit, Schwarz, Stahl, Blau
    (232, 186, 24), (235, 235, 230), (180, 40, 40), (30, 60, 45),    # Gelb, Weiß, Rot, Dunkelgrün
    (90, 95, 100), (200, 205, 210), (60, 60, 64), (120, 70, 40),     # Grau, Hellgrau, Dunkelgrau, Braun
    (20, 30, 40), (70, 160, 90), (240, 140, 30), (210, 210, 200),    # Glas dunkel, Grün, Orange, Creme
]
ANTHRACITE, BLACK, STEEL, BLUE, YELLOW, WHITE, RED, DKGREEN, GREY, LTGREY, DKGREY, BROWN, GLASS, GREEN, ORANGE, CREAM = range(16)


def parts_texture():
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    for i, c in enumerate(PARTS):
        x, y = (i % 4) * 4, (i // 4) * 4
        d.rectangle([x, y, x + 3, y + 3], fill=c + (255,))
    return img


def uv(i):
    x, y = (i % 4) * 4, (i // 4) * 4
    return [x + 0.5, y + 0.5, x + 3.5, y + 3.5]


def el(frm, to, faces, name=None):
    """Ein Modell-Element. faces: dict Richtung -> (Texturname, uv) oder Farbfeld-Index (int)."""
    out = {}
    for d, spec in faces.items():
        if isinstance(spec, int):
            out[d] = {"uv": uv(spec), "texture": "#parts"}
        else:
            t, u = spec
            out[d] = {"uv": u, "texture": "#" + t}
    e = {"from": frm, "to": to, "faces": out}
    if name:
        e["name"] = name
    return e


def solid(frm, to, color, name=None):
    return el(frm, to, {d: color for d in ("north", "south", "east", "west", "up", "down")}, name)


FULL = [0, 0, 16, 16]


# ---------------------------------------------------------------------------
# Warnschild "1200 V"
# ---------------------------------------------------------------------------
def sign_texture():
    img = Image.new("RGBA", (32, 32), (235, 235, 230, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 31], outline=(40, 40, 40, 255))
    # gelbes Warndreieck mit schwarzem Rand und Blitz (allgemeines Warnzeichen "elektrische Spannung")
    d.polygon([(16, 2), (29, 22), (3, 22)], fill=(28, 28, 30, 255))
    d.polygon([(16, 5), (26, 20), (6, 20)], fill=(232, 186, 24, 255))
    d.polygon([(17, 8), (13, 15), (16, 15), (14, 19), (19, 12), (16, 12), (18, 8)], fill=(28, 28, 30, 255))
    # Schrift "1200 V"
    text(d, 6, 25, "1200 V", (28, 28, 30, 255))
    return img


def warning_sign():
    t = tex("warning_sign", sign_texture())
    side = uv(LTGREY)
    model = {
        "parent": "minecraft:block/block",
        "textures": {"sign": t, "parts": f"{MOD}:block/deco/parts", "particle": t},
        "elements": [
            el([2, 2, 15], [14, 14, 16], {"north": ("sign", FULL), "south": GREY, "east": GREY, "west": GREY,
                                         "up": GREY, "down": GREY}, "Schild"),
        ],
    }
    write_json(os.path.join(ASSETS, "models", "block", "warning_sign.json"), model)
    write_json(os.path.join(ASSETS, "blockstates", "warning_sign.json"), {"variants": {
        f"facing={f}": rot("warning_sign", y) for f, y in FACINGS}})
    write_json(os.path.join(ASSETS, "models", "item", "warning_sign.json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": t}})
    loot("warning_sign")
    return side


FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def rot(model, y, suffix=""):
    m = {"model": f"{MOD}:block/{model}{suffix}"}
    if y:
        m["y"] = y
    return m


def loot(name, lower_only=False):
    pool = {"rolls": 1.0, "bonus_rolls": 0.0,
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}]}
    if lower_only:
        pool["conditions"].append({"condition": "minecraft:block_state_property", "block": f"{MOD}:{name}",
                                   "properties": {"half": "lower"}})
    write_json(os.path.join(DATA, MOD, "loot_tables", "blocks", name + ".json"),
               {"type": "minecraft:block", "pools": [pool]})


# ---------------------------------------------------------------------------
# Fahrkartenautomat
# ---------------------------------------------------------------------------
BODY = (52, 56, 62, 255)
BODY_LIGHT = (70, 75, 82, 255)
DARK = (22, 22, 24, 255)
STEEL_C = (150, 155, 160, 255)


def ticket_front_upper():
    img = Image.new("RGBA", (32, 32), BODY)
    d = ImageDraw.Draw(img)
    # Kopfleiste mit Fahrkarten-Symbol
    d.rectangle([0, 0, 31, 4], fill=(40, 110, 170, 255))
    d.rectangle([13, 1, 19, 3], fill=(235, 235, 230, 255))
    d.point((16, 1), fill=(40, 110, 170, 255))
    d.point((16, 3), fill=(40, 110, 170, 255))
    # großer Touch-Bildschirm mit Rahmen
    d.rectangle([3, 7, 28, 27], fill=DARK)
    d.rectangle([5, 9, 26, 25], fill=(205, 225, 240, 255))
    d.rectangle([5, 9, 26, 11], fill=(40, 110, 170, 255))          # Titelzeile
    for i, c in enumerate([(232, 186, 24), (70, 160, 90), (180, 40, 40), (40, 110, 170)]):
        x = 6 + (i % 2) * 10
        y = 13 + (i // 2) * 6
        d.rectangle([x, y, x + 8, y + 4], fill=c + (255,))            # Auswahl-Kacheln
    d.rectangle([5, 25, 26, 25], fill=(160, 180, 195, 255))
    # Lautsprecher-Schlitze
    for x in range(10, 22, 2):
        d.point((x, 30), fill=DARK)
    return noise(img, 4)


def ticket_front_lower():
    img = Image.new("RGBA", (32, 32), BODY)
    d = ImageDraw.Draw(img)
    # Tastenfeld 3x4
    d.rectangle([3, 2, 13, 15], fill=DARK)
    for r in range(4):
        for c in range(3):
            x, y = 4 + c * 3, 3 + r * 3
            d.rectangle([x, y, x + 1, y + 1], fill=(200, 205, 210, 255))
    d.rectangle([10, 12, 11, 13], fill=(70, 160, 90, 255))           # OK-Taste
    # Münzeinwurf (senkrechter Schlitz) mit Rahmen
    d.rectangle([17, 2, 21, 8], fill=STEEL_C)
    d.rectangle([19, 3, 19, 7], fill=DARK)
    # Geldschein-Einzug (waagerecht) mit grüner Leuchte
    d.rectangle([17, 10, 28, 13], fill=STEEL_C)
    d.rectangle([18, 11, 27, 11], fill=DARK)
    d.point((28, 10), fill=(70, 220, 90, 255))
    # Kartenzahlung (kontaktlos-Feld)
    d.rectangle([23, 2, 28, 8], fill=(90, 95, 100, 255))
    d.arc([24, 3, 27, 7], 300, 60, fill=(235, 235, 230, 255))
    # Fahrkartenausgabe mit Beschriftungsfeld
    d.rectangle([7, 18, 24, 19], fill=(40, 110, 170, 255))
    d.rectangle([7, 20, 24, 27], fill=DARK)
    d.rectangle([9, 22, 22, 22], fill=(60, 60, 64, 255))
    # Sockel
    d.rectangle([0, 30, 31, 31], fill=(40, 42, 46, 255))
    return noise(img, 4, 2)


def body_side(top_band=False):
    img = Image.new("RGBA", (32, 32), BODY)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 1, 31], fill=BODY_LIGHT)                       # Kantenlicht
    d.rectangle([30, 0, 31, 31], fill=(40, 42, 46, 255))
    if top_band:
        d.rectangle([0, 0, 31, 3], fill=(40, 110, 170, 255))
    return noise(img, 4, 3)


def ticket_machine():
    textures = {
        "front_upper": tex("ticket_front_upper", ticket_front_upper()),
        "front_lower": tex("ticket_front_lower", ticket_front_lower()),
        "side": tex("ticket_side", body_side()),
        "parts": f"{MOD}:block/deco/parts",
    }
    textures["particle"] = textures["side"]
    side = ("side", FULL)
    lower = [
        el([1, 0, 4], [15, 16, 16], {"north": ("front_lower", FULL), "south": side, "east": side, "west": side,
                                     "down": DKGREY}, "Gehäuse unten"),
        solid([7.5, 4, 2.5], [12.5, 5.5, 4], STEEL, "Ausgabeschale"),
        solid([3, 8.5, 3], [14, 9.5, 4], STEEL, "Ablage"),
    ]
    upper = [
        el([1, 0, 4], [15, 13, 16], {"north": ("front_upper", FULL), "south": side, "east": side, "west": side},
           "Gehäuse oben"),
        el([0, 13, 2], [16, 16, 16], {"north": BLUE, "south": ANTHRACITE, "east": BLUE, "west": BLUE,
                                      "up": ANTHRACITE, "down": ANTHRACITE}, "Kopf"),
        solid([2, 11, 3], [14, 12, 4], BLACK, "Blendschutz"),
    ]
    double_block("ticket_machine", textures, lower, upper)


# ---------------------------------------------------------------------------
# Verkaufsautomaten (Snacks / Getränke)
# ---------------------------------------------------------------------------
def vending_front(upper, kind):
    body = (36, 36, 40, 255) if kind == "snack" else (225, 228, 232, 255)
    accent = (180, 40, 40, 255) if kind == "snack" else (40, 110, 170, 255)
    img = Image.new("RGBA", (32, 32), body)
    d = ImageDraw.Draw(img)
    # Glasfront links (2/3)
    glass = (20, 30, 40, 255)
    top, bottom = (2, 31) if upper else (0, 17)
    d.rectangle([1, top, 21, bottom], fill=(90, 95, 100, 255))
    d.rectangle([2, top + 1, 20, bottom], fill=glass)
    colors = [(232, 186, 24), (180, 40, 40), (70, 160, 90), (240, 140, 30), (40, 110, 170), (210, 120, 170),
              (235, 235, 230), (120, 70, 40)]
    shelf_rows = range(top + 2, bottom - 3, 7)
    for r, y in enumerate(shelf_rows):
        d.rectangle([2, y + 5, 20, y + 5], fill=(150, 155, 160, 255))  # Fachboden
        for i in range(4):
            c = colors[(r * 3 + i * 5 + (0 if upper else 2)) % len(colors)] + (255,)
            x = 3 + i * 4 + 1
            if kind == "snack":
                d.rectangle([x, y + 1, x + 2, y + 4], fill=c)          # Packung
                d.point((x + 1, y + 2), fill=(255, 255, 255, 255))
            else:
                d.rectangle([x + 1, y, x + 1, y], fill=(200, 205, 210, 255))  # Deckel
                d.rectangle([x, y + 1, x + 2, y + 4], fill=c)          # Flasche
                d.rectangle([x, y + 3, x + 2, y + 3], fill=(235, 235, 230, 255))  # Etikett
    # Spiegelung im Glas
    for i in range(0, 10):
        x, y = 5 + i, bottom - 2 - i * 2
        if top < y < bottom:
            d.point((x, y), fill=(70, 90, 110, 255))
    # rechte Bedienseite
    d.rectangle([22, top, 31, bottom], fill=accent)
    if upper:
        d.rectangle([24, 4, 29, 7], fill=(10, 40, 20, 255))            # Anzeige
        d.rectangle([25, 5, 28, 5], fill=(70, 220, 90, 255))
        for r in range(4):
            for c in range(3):
                d.point((24 + c * 2, 10 + r * 2), fill=(235, 235, 230, 255))  # Wahltasten
        d.rectangle([24, 20, 29, 24], fill=(90, 95, 100, 255))         # Kartenleser
        d.arc([25, 21, 28, 24], 300, 60, fill=(235, 235, 230, 255))
        d.rectangle([26, 27, 27, 30], fill=(22, 22, 24, 255))          # Münzschlitz
    else:
        d.rectangle([24, 3, 29, 7], fill=(22, 22, 24, 255))            # Rückgabefach
        d.rectangle([24, 10, 29, 11], fill=(150, 155, 160, 255))
    if not upper:
        # Ausgabeklappe unten
        d.rectangle([1, 19, 21, 29], fill=(60, 60, 64, 255))
        d.rectangle([3, 21, 19, 27], fill=(22, 22, 24, 255))
        d.rectangle([8, 20, 14, 20], fill=(150, 155, 160, 255))        # Griff
        d.rectangle([0, 30, 31, 31], fill=(30, 30, 32, 255))           # Sockel
    return noise(img, 3, 4 if upper else 5)


def vending_side(kind):
    body = (36, 36, 40, 255) if kind == "snack" else (225, 228, 232, 255)
    accent = (180, 40, 40, 255) if kind == "snack" else (40, 110, 170, 255)
    img = Image.new("RGBA", (32, 32), body)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 2, 31], fill=accent)
    d.rectangle([29, 0, 31, 31], fill=tuple(max(0, c - 20) for c in body[:3]) + (255,))
    return noise(img, 3, 6)


def vending_machine(kind):
    name = f"{kind}_machine"
    textures = {
        "front_upper": tex(f"{kind}_front_upper", vending_front(True, kind)),
        "front_lower": tex(f"{kind}_front_lower", vending_front(False, kind)),
        "side": tex(f"{kind}_side", vending_side(kind)),
        "parts": f"{MOD}:block/deco/parts",
    }
    textures["particle"] = textures["side"]
    side = ("side", FULL)
    cap = RED if kind == "snack" else BLUE
    lower = [
        el([0, 0, 2], [16, 16, 16], {"north": ("front_lower", FULL), "south": side, "east": side, "west": side,
                                     "down": DKGREY}, "Gehäuse unten"),
    ]
    upper = [
        el([0, 0, 2], [16, 15, 16], {"north": ("front_upper", FULL), "south": side, "east": side, "west": side},
           "Gehäuse oben"),
        el([0, 15, 1], [16, 16, 16], {"north": cap, "south": cap, "east": cap, "west": cap,
                                      "up": ANTHRACITE, "down": cap}, "Deckel"),
    ]
    double_block(name, textures, lower, upper)


# ---------------------------------------------------------------------------
# Mülleimer, Abfalltrennstation, Aschenbecher (je 1 Block)
# ---------------------------------------------------------------------------
def perforated(base, hole, seed=7):
    """Lochblech: Grundfarbe mit regelmäßigen Löchern."""
    img = Image.new("RGBA", (16, 16), base)
    d = ImageDraw.Draw(img)
    for x in range(1, 16, 3):
        for y in range(1, 16, 3):
            d.point((x, y), fill=hole)
    return noise(img, 3, seed)


def ash_grid():
    """Gitter oben auf dem Aschenbecher mit etwas Asche darunter."""
    img = Image.new("RGBA", (16, 16), (40, 40, 42, 255))
    d = ImageDraw.Draw(img)
    for i in range(0, 16, 3):
        d.line([(i, 0), (i, 15)], fill=(150, 155, 160, 255))
        d.line([(0, i), (15, i)], fill=(150, 155, 160, 255))
    for (x, y) in ((4, 5), (10, 8), (7, 11), (12, 4)):
        d.point((x, y), fill=(120, 118, 112, 255))                     # Asche
    return img


def bin_front():
    img = perforated((52, 56, 62, 255), (30, 32, 36, 255), 8)
    d = ImageDraw.Draw(img)
    d.rectangle([3, 1, 12, 5], fill=(18, 18, 20, 255))                  # Einwurföffnung
    d.rectangle([3, 1, 12, 1], fill=(150, 155, 160, 255))
    d.rectangle([2, 14, 13, 15], fill=(40, 42, 46, 255))
    return img


def recycling_front():
    img = Image.new("RGBA", (32, 32), (52, 56, 62, 255))
    d = ImageDraw.Draw(img)
    colors = [(40, 110, 170), (232, 186, 24), (120, 124, 130)]          # Papier, Verpackung, Restmüll
    for i, c in enumerate(colors):
        x0 = 1 + i * 10
        d.rectangle([x0, 0, x0 + 9, 31], fill=(60, 64, 70, 255))
        d.rectangle([x0, 0, x0 + 9, 4], fill=c + (255,))                # farbige Kopfleiste
        d.rectangle([x0 + 2, 6, x0 + 7, 9], fill=(18, 18, 20, 255))     # Einwurf
        # einfaches Symbol pro Fach
        if i == 0:
            d.rectangle([x0 + 3, 14, x0 + 6, 18], fill=(235, 235, 230, 255))   # Blatt Papier
            d.line([(x0 + 4, 15), (x0 + 5, 15)], fill=(120, 124, 130, 255))
            d.line([(x0 + 4, 17), (x0 + 5, 17)], fill=(120, 124, 130, 255))
        elif i == 1:
            d.rectangle([x0 + 3, 14, x0 + 6, 18], fill=c + (255,))             # Becher
            d.rectangle([x0 + 3, 13, x0 + 6, 13], fill=(235, 235, 230, 255))
        else:
            d.rectangle([x0 + 3, 14, x0 + 6, 18], fill=(90, 95, 100, 255))     # Tüte
            d.point((x0 + 4, 13), fill=(90, 95, 100, 255))
            d.point((x0 + 5, 13), fill=(90, 95, 100, 255))
        for y in range(22, 30, 2):
            d.line([(x0 + 2, y), (x0 + 7, y)], fill=(48, 52, 58, 255))
    return noise(img, 3, 9)


def simple_block(name, textures, elements):
    """Ein Block hoch, Vorderseite nach Norden, mit Blockstate, Item-Modell und Drop."""
    textures = dict(textures)
    textures.setdefault("parts", f"{MOD}:block/deco/parts")
    write_json(os.path.join(ASSETS, "models", "block", name + ".json"), {
        "parent": "minecraft:block/block", "textures": textures, "elements": elements})
    write_json(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
        f"facing={f}": rot(name, y) for f, y in FACINGS}})
    write_json(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})
    loot(name)


def bins_and_ashtrays():
    perf = tex("perforated_anthracite", perforated((52, 56, 62, 255), (30, 32, 36, 255)))
    perf_steel = tex("perforated_steel", perforated((150, 155, 160, 255), (90, 95, 100, 255), 3))
    grid = tex("ash_grid", ash_grid())
    front = tex("bin_front", bin_front())
    rec = tex("recycling_front", recycling_front())
    P = ("perf", FULL)
    S = ("perf_steel", FULL)

    # Mülleimer am Mast
    simple_block("trash_bin", {"perf": perf, "front": front, "particle": perf}, [
        solid([6, 0, 10], [10, 1, 14], DKGREY, "Fußplatte"),
        solid([7, 1, 11], [9, 15, 13], STEEL, "Mast"),
        el([3, 3, 2], [13, 13, 11], {"north": ("front", FULL), "south": P, "east": P, "west": P,
                                     "up": BLACK, "down": DKGREY}, "Behälter"),
        solid([2.5, 12.5, 1.5], [13.5, 13.5, 11.5], STEEL, "Rand"),
        solid([6, 13.5, 3], [10, 14, 10], DKGREY, "Haube"),
    ])

    # Abfalltrennstation (3 Fächer)
    simple_block("recycling_station", {"perf": perf, "front": rec, "particle": perf}, [
        el([0.5, 0, 3], [15.5, 14, 14], {"north": ("front", FULL), "south": P, "east": P, "west": P,
                                         "down": DKGREY}, "Gehäuse"),
        solid([0.5, 14, 3], [5.5, 15, 14], BLUE, "Deckel Papier"),
        solid([5.5, 14, 3], [10.5, 15, 14], YELLOW, "Deckel Verpackung"),
        solid([10.5, 14, 3], [15.5, 15, 14], GREY, "Deckel Restmüll"),
    ])

    # Standaschenbecher
    simple_block("ashtray", {"perf_steel": perf_steel, "grid": grid, "particle": perf_steel}, [
        solid([5, 0, 5], [11, 1, 11], DKGREY, "Fuß"),
        solid([7, 1, 7], [9, 11, 9], STEEL, "Säule"),
        el([5, 11, 5], [11, 14, 11], {"north": S, "south": S, "east": S, "west": S,
                                      "up": ("grid", FULL), "down": DKGREY}, "Schale"),
        solid([4.75, 11, 4.75], [11.25, 11.5, 11.25], YELLOW, "Ring"),
    ])

    # Wandaschenbecher
    simple_block("wall_ashtray", {"perf_steel": perf_steel, "grid": grid, "particle": perf_steel}, [
        solid([4.5, 5, 15.5], [11.5, 12, 16], STEEL, "Wandplatte"),
        el([5, 6, 12], [11, 11, 15.5], {"north": S, "south": S, "east": S, "west": S,
                                        "up": ("grid", FULL), "down": DKGREY}, "Kasten"),
    ])


# ---------------------------------------------------------------------------
# Zwei Blöcke hohe Modelle: unten + oben, Blockstate, Item-Modell (beide Hälften), Drops
# ---------------------------------------------------------------------------
def double_block(name, textures, lower, upper):
    for half, elements in (("lower", lower), ("upper", upper)):
        write_json(os.path.join(ASSETS, "models", "block", f"{name}_{half}.json"), {
            "parent": "minecraft:block/block", "textures": textures, "elements": elements})
    write_json(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
        f"facing={f},half={h}": rot(name, y, "_" + h) for f, y in FACINGS for h in ("lower", "upper")}})

    # Item: beide Hälften übereinander, verkleinert
    combined = [dict(e) for e in lower]
    for e in upper:
        e = json.loads(json.dumps(e))
        e["from"][1] += 16
        e["to"][1] += 16
        combined.append(e)
    write_json(os.path.join(ASSETS, "models", "item", name + ".json"), {
        "textures": textures,
        "elements": combined,
        "display": {
            "gui": {"rotation": [30, 225, 0], "translation": [0, -3.5, 0], "scale": [0.36, 0.36, 0.36]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 1, 0], "scale": [0.2, 0.2, 0.2]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, -3.5, 0], "scale": [0.4, 0.4, 0.4]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1.5, 0], "scale": [0.22, 0.22, 0.22]},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -2, 0], "scale": [0.25, 0.25, 0.25]},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, -2, 0], "scale": [0.25, 0.25, 0.25]},
        },
    })
    loot(name, lower_only=True)


# ---------------------------------------------------------------------------
def main():
    write(os.path.join(ASSETS, "textures", "block", "deco", "parts.png"), png(parts_texture()))
    warning_sign()
    ticket_machine()
    vending_machine("snack")
    vending_machine("drink")
    bins_and_ashtrays()

    names = ["warning_sign", "ticket_machine", "snack_machine", "drink_machine",
             "trash_bin", "recycling_station", "ashtray", "wall_ashtray"]
    merge_json(os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json"),
               {"replace": False, "values": [f"{MOD}:{n}" for n in names]}, list_key="values")

    rec = os.path.join(DATA, MOD, "recipes")
    write_json(os.path.join(rec, "warning_sign.json"), {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": "create:iron_sheet"}, {"item": "minecraft:yellow_dye"},
                        {"item": "minecraft:black_dye"}],
        "result": {"item": f"{MOD}:warning_sign", "count": 4}})
    write_json(os.path.join(rec, "ticket_machine.json"), {
        "type": "minecraft:crafting_shaped",
        "pattern": ["SGS", "SCS", "SRS"],
        "key": {"S": {"item": "create:iron_sheet"}, "G": {"item": "minecraft:glass_pane"},
                "C": {"item": "create:andesite_casing"}, "R": {"item": "minecraft:redstone"}},
        "result": {"item": f"{MOD}:ticket_machine"}})
    for kind, dye in (("snack", "minecraft:red_dye"), ("drink", "minecraft:blue_dye")):
        write_json(os.path.join(rec, f"{kind}_machine.json"), {
            "type": "minecraft:crafting_shaped",
            "pattern": ["SGS", "GCS", "SDS"],
            "key": {"S": {"item": "create:iron_sheet"}, "G": {"item": "minecraft:glass_pane"},
                    "C": {"item": "create:andesite_casing"}, "D": {"item": dye}},
            "result": {"item": f"{MOD}:{kind}_machine"}})

    for name, ingredients, count in (
            ("trash_bin", ["create:iron_sheet", "create:iron_sheet", "create:shaft"], 1),
            ("recycling_station", ["create:iron_sheet", "create:iron_sheet", "create:iron_sheet",
                                   "minecraft:blue_dye", "minecraft:yellow_dye", "minecraft:gray_dye"], 1),
            ("ashtray", ["create:iron_sheet", "create:shaft", "minecraft:iron_bars"], 1),
            ("wall_ashtray", ["create:iron_sheet", "minecraft:iron_bars"], 2)):
        write_json(os.path.join(rec, name + ".json"), {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [{"item": i} for i in ingredients],
            "result": {"item": f"{MOD}:{name}", "count": count}})

    merge_json(os.path.join(ASSETS, "lang", "de_de.json"), {
        f"itemGroup.{MOD}": "Create: Third-Rail-Systems",
        f"block.{MOD}.trash_bin": "Mülleimer",
        f"block.{MOD}.recycling_station": "Abfalltrennstation",
        f"block.{MOD}.ashtray": "Standaschenbecher",
        f"block.{MOD}.wall_ashtray": "Wandaschenbecher",
        f"block.{MOD}.warning_sign": "Warnschild Stromschiene",
        f"block.{MOD}.ticket_machine": "Fahrkartenautomat",
        f"block.{MOD}.snack_machine": "Snackautomat",
        f"block.{MOD}.drink_machine": "Getränkeautomat",
    })
    merge_json(os.path.join(ASSETS, "lang", "en_us.json"), {
        f"itemGroup.{MOD}": "Create: Third-Rail-Systems",
        f"block.{MOD}.trash_bin": "Trash Bin",
        f"block.{MOD}.recycling_station": "Recycling Station",
        f"block.{MOD}.ashtray": "Standing Ashtray",
        f"block.{MOD}.wall_ashtray": "Wall Ashtray",
        f"block.{MOD}.warning_sign": "Third Rail Warning Sign",
        f"block.{MOD}.ticket_machine": "Ticket Machine",
        f"block.{MOD}.snack_machine": "Snack Vending Machine",
        f"block.{MOD}.drink_machine": "Drink Vending Machine",
    })


if __name__ == "__main__":
    main()
