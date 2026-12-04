"""
Erzeugt alle Modell-, Blockstate-, Textur-, Sprach- und Datendateien für die Mod.

Du musst das NICHT ausführen, die fertigen Dateien liegen schon in src/main/resources.
Es ist nur praktisch, wenn du später Maße der Stromschiene ändern willst:
    python3 tools/generate_resources.py
(benötigt Python 3 und "pip install pillow")
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

MOD = "create_third_rail_systems"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", MOD)
DATA = os.path.join(ROOT, "data")
CREATE_OBJ_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "create_models")

# ---------------------------------------------------------------------------
# Maße der Stromschiene (in Blöcken). u = seitlicher Abstand zur Gleismitte,
# v = Höhe (Schienenoberkante normales Gleis = 0.343), w = entlang des Gleises.
# ---------------------------------------------------------------------------
RAIL_TOP_BLOCK = 0.343      # Schienenoberkante in Gleisblöcken
RAIL_TOP_SEGMENT = 0.274    # Schienenoberkante in Create-Kurvensegmenten
RUNNING_RAIL_OFFSET = 0.965  # Abstand Fahrschiene <-> Gleismitte bei Create

# Farb-Spalten in der Textur third_rail.png
STEEL, CONTACT, COVER, INSULATOR, SLEEPER, SHOE, TREAD, RED = range(8)
WARN = 100  # kein Farbfeld, sondern eigene Textur: gelb-schwarzer Warnanstrich

# Durchgehende Teile (auch in Kurven).
# Die Schiene liegt so hoch, dass ihre Oberkante (0.90) knapp unter dem Block über dem Gleis endet.
# Dort sitzt bei Create das Drehgestell, ein späterer Stromabnehmer-Block daneben kann sie also erreichen.
CONTINUOUS_PARTS = [
    # (u_min, u_max, v_min, v_max, Farbe)
    (1.40, 1.52, 0.58, 0.84, STEEL),     # Stromschiene (dunkler Stahl)
    (1.38, 1.40, 0.62, 0.80, CONTACT),   # blanke Kontaktfläche, zum Gleis hin (seitlich bestrichen)
    (1.44, 1.50, 0.84, 0.86, STEEL),     # Halter zwischen Schiene und Haube
    (1.32, 1.66, 0.86, 0.90, COVER),     # Schutzhaube oben (ragt etwas übers Gleis hinaus)
    (1.62, 1.66, 0.56, 0.86, COVER),     # Schutzhaube außen (nach außen geschlossen)
]

# Halterung (eigenes Modell). Der Java-Code zeigt sie nur auf jedem 4. Gleisblock an (diagonal jedem 3.).
BRACKET_PARTS = [
    # (u_min, u_max, v_min, v_max, w_halbe_Breite, Farbe)
    (1.10, 1.76, -0.12, 0.00, 0.10, SLEEPER),    # verlängerte Schwelle
    (1.50, 1.62, 0.00, 0.40, 0.04, STEEL),       # Stütze
    (1.48, 1.60, 0.40, 0.58, 0.05, INSULATOR),   # Isolator unter der Schiene
]

# ---------------------------------------------------------------------------
# Die drei Bauarten (müssen zu RailType.java passen: Vorsilbe der Modellnamen und grobe Umrisse).
#   side   = seitlich bestrichen (Hamburg S-Bahn) – die Teile oben
#   bottom = von unten bestrichen (z. B. S-Bahn Berlin): Schiene hängt kopfüber, oben + seitlich abgedeckt,
#            Kontaktfläche unten. Gehalten von einem Ausleger, der von außen über die Abdeckung greift.
#   top    = von oben bestrichen (z. B. London, New York): Schiene steht auf Isolatoren, Kontaktfläche oben,
#            darüber ein Schutzbrett auf Haltern (das "Cover", das man wie Copycats gestalten kann).
#
# Halter-Teile haben zusätzlich eine Angabe, wie sie sich in der Auflaufschräge mitbewegen:
#   "ground" bleibt stehen, "rail"/"cover" wandert mit Schiene/Abdeckung,
#   "post_rail"/"post_cover" steht am Boden und wird bis zur Schiene/Abdeckung verlängert bzw. gekürzt.
# Die Schräge: du = wie weit sie am Ende nach außen biegt, dv_rail/dv_cover = wie weit Schiene/Abdeckung
# am Ende hoch (+) oder runter (-) gehen. So kommt der Schleifschuh jeweils sanft auf die Schiene.
# ---------------------------------------------------------------------------
RAIL_TYPES = {
    "side": {
        "prefix": "",
        "parts": CONTINUOUS_PARTS,
        "brackets": [
            (1.10, 1.76, -0.12, 0.00, 0.10, SLEEPER, "ground"),     # verlängerte Schwelle
            (1.50, 1.62, 0.00, 0.40, 0.04, STEEL, "post_rail"),     # Stütze
            (1.48, 1.60, 0.40, 0.58, 0.05, INSULATOR, "rail"),      # Isolator unter der Schiene
        ],
        "ramp": {"du": 0.22, "dv_rail": 0.0, "dv_cover": -0.06},
        "warn": (1.666, 1.678, 0.60, 0.80, "rail"),
    },
    "bottom": {
        "prefix": "bottom_",
        "parts": [
            (1.40, 1.60, 0.64, 0.78, STEEL),       # Stromschiene (kopfüber)
            (1.42, 1.58, 0.625, 0.64, CONTACT),    # blanke Kontaktfläche unten
            (1.47, 1.53, 0.78, 0.80, STEEL),       # Halter zwischen Schiene und Abdeckung
            (1.34, 1.68, 0.80, 0.84, COVER),       # Abdeckung oben
            (1.64, 1.68, 0.62, 0.80, COVER),       # Abdeckung außen
            (1.34, 1.38, 0.70, 0.80, COVER),       # kurze Lippe zum Gleis hin (unten bleibt frei für den Schuh)
        ],
        "brackets": [
            (1.10, 1.86, -0.12, 0.00, 0.10, SLEEPER, "ground"),     # verlängerte Schwelle
            (1.74, 1.84, 0.00, 0.90, 0.04, STEEL, "post_cover"),    # Stütze außen
            (1.44, 1.84, 0.84, 0.90, 0.04, STEEL, "cover"),         # Ausleger über der Abdeckung
            (1.72, 1.86, 0.90, 0.96, 0.05, INSULATOR, "cover"),     # Isolator am Ausleger
        ],
        "ramp": {"du": 0.0, "dv_rail": 0.10, "dv_cover": 0.10},
        "warn": (1.684, 1.696, 0.64, 0.78, "cover"),
    },
    "top": {
        "prefix": "top_",
        "parts": [
            (1.40, 1.60, 0.32, 0.50, STEEL),       # Stromschiene
            (1.42, 1.58, 0.50, 0.515, CONTACT),    # blanke Kontaktfläche oben
            (1.30, 1.72, 0.64, 0.68, COVER),       # Schutzbrett darüber
        ],
        "brackets": [
            (1.10, 1.80, -0.12, 0.00, 0.10, SLEEPER, "ground"),     # verlängerte Schwelle
            (1.44, 1.56, 0.00, 0.32, 0.05, INSULATOR, "post_rail"), # Isolator unter der Schiene
            (1.70, 1.76, 0.00, 0.64, 0.04, STEEL, "post_cover"),    # Stütze fürs Schutzbrett
            (1.30, 1.76, 0.60, 0.64, 0.04, STEEL, "cover"),         # Träger unter dem Schutzbrett
        ],
        "ramp": {"du": 0.0, "dv_rail": -0.12, "dv_cover": 0.0},
        "warn": (1.602, 1.614, 0.34, 0.48, "rail"),
    },
}

TEX_COLUMNS = 8      # Textur ist 32x32, 8 Spalten à 4 Pixel
TEX_SIZE = 32


def uv_rect(col):
    u0 = (col * 4 + 0.5) / TEX_SIZE
    u1 = ((col + 1) * 4 - 0.5) / TEX_SIZE
    return u0, u1, 0.1, 0.9


# ---------------------------------------------------------------------------
# Kleiner OBJ-Schreiber
# ---------------------------------------------------------------------------
def tile_uv(tile, u, v):
    """Position (u, v von 0..1, v nach unten) innerhalb einer 16px-Kachel von bogey.png (64x64) -> OBJ-Koordinate."""
    tx, ty = (tile % 4) * 16, (tile // 4) * 16
    return ((tx + 0.25 + u * 15.5) / 64, 1 - (ty + 0.25 + v * 15.5) / 64)


class Obj:
    def __init__(self):
        self.lines = []
        self.v = 0
        self.vt = 0
        self.vn = 0
        self.count = 0

    def box(self, to_world, umin, umax, vmin, vmax, wmin, wmax, col):
        """Quader im lokalen Gleis-Koordinatensystem (u, v, w) -> Welt über to_world()."""
        self.count += 1
        self.lines.append(f"o part{self.count}")
        corners = {}
        for iu, u in enumerate((umin, umax)):
            for iv, v in enumerate((vmin, vmax)):
                for iw, w in enumerate((wmin, wmax)):
                    corners[(iu, iv, iw)] = to_world(u, v, w)
        center = [sum(c[i] for c in corners.values()) / 8 for i in range(3)]
        faces = [
            [(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)],
            [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)],
            [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)],
            [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
            [(0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 0, 0)],
            [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)],
        ]
        u0, u1, t0, t1 = (0.0, 1.0, 0.0, 1.0) if col == WARN else uv_rect(col)
        for vt in ((u0, t0), (u1, t0), (u1, t1), (u0, t1)):
            self.lines.append(f"vt {vt[0]:.6f} {vt[1]:.6f}")
        vt_base = self.vt
        self.vt += 4
        self.lines.append("usemtl m_warn" if col == WARN else "usemtl m_rail")
        for face in faces:
            pts = [corners[k] for k in face]
            a = [pts[1][i] - pts[0][i] for i in range(3)]
            b = [pts[2][i] - pts[0][i] for i in range(3)]
            n = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
            fc = [sum(p[i] for p in pts) / 4 for i in range(3)]
            outward = [fc[i] - center[i] for i in range(3)]
            if sum(n[i] * outward[i] for i in range(3)) < 0:  # Reihenfolge so drehen, dass die Fläche nach außen zeigt
                pts = pts[::-1]
                n = [-x for x in n]
            ln = math.sqrt(sum(x * x for x in n)) or 1
            n = [x / ln for x in n]
            for p in pts:
                self.lines.append(f"v {p[0]:.6f} {p[1]:.6f} {p[2]:.6f}")
            self.lines.append(f"vn {n[0]:.6f} {n[1]:.6f} {n[2]:.6f}")
            self.vn += 1
            idx = [self.v + 1 + i for i in range(4)]
            self.v += 4
            self.lines.append("f " + " ".join(f"{idx[i]}/{vt_base + 1 + i}/{self.vn}" for i in range(4)))

    # ---- Drehgestell: Bauteile mit eigener Kachel-Textur (bogey.png, 4x4 Kacheln à 16 px) ----
    def _face(self, pts, vts, center, mtl):
        a = [pts[1][i] - pts[0][i] for i in range(3)]
        b = [pts[2][i] - pts[0][i] for i in range(3)]
        n = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
        fc = [sum(p[i] for p in pts) / len(pts) for i in range(3)]
        if sum(n[i] * (fc[i] - center[i]) for i in range(3)) < 0:
            pts, vts = pts[::-1], vts[::-1]
            n = [-x for x in n]
        ln = math.sqrt(sum(x * x for x in n)) or 1
        n = [x / ln for x in n]
        self.count += 1
        self.lines.append(f"o face{self.count}")
        self.lines.append(f"usemtl {mtl}")
        for p in pts:
            self.lines.append(f"v {p[0]:.6f} {p[1]:.6f} {p[2]:.6f}")
        for t in vts:
            self.lines.append(f"vt {t[0]:.6f} {t[1]:.6f}")
        self.lines.append(f"vn {n[0]:.6f} {n[1]:.6f} {n[2]:.6f}")
        self.vn += 1
        idx = [(self.v + 1 + i, self.vt + 1 + i) for i in range(len(pts))]
        self.v += len(pts)
        self.vt += len(vts)
        self.lines.append("f " + " ".join(f"{v}/{t}/{self.vn}" for v, t in idx))

    def tile_box(self, to_world, x0, x1, y0, y1, z0, z1, tile):
        corners = {(i, j, k): to_world((x0, x1)[i], (y0, y1)[j], (z0, z1)[k])
                   for i in (0, 1) for j in (0, 1) for k in (0, 1)}
        center = [sum(c[i] for c in corners.values()) / 8 for i in range(3)]
        faces = [[(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)], [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)],
                 [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
                 [(0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 0, 0)], [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]]
        for f in faces:
            self._face([corners[k] for k in f], [tile_uv(tile, 0, 1), tile_uv(tile, 1, 1), tile_uv(tile, 1, 0),
                                                 tile_uv(tile, 0, 0)], center, "m_bogey")

    def prism(self, to_world, x0, x1, radius, n, side_tile, cap_tile, phase=None):
        """n-eckiges Prisma entlang X (für Räder und Achsen), Mitte auf der X-Achse."""
        phase = math.pi / n if phase is None else phase
        ang = [phase + 2 * math.pi * k / n for k in range(n)]
        ring = lambda x: [to_world(x, radius * math.cos(a), radius * math.sin(a)) for a in ang]
        r0, r1 = ring(x0), ring(x1)
        center = to_world((x0 + x1) / 2, 0, 0)
        cap_uv = [tile_uv(cap_tile, 0.5 + 0.5 * math.cos(a), 0.5 + 0.5 * math.sin(a)) for a in ang]
        for r in (r0, r1):
            for k in range(1, n - 1, 2):                      # Deckel als Fächer aus Vierecken
                ids = [0, k, k + 1, min(k + 2, n - 1)]
                self._face([r[i] for i in ids], [cap_uv[i] for i in ids], center, "m_bogey")
        for k in range(n):
            j = (k + 1) % n
            self._face([r0[k], r0[j], r1[j], r1[k]],
                       [tile_uv(side_tile, 0, 0), tile_uv(side_tile, 1, 0), tile_uv(side_tile, 1, 1), tile_uv(side_tile, 0, 1)],
                       center, "m_bogey")

    def text(self, header):
        return header + "\n".join(self.lines) + "\n"


def write(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    mode = "wb" if isinstance(content, bytes) else "w"
    with open(path, mode, **({} if mode == "wb" else {"encoding": "utf-8", "newline": "\n"})) as f:
        f.write(content)


def write_json(path, data):
    write(path, json.dumps(data, indent=2, ensure_ascii=False) + "\n")


MTL = """newmtl m_0
map_Kd #0

newmtl m_1
map_Kd #1

newmtl m_2
map_Kd #2

newmtl none

newmtl m_rail
map_Kd #rail

newmtl m_warn
map_Kd #warn

newmtl m_bogey
map_Kd #bogey
"""

# ---------------------------------------------------------------------------
# Gerade Gleisblöcke: Formen und ihre Richtung
# ---------------------------------------------------------------------------
S2 = 1 / math.sqrt(2)
STRAIGHT_SHAPES = {
    # Form: (Mittelpunkt, Richtung d, Länge-Halbe, w-Mitte)
    "zo": ((0.5, 0, 0.0), (0, 0, 1), (0.0, 1.0)),
    "xo": ((0.0, 0, 0.5), (1, 0, 0), (0.0, 1.0)),
    "pd": ((0.5, 0, 0.5), (S2, 0, S2), (-S2, S2)),
    "nd": ((0.5, 0, 0.5), (-S2, 0, S2), (-S2, S2)),
}

# Create-Modelle für jede Gleisform (Form -> (Modell, y-Drehung))
CREATE_SHAPES = {
    "zo": ("create:block/track/z_ortho", 0),
    "xo": ("create:block/track/x_ortho", 0),
    "pd": ("create:block/track/diag", 0),
    "nd": ("create:block/track/diag_2", 0),
    "an": ("create:block/track/ascending", 180),
    "as": ("create:block/track/ascending", 0),
    "ae": ("create:block/track/ascending", 270),
    "aw": ("create:block/track/ascending", 90),
    "tn": ("create:block/track/teleport", 180),
    "ts": ("create:block/track/teleport", 0),
    "te": ("create:block/track/teleport", 270),
    "tw": ("create:block/track/teleport", 90),
    "cr_o": ("create:block/track/cross_ortho", 0),
    "cr_d": ("create:block/track/cross_diag", 0),
    "cr_pdx": ("create:block/track/cross_d1_xo", 0),
    "cr_pdz": ("create:block/track/cross_d1_zo", 0),
    "cr_ndx": ("create:block/track/cross_d2_xo", 0),
    "cr_ndz": ("create:block/track/cross_d2_zo", 0),
}


def wanted(col, part):
    """Schiene und Abdeckung sind getrennte Modelle, damit die Abdeckung umgestaltet werden kann (Copycat)."""
    return (col == COVER) == (part == "cover")


def straight_obj(shape, side, bracket=False, part="rail", kind="side"):
    t = RAIL_TYPES[kind]
    origin, d, (w0, w1) = STRAIGHT_SHAPES[shape]
    n = (d[2], 0, -d[0])  # Seite A = "links" in Create-Richtung (oben x Richtung)
    if side == "b":
        n = (-n[0], 0, -n[2])

    def to_world(u, v, w):
        return tuple(origin[i] + n[i] * u + d[i] * w + (v if i == 1 else 0) for i in range(3))

    o = Obj()
    if bracket:
        wc = (w0 + w1) / 2
        for (umin, umax, vmin, vmax, hw, col, mode) in t["brackets"]:
            o.box(to_world, umin, umax, vmin, vmax, wc - hw, wc + hw, col)
        return o.text(f"# Halterung {kind} {shape} Seite {side.upper()} (generiert)\nmtllib third_rail.mtl\n\n")
    for (umin, umax, vmin, vmax, col) in t["parts"]:
        if wanted(col, part):
            o.box(to_world, umin, umax, vmin, vmax, w0, w1, col)
    return o.text(f"# Stromschiene {kind} {shape} Seite {side.upper()} {part} (generiert)\nmtllib third_rail.mtl\n\n")


RAIL_CENTER = 1.49   # muss zu ThirdRailPath.RAIL_CENTER_OFFSET passen
CURVE_V_BASE = 3 / 16  # Höhe von Create's Kurvenpunkten über der Blockunterkante


def curve_obj(bracket=False, part="rail", kind="side"):
    """Kurvenstücke: X = nach außen (ab Schienenmitte), Y = Höhe (ab Kurvenpunkt), Z = entlang (0..1, wird gestreckt)."""
    def to_world(u, v, w):
        return (u - RAIL_CENTER, v - CURVE_V_BASE, w)

    t = RAIL_TYPES[kind]
    o = Obj()
    if bracket:
        for (umin, umax, vmin, vmax, hw, col, mode) in t["brackets"]:
            o.box(to_world, umin, umax, vmin, vmax, -hw, hw, col)
        return o.text(f"# Halterung für Kurven {kind} (generiert)\nmtllib third_rail.mtl\n\n")
    for (umin, umax, vmin, vmax, col) in t["parts"]:
        if not wanted(col, part):
            continue
        # etwas länger als 1, damit an den Übergängen der Kurvenstücke keine Lücken entstehen
        o.box(to_world, umin, umax, vmin, vmax, -0.03, 1.03, col)
    return o.text("# Stromschienen-Stück für Kurven (generiert)\nmtllib third_rail.mtl\n\n")


# Auflaufschräge am Ende einer Stromschiene: biegt auf RAMP_LEN Blöcken um RAMP_SHIFT nach außen weg,
# die Schutzhaube senkt sich dabei leicht ab. Beim Vorbild gleiten die Stromabnehmer so weich auf.
RAMP_LEN = 1.0
RAMP_SHIFT = 0.22
RAMP_COVER_DROP = 0.06


def ramp_obj(mirror=False, part="rail", kind="side"):
    """X = nach außen, Y = Höhe (ab Kurvenpunkt-Höhe), Z = vom Schienenende weg (bei mirror in -Z)."""
    t = RAIL_TYPES[kind]
    r = t["ramp"]

    def shear(group, stretch=False):
        """group: 'rail', 'cover' oder 'ground'. stretch: nur die Oberkante bewegt sich (Stützen vom Boden aus)."""
        dv = {"rail": r["dv_rail"], "cover": r["dv_cover"]}.get(group, 0.0)

        def to_world(u, v, w):
            f = w / RAMP_LEN
            dy = dv * f if (not stretch or v > 0.05) else 0.0
            return (u - RAIL_CENTER + r["du"] * f, v - CURVE_V_BASE + dy, -w if mirror else w)
        return to_world

    o = Obj()
    for (umin, umax, vmin, vmax, col) in t["parts"]:
        if not wanted(col, part):
            continue
        o.box(shear("cover" if col == COVER else "rail"), umin, umax, vmin, vmax, 0.0, RAMP_LEN, col)
    if part == "cover":
        return o.text(f"# Abdeckung der Auflaufschräge {kind} (generiert)\nmtllib third_rail.mtl\n\n")
    # Warnanstrich (gelb-schwarz) außen an der Schräge
    (u0, u1, v0, v1, group) = t["warn"]
    o.box(shear(group), u0, u1, v0, v1, 0.05, RAMP_LEN, WARN)
    # eine Halterung in der Mitte der Schräge (bewegt sich passend mit)
    wc = RAMP_LEN * 0.55
    for (umin, umax, vmin, vmax, hw, col, mode) in t["brackets"]:
        group = mode.replace("post_", "")
        o.box(shear(group, stretch=mode.startswith("post_")), umin, umax, vmin, vmax, wc - hw, wc + hw, col)
    return o.text(f"# Auflaufschräge {kind} (generiert)\nmtllib third_rail.mtl\n\n")


# ---------------------------------------------------------------------------
# Stromabnehmer (Schleifschuh) – Deko-Block, der seitlich ans Drehgestell gesetzt wird.
# Er steht einen Block über dem Gleis direkt neben dem Drehgestell. Der Schuh reicht nach unten bis auf
# Höhe der Kontaktfläche und drückt von der Gleisseite dagegen (wie bei der S-Bahn Hamburg).
# Angaben wie bei der Stromschiene in u (seitlich ab Gleismitte) und v (Höhe ab Gleis-Blockunterkante).
# Das Modell zeigt nach Osten (+X = nach außen); der Blockstate dreht es in die anderen Richtungen.
# ---------------------------------------------------------------------------
PICKUP_PARTS = [
    # (u_min,  u_max,   v_min,  v_max,  z_min, z_max (Pixel), Farbe, Name)
    (0.500, 0.625, 1.3125, 1.9375, 3.0, 13.0, STEEL, "Halteplatte am Drehgestell"),
    (0.500, 1.3125, 1.5625, 1.7500, 6.0, 10.0, STEEL, "Ausleger"),
    (1.125, 1.3125, 1.1875, 1.5625, 6.5, 9.5, INSULATOR, "Isolator"),
    (1.15625, 1.28125, 0.625, 1.1875, 7.0, 9.0, STEEL, "Arm nach unten"),
    (1.28125, 1.375, 0.625, 0.780, 4.0, 12.0, SHOE, "Schleifschuh"),
]


def pickup_model():
    elements = []
    for (umin, umax, vmin, vmax, zmin, zmax, col, name) in PICKUP_PARTS:
        frm = [round((umin - 0.5) * 16, 4), round((vmin - 1) * 16, 4), zmin]
        to = [round((umax - 0.5) * 16, 4), round((vmax - 1) * 16, 4), zmax]
        uv = [col * 2 + 0.25, 1, col * 2 + 1.75, 15]
        faces = {d: {"uv": uv, "texture": "#rail"} for d in ("north", "south", "east", "west", "up", "down")}
        elements.append({"name": name, "from": frm, "to": to, "faces": faces})
    return {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "render_type": "minecraft:cutout",
        "textures": {"rail": f"{MOD}:block/third_rail", "particle": f"{MOD}:block/third_rail"},
        "elements": elements,
    }


# ---------------------------------------------------------------------------
# S-Bahn-Drehgestell mit eingebauten Schleifschuhen auf beiden Seiten.
# Koordinaten wie bei Create-Drehgestellen: x = seitlich ab Gleismitte, y = Höhe ab Unterkante des Gleisblocks,
# z = entlang des Gleises. Das ist dasselbe System wie bei der Stromschiene (u = x, v = y).
# Radsätze bei z = ±1 (wie beim kleinen Create-Drehgestell), Radmitte auf Höhe 0.75.
# ---------------------------------------------------------------------------
# Kacheln in bogey.png
(T_FRAME, T_FRAME_EDGE, T_SPRING, T_INSUL, T_SHOE, T_RED, T_AXLE, T_TREAD, T_WHEEL, T_FLANGE,
 T_MOTOR, T_CAP, T_BRAKE, T_RUBBER, T_DAMPER) = range(15)

# Quader: (x_min, x_max, y_min, y_max, z_min, z_max, Kachel, Name) – werden für beide Seiten gespiegelt (x -> -x)
BOGEY_PARTS = [
    # Seitenrahmen mit typischem Profil: über den Achslagern hoch, in der Mitte abgesenkt
    (1.10, 1.21, 0.96, 1.10, 0.80, 1.30, T_FRAME, "Rahmenende hinten (über Achslager)"),
    (1.10, 1.21, 0.96, 1.10, -1.30, -0.80, T_FRAME, "Rahmenende vorne (über Achslager)"),
    (1.10, 1.21, 0.80, 1.04, 0.62, 0.80, T_FRAME, "Übergang hinten oben"),
    (1.10, 1.21, 0.80, 1.04, -0.80, -0.62, T_FRAME, "Übergang vorne oben"),
    (1.10, 1.21, 0.68, 0.92, 0.46, 0.62, T_FRAME, "Übergang hinten unten"),
    (1.10, 1.21, 0.68, 0.92, -0.62, -0.46, T_FRAME, "Übergang vorne unten"),
    (1.10, 1.21, 0.62, 0.84, -0.46, 0.46, T_FRAME, "Rahmenmitte (abgesenkt)"),
    # Achslager (Radsatzlager) außen am Rad
    (1.09, 1.24, 0.62, 0.88, 0.86, 1.14, T_FRAME_EDGE, "Achslager hinten"),
    (1.09, 1.24, 0.62, 0.88, -1.14, -0.86, T_FRAME_EDGE, "Achslager vorne"),
    # Querträger (H-Rahmen, doppelt) und Kopfstücke
    (0.00, 1.10, 0.66, 0.80, 0.30, 0.44, T_FRAME, "Querträger hinten"),
    (0.00, 1.10, 0.66, 0.80, -0.44, -0.30, T_FRAME, "Querträger vorne"),
    (0.00, 1.10, 0.98, 1.06, 1.24, 1.30, T_FRAME_EDGE, "Kopfstück hinten"),
    (0.00, 1.10, 0.98, 1.06, -1.30, -1.24, T_FRAME_EDGE, "Kopfstück vorne"),
    # Wiege auf den Luftfedern, Drehzapfen bis zur Halteplatte von Create
    (0.00, 1.12, 1.06, 1.18, -0.30, 0.30, T_FRAME, "Wiege"),
    (0.00, 0.24, 1.18, 1.33, -0.24, 0.24, T_SPRING, "Drehzapfen"),
    # Getriebekasten am Radsatz (Motor sitzt zwischen den Achsen)
    (0.52, 0.74, 0.56, 0.92, 0.70, 1.10, T_FRAME_EDGE, "Getriebe hinten"),
    (0.52, 0.74, 0.56, 0.92, -1.10, -0.70, T_FRAME_EDGE, "Getriebe vorne"),
    # Klotzbremsen: Bremsklotz an der Lauffläche + Bremszylinder
    (0.88, 1.04, 0.62, 0.88, 0.50, 0.56, T_BRAKE, "Bremsklotz hinten"),
    (0.88, 1.04, 0.62, 0.88, -0.56, -0.50, T_BRAKE, "Bremsklotz vorne"),
    (0.84, 0.98, 0.84, 0.96, 0.40, 0.56, T_RED, "Bremszylinder hinten"),
    (0.84, 0.98, 0.84, 0.96, -0.56, -0.40, T_RED, "Bremszylinder vorne"),
]

# Runde Teile: (Achse, Mitte (x, y, z), von, bis, Radius, Ecken, Kachel Mantel, Kachel Deckel, Name)
# Achse "x": entlang X von..bis; Achse "y": senkrecht von..bis (Höhe)
BOGEY_ROUND = [
    ("x", (0, 0.75, 1.0), 1.24, 1.30, 0.10, 8, T_AXLE, T_CAP, "Achslagerdeckel hinten"),
    ("x", (0, 0.75, -1.0), 1.24, 1.30, 0.10, 8, T_AXLE, T_CAP, "Achslagerdeckel vorne"),
    ("y", (1.16, 0, 0.80), 0.88, 0.96, 0.05, 6, T_SPRING, T_SPRING, "Primärfeder"),
    ("y", (1.16, 0, 1.20), 0.88, 0.96, 0.05, 6, T_SPRING, T_SPRING, "Primärfeder"),
    ("y", (1.16, 0, -0.80), 0.88, 0.96, 0.05, 6, T_SPRING, T_SPRING, "Primärfeder"),
    ("y", (1.16, 0, -1.20), 0.88, 0.96, 0.05, 6, T_SPRING, T_SPRING, "Primärfeder"),
    ("y", (1.04, 0, 0.0), 0.84, 1.06, 0.13, 8, T_RUBBER, T_RUBBER, "Luftfeder"),
    ("y", (1.25, 0, 0.50), 0.70, 1.06, 0.03, 6, T_DAMPER, T_AXLE, "Schwingungsdämpfer"),
    ("x", (0, 0.68, 0.64), 0.00, 0.54, 0.15, 8, T_MOTOR, T_CAP, "Fahrmotor hinten"),
    ("x", (0, 0.68, -0.64), 0.00, 0.54, 0.15, 8, T_MOTOR, T_CAP, "Fahrmotor vorne"),
]

WHEEL_INNER = 0.75 - 0.343   # Radmitte bis Schienenoberkante
WHEEL_R = WHEEL_INNER / math.cos(math.pi / 8)   # Achteck: flache Seite liegt auf der Schiene
FLANGE_R = WHEEL_R + 0.06


# Schleifschuhe je Bauart (eigenes Modell, damit es Drehgestelle mit und ohne Stromabnehmer gibt).
# Isolierender Balken zwischen den Achslagern, zwei Halter, Schuh an der Kontaktfläche, Stromkabel zum Rahmen.
BOGEY_SHOES = {
    "side": [   # Schuh drückt von der Gleisseite gegen die Kontaktfläche bei x = 1.38
        (1.24, 1.30, 0.80, 0.88, -0.88, 0.88, T_INSUL, "Schleifschuhbalken"),
        (1.25, 1.30, 0.70, 0.80, 0.10, 0.16, T_AXLE, "Schuhhalter hinten"),
        (1.25, 1.30, 0.70, 0.80, -0.16, -0.10, T_AXLE, "Schuhhalter vorne"),
        (1.29, 1.375, 0.64, 0.78, -0.28, 0.28, T_SHOE, "Schleifschuh"),
        (1.21, 1.24, 0.74, 0.96, 0.30, 0.34, T_SPRING, "Stromkabel"),
    ],
    "bottom": [  # Halter greifen unter die Schiene, Schuh drückt von unten gegen die Kontaktfläche bei y = 0.625
        (1.21, 1.29, 0.52, 0.64, -0.88, 0.88, T_INSUL, "Schleifschuhbalken"),
        (1.26, 1.44, 0.53, 0.57, 0.08, 0.14, T_AXLE, "Schuhhalter hinten"),
        (1.26, 1.44, 0.53, 0.57, -0.14, -0.08, T_AXLE, "Schuhhalter vorne"),
        (1.40, 1.60, 0.565, 0.62, -0.26, 0.26, T_SHOE, "Schleifschuh"),
        (1.21, 1.24, 0.60, 0.96, 0.30, 0.34, T_SPRING, "Stromkabel"),
    ],
    "top": [     # Halter greifen zwischen Schiene und Schutzbrett, Schuh gleitet oben auf der Kontaktfläche (y = 0.515)
        (1.21, 1.29, 0.54, 0.63, -0.88, 0.88, T_INSUL, "Schleifschuhbalken"),
        (1.26, 1.46, 0.555, 0.585, 0.08, 0.14, T_AXLE, "Schuhhalter hinten"),
        (1.26, 1.46, 0.555, 0.585, -0.14, -0.08, T_AXLE, "Schuhhalter vorne"),
        (1.42, 1.58, 0.52, 0.56, -0.26, 0.26, T_SHOE, "Schleifschuh"),
        (1.21, 1.24, 0.60, 0.96, 0.30, 0.34, T_SPRING, "Stromkabel"),
    ],
}


def bogey_shoes_obj(kind="side"):
    o = Obj()
    for (x0, x1, y0, y1, z0, z1, tile, name) in BOGEY_SHOES[kind]:
        for sx in (1, -1):
            o.tile_box(lambda u, v, w, sx=sx: (sx * u, v, w), x0, x1, y0, y1, z0, z1, tile)
    return o.text(f"# S-Bahn-Drehgestell Schleifschuhe {kind} (generiert)\nmtllib third_rail.mtl\n\n")


def bogey_frame_obj():
    o = Obj()
    for (x0, x1, y0, y1, z0, z1, tile, name) in BOGEY_PARTS:
        for sx in (1, -1):
            o.tile_box(lambda u, v, w, sx=sx: (sx * u, v, w), x0, x1, y0, y1, z0, z1, tile)
    for (axis, (cx, cy, cz), a0, a1, r, n, side_tile, cap_tile, name) in BOGEY_ROUND:
        for sx in (1, -1):
            if axis == "x":
                tw = lambda u, v, w, sx=sx, cy=cy, cz=cz: (sx * u, cy + v, cz + w)
            else:
                tw = lambda u, v, w, sx=sx, cx=cx, cz=cz: (sx * (cx + v), u, cz + w)
            o.prism(tw, a0, a1, r, n, side_tile, cap_tile)
    return o.text("# S-Bahn-Drehgestell Rahmen + Schleifschuhe (generiert)\nmtllib third_rail.mtl\n\n")


def bogey_wheels_obj():
    """Ein Radsatz (zwei achteckige Räder + Achse), Mitte im Ursprung, dreht sich um die X-Achse."""
    o = Obj()
    for sx in (1, -1):
        tw = lambda u, v, w, sx=sx: (sx * u, v, w)
        o.prism(tw, 0.88, 1.04, WHEEL_R, 8, T_TREAD, T_WHEEL)          # Lauffläche + Radscheibe
        o.prism(tw, 0.85, 0.88, FLANGE_R, 8, T_FLANGE, T_FLANGE)       # Spurkranz (innen)
        o.prism(tw, 1.04, 1.09, 0.12, 8, T_AXLE, T_CAP)                # Radnabe
    o.prism(lambda u, v, w: (u, v, w), -0.85, 0.85, 0.055, 8, T_AXLE, T_AXLE)  # Achse
    return o.text("# S-Bahn-Drehgestell Radsatz (generiert)\nmtllib third_rail.mtl\n\n")


def make_bogey_texture():
    """Eigene Drehgestell-Textur (64x64, 4x4 Kacheln): dunkle Bleche mit Kanten und Nieten, Räder, Federn."""
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def tile(i):
        return (i % 4) * 16, (i // 4) * 16

    def panel(i, base, edge, light, rivets=True):
        x, y = tile(i)
        d.rectangle([x, y, x + 15, y + 15], fill=base)
        d.rectangle([x, y, x + 15, y + 15], outline=edge)
        d.line([(x + 1, y + 1), (x + 14, y + 1)], fill=light)
        if rivets:
            for (rx, ry) in ((2, 3), (13, 3), (2, 12), (13, 12)):
                d.point((x + rx, y + ry), fill=light)

    panel(T_FRAME, (62, 65, 72, 255), (32, 33, 37, 255), (96, 100, 108, 255))
    panel(T_FRAME_EDGE, (52, 55, 61, 255), (28, 29, 32, 255), (176, 132, 64, 255))      # Messingkante
    x, y = tile(T_SPRING)                                                                 # Schraubenfeder
    d.rectangle([x, y, x + 15, y + 15], fill=(30, 30, 34, 255))
    for yy in range(y + 1, y + 16, 3):
        d.line([(x, yy), (x + 15, yy)], fill=(70, 72, 78, 255))
    panel(T_INSUL, (92, 62, 44, 255), (52, 34, 24, 255), (124, 88, 62, 255), rivets=False)
    x, y = tile(T_SHOE)
    d.rectangle([x, y, x + 15, y + 15], fill=(30, 30, 34, 255))
    d.rectangle([x, y, x + 1, y + 15], fill=(150, 152, 158, 255))                       # blanke Schleiffläche
    panel(T_RED, (140, 34, 34, 255), (80, 18, 18, 255), (190, 70, 70, 255), rivets=False)
    x, y = tile(T_AXLE)
    for i in range(16):
        c = 120 + int(50 * math.sin(i / 15 * math.pi))
        d.line([(x, y + i), (x + 15, y + i)], fill=(c, c + 2, c + 6, 255))
    x, y = tile(T_TREAD)                                                                  # Lauffläche
    for i in range(16):
        c = 150 if i in (0, 15) else 105 + (i % 3) * 6
        d.line([(x + i, y), (x + i, y + 15)], fill=(c, c + 2, c + 6, 255))
    x, y = tile(T_WHEEL)                                                                  # Radscheibe (Achteck)
    d.rectangle([x, y, x + 15, y + 15], fill=(40, 41, 46, 255))
    # Ecken genau wie im Modell (Winkel 22,5° + k·45°), damit der Rand auf der Radkante liegt
    octo = lambda r: [(x + 7.75 + r * math.cos(math.pi / 8 + k * math.pi / 4),
                       y + 7.75 + r * math.sin(math.pi / 8 + k * math.pi / 4)) for k in range(8)]
    d.polygon(octo(8.4), fill=(100, 102, 108, 255))                                      # heller Radreifen
    d.polygon(octo(6.6), fill=(44, 45, 50, 255))                                         # dunkle Radscheibe
    d.polygon(octo(2.8), fill=(150, 152, 158, 255))                                      # Nabe
    for k in range(4):                                                                    # Speichen-Bohrungen
        a = k * math.pi / 2 + math.pi / 4
        d.point((x + 7.5 + 4.2 * math.cos(a), y + 7.5 + 4.2 * math.sin(a)), fill=(24, 24, 28, 255))
    panel(T_FLANGE, (84, 86, 92, 255), (40, 41, 46, 255), (130, 132, 138, 255), rivets=False)
    x, y = tile(T_MOTOR)                                                                  # Motor: Kühlrippen + Messingband
    d.rectangle([x, y, x + 15, y + 15], fill=(48, 50, 56, 255))
    for xx in range(x + 1, x + 16, 2):
        d.line([(xx, y), (xx, y + 15)], fill=(70, 73, 80, 255))
    d.rectangle([x + 6, y, x + 8, y + 15], fill=(176, 132, 64, 255))
    x, y = tile(T_CAP)                                                                    # Deckel mit Schraubenkranz
    d.rectangle([x, y, x + 15, y + 15], fill=(120, 124, 130, 255))
    d.ellipse([x + 2, y + 2, x + 13, y + 13], outline=(70, 72, 78, 255))
    for k in range(6):
        a = k * math.pi / 3
        d.point((x + 7.5 + 4 * math.cos(a), y + 7.5 + 4 * math.sin(a)), fill=(40, 41, 46, 255))
    d.rectangle([x + 6, y + 6, x + 9, y + 9], fill=(176, 132, 64, 255))
    panel(T_BRAKE, (40, 40, 44, 255), (24, 24, 26, 255), (110, 76, 52, 255), rivets=False)
    x, y = tile(T_RUBBER)                                                                 # Luftfeder (Gummibalg)
    d.rectangle([x, y, x + 15, y + 15], fill=(26, 26, 28, 255))
    for yy in (y + 4, y + 8, y + 12):
        d.line([(x, yy), (x + 15, yy)], fill=(50, 50, 54, 255))
    x, y = tile(T_DAMPER)                                                                 # Dämpfer mit gelbem Band
    for i in range(16):
        c = 110 + int(50 * math.sin(i / 15 * math.pi))
        d.line([(x + i, y), (x + i, y + 15)], fill=(c, c + 2, c + 6, 255))
    d.rectangle([x, y + 6, x + 15, y + 8], fill=(232, 186, 24, 255))
    return img


def obj_model_json(obj_path):
    return {
        "parent": "create:block/track/obj_track",
        "loader": "forge:obj",
        "flip_v": True,
        "render_type": "minecraft:cutout_mipped",
        "model": f"{MOD}:models/{obj_path}",
        "textures": {"rail": f"{MOD}:block/third_rail", "warn": f"{MOD}:block/warning_stripes",
                     "bogey": f"{MOD}:block/bogey", "particle": f"{MOD}:block/bogey"},
    }


def make_texture():
    colors = {
        STEEL: (58, 60, 64),
        CONTACT: (168, 170, 174),
        COVER: (218, 218, 210),
        INSULATOR: (120, 82, 60),
        SLEEPER: (88, 86, 82),
        SHOE: (34, 34, 38),
        TREAD: (96, 98, 104),
        RED: (160, 36, 36),
    }
    img = Image.new("RGBA", (TEX_SIZE, TEX_SIZE), (255, 0, 255, 255))
    px = img.load()
    for col in range(TEX_COLUMNS):
        base = colors.get(col, (255, 0, 255))
        for x in range(col * 4, col * 4 + 4):
            for y in range(TEX_SIZE):
                shade = 1.0 + 0.06 * (((x * 7 + y * 13) % 5) - 2) / 2  # leichtes Rauschen
                px[x, y] = tuple(max(0, min(255, int(c * shade))) for c in base) + (255,)
    return img


def draw_arrow(d, kind, x, y):
    """Kleiner gelber Pfeil, der zeigt, von wo der Schleifschuh an die Schiene drückt."""
    c = (244, 194, 40, 255)
    if kind == "bottom":      # von unten nach oben
        d.polygon([(x + 1, y), (x + 3, y + 2), (x - 1, y + 2)], fill=c)
        d.line([(x + 1, y + 2), (x + 1, y + 4)], fill=c)
    elif kind == "top":       # von oben nach unten
        d.polygon([(x + 1, y + 4), (x + 3, y + 2), (x - 1, y + 2)], fill=c)
        d.line([(x + 1, y), (x + 1, y + 2)], fill=c)
    else:                     # seitlich
        d.polygon([(x + 4, y + 2), (x + 2, y), (x + 2, y + 4)], fill=c)
        d.line([(x, y + 2), (x + 2, y + 2)], fill=c)


def make_bogey_icon(with_shoes, kind="side"):
    """16x16-Symbol fürs Drehgestell-Menü von Steam 'n' Rails (Seitenansicht)."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 4, 13, 6], fill=(62, 65, 72, 255))             # Rahmen
    d.rectangle([2, 4, 13, 4], fill=(96, 100, 108, 255))
    d.rectangle([6, 2, 9, 3], fill=(40, 41, 46, 255))              # Drehzapfen
    for cx in (4, 11):                                              # Räder (Achteck)
        d.polygon([(cx - 1, 6), (cx + 1, 6), (cx + 3, 8), (cx + 3, 10), (cx + 1, 12), (cx - 1, 12),
                   (cx - 3, 10), (cx - 3, 8)], fill=(100, 102, 108, 255))
        d.polygon([(cx - 1, 7), (cx + 1, 7), (cx + 2, 8), (cx + 2, 10), (cx + 1, 11), (cx - 1, 11),
                   (cx - 2, 10), (cx - 2, 8)], fill=(44, 45, 50, 255))
        d.point((cx, 9), fill=(176, 132, 64, 255))
    d.line([(0, 13), (15, 13)], fill=(110, 74, 58, 255))           # Schiene
    if with_shoes:
        d.rectangle([7, 7, 8, 8], fill=(30, 30, 34, 255))          # Schleifschuh zwischen den Rädern
        bolt = [(13, 0), (11, 3), (12, 3), (11, 5), (14, 2), (13, 2), (14, 0)]
        d.polygon(bolt, fill=(244, 194, 40, 255))                  # kleiner Blitz = mit Stromabnehmer
        draw_arrow(d, kind, 0, 0)                                  # Pfeil = Bauart der Schleifschuhe
    return img


def make_warning_stripes():
    """Gelb-schwarze Schrägstreifen (Warnanstrich), 16x16."""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = (232, 186, 24, 255) if ((x + y) // 4) % 2 == 0 else (28, 28, 30, 255)
    return img


def make_item_icon(kind="side"):
    """Inventar-Symbol: ein Stück Stromschiene schräg von der Seite, mit Pfeil für die Bauart."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if kind == "top":
        for i in range(12):
            x, y = 2 + i, 12 - i
            d.line([(x, y - 1), (x + 1, y - 1)], fill=(225, 225, 218, 255))   # Schutzbrett
            d.point((x, y + 2), fill=(190, 194, 200, 255))                    # Kontaktfläche oben
            d.line([(x, y + 3), (x, y + 4)], fill=(60, 62, 66, 255))         # Schiene
        for x0 in (4, 10):
            y0 = 14 - (x0 - 2)
            d.line([(x0, y0 + 4), (x0, y0 + 6)], fill=(120, 82, 60, 255))    # Isolatoren
        draw_arrow(d, kind, 11, 11)
        return img
    for i in range(12):
        x, y = 2 + i, 12 - i
        d.line([(x, y), (x + 1, y)], fill=(225, 225, 218, 255))          # Haube oben
        d.point((x, y + 1), fill=(190, 190, 182, 255))                   # Haubenkante
        d.line([(x, y + 2), (x, y + 3)], fill=(60, 62, 66, 255))         # Schiene
        d.point((x, y + 4), fill=(165, 168, 172, 255))                   # Kontaktfläche
    for x0 in (4, 10):                                                   # zwei Stützen
        y0 = 14 - (x0 - 2)
        d.line([(x0, y0 + 4), (x0, y0 + 6)], fill=(40, 40, 42, 255))
    if kind != "side":
        draw_arrow(d, kind, 11, 11)
    return img


def png_bytes(img):
    import io
    b = io.BytesIO()
    img.save(b, format="PNG")
    return b.getvalue()


def main():
    write(os.path.join(ASSETS, "models", "block", "third_rail", "third_rail.mtl"), MTL)

    def model(name, text):
        rel = f"block/third_rail/{name}"
        write(os.path.join(ASSETS, "models", rel + ".obj"), text)
        write_json(os.path.join(ASSETS, "models", rel + ".json"), obj_model_json(rel + ".obj"))

    for kind, t in RAIL_TYPES.items():
        p = t["prefix"]
        for side in ("a", "b"):
            for shape in STRAIGHT_SHAPES:
                model(f"{p}{shape}_{side}", straight_obj(shape, side, kind=kind))
                model(f"{p}{shape}_{side}_cover", straight_obj(shape, side, part="cover", kind=kind))
                model(f"{p}bracket_{shape}_{side}", straight_obj(shape, side, bracket=True, kind=kind))
        for name, mirror in (("ramp", False), ("ramp_mirrored", True)):
            model(f"{p}{name}", ramp_obj(mirror, kind=kind))
            model(f"{p}{name}_cover", ramp_obj(mirror, part="cover", kind=kind))
        model(f"{p}curve_rail", curve_obj(kind=kind))
        model(f"{p}curve_rail_cover", curve_obj(part="cover", kind=kind))
        model(f"{p}curve_bracket", curve_obj(bracket=True, kind=kind))

    bogey_models = [("sbahn_frame", bogey_frame_obj), ("sbahn_wheels", bogey_wheels_obj)]
    bogey_models += [(RAIL_TYPES[k]["prefix"] + "sbahn_shoes", lambda k=k: bogey_shoes_obj(k)) for k in RAIL_TYPES]
    for name, fn in bogey_models:
        rel = f"block/bogey/{name}"
        write(os.path.join(ASSETS, "models", rel + ".obj"), fn())
        write(os.path.join(ASSETS, "models", "block", "bogey", "third_rail.mtl"), MTL)
        write_json(os.path.join(ASSETS, "models", rel + ".json"), obj_model_json(rel + ".obj"))


    write(os.path.join(ASSETS, "textures", "block", "third_rail.png"), png_bytes(make_texture()))
    write(os.path.join(ASSETS, "textures", "block", "warning_stripes.png"), png_bytes(make_warning_stripes()))
    write(os.path.join(ASSETS, "textures", "block", "bogey.png"), png_bytes(make_bogey_texture()))
    for name, shoes, kind in (("sbahn", True, "side"), ("sbahn_bottom", True, "bottom"),
                              ("sbahn_top", True, "top"), ("sbahn_plain", False, "side")):
        write(os.path.join(ASSETS, "textures", "gui", "bogey_icons", name + "_icon.png"),
              png_bytes(make_bogey_icon(shoes, kind)))

    # Stromabnehmer
    write_json(os.path.join(ASSETS, "models", "block", "current_collector.json"), pickup_model())
    write_json(os.path.join(ASSETS, "blockstates", "current_collector.json"), {"variants": {
        f"facing={facing}": ({"model": f"{MOD}:block/current_collector", "y": y} if y else
                             {"model": f"{MOD}:block/current_collector"})
        for facing, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270))}})
    write_json(os.path.join(ASSETS, "models", "item", "current_collector.json"),
               {"parent": f"{MOD}:block/current_collector"})
    write_json(os.path.join(DATA, MOD, "loot_tables", "blocks", "current_collector.json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                   "conditions": [{"condition": "minecraft:survives_explosion"}],
                   "entries": [{"type": "minecraft:item", "name": f"{MOD}:current_collector"}]}],
    })
    write_json(os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json"),
               {"replace": False, "values": [f"{MOD}:current_collector"]})
    write_json(os.path.join(DATA, MOD, "recipes", "current_collector.json"), {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": "create:andesite_alloy"}, {"item": "create:iron_sheet"},
                        {"item": "create:copper_sheet"}],
        "result": {"item": f"{MOD}:current_collector", "count": 2},
    })
    items = (("third_rail", "side"), ("third_rail_bottom", "bottom"), ("third_rail_top", "top"))
    for item, kind in items:
        write(os.path.join(ASSETS, "textures", "item", item + ".png"), png_bytes(make_item_icon(kind)))
        write_json(os.path.join(ASSETS, "models", "item", item + ".json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"{MOD}:item/{item}"},
        })
    # Bauart in der Werkbank umwandeln: seitlich -> von unten -> von oben -> seitlich
    for i, (item, kind) in enumerate(items):
        nxt = items[(i + 1) % len(items)][0]
        write_json(os.path.join(DATA, MOD, "recipes", f"{nxt}_from_{item}.json"), {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [{"item": f"{MOD}:{item}"}],
            "result": {"item": f"{MOD}:{nxt}"},
        })

    # Rezept: 2 Eisenbleche + 1 Andesitlegierung + 1 weißer Farbstoff = 8 Stromschienen
    write_json(os.path.join(DATA, MOD, "recipes", "third_rail.json"), {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": "create:iron_sheet"}, {"item": "create:iron_sheet"},
                        {"item": "create:andesite_alloy"}, {"item": "minecraft:white_dye"}],
        "result": {"item": f"{MOD}:third_rail", "count": 8},
    })

    lang = {
        "de_de": {
            f"item.{MOD}.third_rail": "Stromschiene (seitlich bestrichen)",
            f"item.{MOD}.third_rail_bottom": "Stromschiene (von unten bestrichen)",
            f"item.{MOD}.third_rail_top": "Stromschiene (von oben bestrichen)",
            f"{MOD}.tooltip.type.side": "Seitlich bestrichen – z. B. S-Bahn Hamburg",
            f"{MOD}.tooltip.type.bottom": "Von unten bestrichen – z. B. S-Bahn Berlin",
            f"{MOD}.tooltip.type.top": "Von oben bestrichen – z. B. London, New York",
            f"{MOD}.tooltip.1": "Wird auf bestehende Create-Gleise gelegt.",
            f"{MOD}.tooltip.2": "Shift + Mausrad: Seite wechseln",
            f"{MOD}.tooltip.3": "Rechtsklick auf Gleis: Anfang, nochmal: Ende",
            f"{MOD}.tooltip.4": "Rechtsklick auf Kurve: ganze Kurve belegen",
            f"{MOD}.tooltip.5": "Shift + Rechtsklick auf Gleis/Kurve: entfernen",
            f"{MOD}.hint.no_start": "Seite %s  |  Shift+Mausrad: Seite wechseln  |  Rechtsklick auf Gleis: Anfang setzen",
            f"{MOD}.hint.has_start": "Seite %s  |  Rechtsklick auf Gleis: Ende setzen  |  Shift+Rechtsklick in die Luft: abbrechen",
            f"{MOD}.hint.curve": "Kurve  |  Seite %s  |  Shift+Mausrad: Seite wechseln  |  Rechtsklick: ganze Kurve belegen  |  Shift+Rechtsklick: entfernen",
            f"{MOD}.msg.placed_curve": "Stromschiene auf Kurve verlegt (%s Stromschienen verbraucht)",
            f"{MOD}.msg.already": "Auf dieser Seite liegt schon eine Stromschiene",
            f"block.{MOD}.current_collector": "Stromabnehmer",
            f"{MOD}.tooltip.collector.1": "Seitlich an ein Drehgestell setzen (Seitenfläche anklicken).",
            f"{MOD}.tooltip.collector.2": "Der Schleifschuh liegt dann an der Stromschiene an.",
            f"{MOD}.bogey.style.sbahn": "S-Bahn-Drehgestell (Stromabnehmer seitlich)",
            f"{MOD}.bogey.style.sbahn_bottom": "S-Bahn-Drehgestell (Stromabnehmer von unten)",
            f"{MOD}.bogey.style.sbahn_top": "S-Bahn-Drehgestell (Stromabnehmer von oben)",
            f"{MOD}.bogey.style.sbahn_plain": "S-Bahn-Drehgestell (ohne Stromabnehmer)",
            f"{MOD}.gui.bogey_menu.category.sbahn": "Third-Rail-Systems",
            f"{MOD}.msg.cover_set": "Abdeckung aus %s (%s Stücke)",
            f"{MOD}.msg.cover_reset": "Abdeckung zurückgesetzt (%s Stücke)",
            f"{MOD}.hint.cover": "Abdeckung  |  Rechtsklick: dieses Stück  |  Shift+Rechtsklick: ganzer Abschnitt",
            f"{MOD}.hint.cover_reset": "Abdeckung  |  Rechtsklick: zurücksetzen  |  Shift+Rechtsklick: ganzer Abschnitt",
            f"{MOD}.msg.start_set": "Anfang gesetzt – jetzt das Ende anklicken",
            f"{MOD}.msg.cancelled": "Auswahl abgebrochen",
            f"{MOD}.msg.placed": "Stromschiene verlegt (%s Blöcke)",
            f"{MOD}.msg.removed": "Stromschiene entfernt",
            f"{MOD}.msg.not_enough": "Nicht genug Stromschienen: %s benötigt",
            f"{MOD}.error.not_straight": "Hier ist kein gerades Gleis (Kurven: direkt auf die Kurve klicken)",
            f"{MOD}.error.different_track": "Anfang und Ende liegen nicht auf demselben geraden Gleis",
            f"{MOD}.error.not_in_line": "Anfang und Ende liegen nicht in einer Linie",
            f"{MOD}.error.too_long": "Zu lang: höchstens %s Blöcke auf einmal",
            f"{MOD}.error.gap": "Unterbrechung im Gleis bei %s, %s, %s",
            f"{MOD}.error.too_far": "Zu weit entfernt",
            f"{MOD}.error.unsupported_gauge": "Auf dieser Spurweite (Breitspur, Schmalspur, Monorail) passt keine Stromschiene",
        },
        "en_us": {
            f"item.{MOD}.third_rail": "Third Rail (Side Contact)",
            f"item.{MOD}.third_rail_bottom": "Third Rail (Bottom Contact)",
            f"item.{MOD}.third_rail_top": "Third Rail (Top Contact)",
            f"{MOD}.tooltip.type.side": "Side contact – e.g. Hamburg S-Bahn",
            f"{MOD}.tooltip.type.bottom": "Bottom contact – e.g. Berlin S-Bahn",
            f"{MOD}.tooltip.type.top": "Top contact – e.g. London, New York",
            f"{MOD}.tooltip.1": "Placed onto existing Create tracks.",
            f"{MOD}.tooltip.2": "Shift + Scroll: switch side",
            f"{MOD}.tooltip.3": "Right-click track: start, again: end",
            f"{MOD}.tooltip.4": "Right-click curve: cover the whole curve",
            f"{MOD}.tooltip.5": "Shift + Right-click track/curve: remove",
            f"{MOD}.hint.no_start": "Side %s  |  Shift+Scroll: switch side  |  Right-click track: set start",
            f"{MOD}.hint.has_start": "Side %s  |  Right-click track: set end  |  Shift+Right-click air: cancel",
            f"{MOD}.hint.curve": "Curve  |  Side %s  |  Shift+Scroll: switch side  |  Right-click: cover whole curve  |  Shift+Right-click: remove",
            f"{MOD}.msg.placed_curve": "Third rail placed on curve (%s third rails used)",
            f"{MOD}.msg.already": "There already is a third rail on this side",
            f"block.{MOD}.current_collector": "Third Rail Shoe",
            f"{MOD}.tooltip.collector.1": "Place on the side of a bogey (click its side face).",
            f"{MOD}.tooltip.collector.2": "The collector shoe then touches the third rail.",
            f"{MOD}.bogey.style.sbahn": "S-Bahn Bogey (Side Contact Shoes)",
            f"{MOD}.bogey.style.sbahn_bottom": "S-Bahn Bogey (Bottom Contact Shoes)",
            f"{MOD}.bogey.style.sbahn_top": "S-Bahn Bogey (Top Contact Shoes)",
            f"{MOD}.bogey.style.sbahn_plain": "S-Bahn Bogey (No Collector)",
            f"{MOD}.gui.bogey_menu.category.sbahn": "Third-Rail-Systems",
            f"{MOD}.msg.cover_set": "Cover made of %s (%s pieces)",
            f"{MOD}.msg.cover_reset": "Cover reset (%s pieces)",
            f"{MOD}.hint.cover": "Cover  |  Right-click: this piece  |  Shift+Right-click: whole section",
            f"{MOD}.hint.cover_reset": "Cover  |  Right-click: reset  |  Shift+Right-click: whole section",
            f"{MOD}.msg.start_set": "Start set – now click the end",
            f"{MOD}.msg.cancelled": "Selection cancelled",
            f"{MOD}.msg.placed": "Third rail placed (%s blocks)",
            f"{MOD}.msg.removed": "Third rail removed",
            f"{MOD}.msg.not_enough": "Not enough third rails: %s needed",
            f"{MOD}.error.not_straight": "No straight track here (curves: click the curve itself)",
            f"{MOD}.error.different_track": "Start and end are not on the same straight track",
            f"{MOD}.error.not_in_line": "Start and end are not in a line",
            f"{MOD}.error.too_long": "Too long: at most %s blocks at once",
            f"{MOD}.error.gap": "Gap in the track at %s, %s, %s",
            f"{MOD}.error.too_far": "Too far away",
            f"{MOD}.error.unsupported_gauge": "Third rails don't fit this gauge (wide, narrow or monorail)",
        },
    }
    for code, entries in lang.items():
        write_json(os.path.join(ASSETS, "lang", code + ".json"), entries)

    # Deko-Blöcke (Warnschild, Automaten) stehen in einem eigenen Skript
    import importlib.util
    spec = importlib.util.spec_from_file_location(
        "generate_deco", os.path.join(os.path.dirname(os.path.abspath(__file__)), "generate_deco.py"))
    deco = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(deco)
    deco.main()
    print("Fertig.")


if __name__ == "__main__":
    main()
