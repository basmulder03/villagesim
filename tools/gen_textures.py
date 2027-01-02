"""Draws the villager's skin and clothing pieces and lists them in the default wardrobe (original art, deterministic).

Usage: python3 tools/gen_textures.py  (needs Pillow). The box layout matches client/VillagerParts."""
import json, pathlib, random, shutil, zlib
from PIL import Image
import accessories

OUT = pathlib.Path("src/main/resources/assets/villagesim/textures/entity/villager")
WARDROBE = pathlib.Path("src/main/resources/data/villagesim/wardrobe/default.json")
SHAPES = pathlib.Path("src/main/resources/assets/villagesim/accessories.json")

HEAD, NOSE, BODY, LEG, ARM = (0, 0, 8, 10, 8), (32, 0, 2, 4, 2), (16, 20, 8, 12, 6), (0, 20, 4, 12, 4), \
    (44, 20, 4, 12, 4)
BACK_HAIR, SKIRT, HAT, BRIM = (0, 40, 8, 11, 1), (24, 40, 9, 8, 7), (0, 56, 8, 10, 8), (0, 76, 10, 1, 10)
LID = (58, 56)  # a flat piece: the front face starts at the texture offset
SIDES = ("front", "back", "left", "right")

SKINS = {"fair": (212, 170, 136), "tan": (186, 138, 102), "brown": (140, 98, 70)}
HAIR = {"brown": (92, 60, 38), "black": (40, 32, 30), "blond": (196, 160, 90), "red": (150, 72, 38),
        "grey": (150, 146, 140)}
CLOTH = {"green": (92, 110, 62), "red": (138, 58, 66), "blue": (66, 88, 128), "ochre": (168, 126, 58),
         "grey": (104, 104, 108)}
DARK = {"brown": (90, 70, 50), "black": (48, 44, 46), "moss": (70, 80, 54), "blue": (52, 62, 92)}
LEATHER = {"brown": (82, 56, 36), "black": (40, 34, 30), "tan": (136, 100, 64)}
TRIM, BELT = (222, 204, 170), (98, 68, 40)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


class Sheet:
    def __init__(self, seed):
        self.image = Image.new("RGBA", (64, 96))
        self.random = random.Random(zlib.crc32(seed.encode()))

    def rect(self, x, y, w, h, colour, grain=6):
        for i in range(x, x + w):
            for j in range(y, y + h):
                shade = self.random.randint(-grain, grain)
                self.image.putpixel((i, j), tuple(max(0, min(255, c + shade)) for c in colour) + (255,))

    def box(self, box, colour, names=None):
        for name, area in faces(*box).items():
            if names is None or name in names:
                self.rect(*area, colour)

    def face(self, box, name, dx, dy, w, h, colour, grain=4):
        x, y, _, _ = faces(*box)[name]
        self.rect(x + dx, y + dy, w, h, colour, grain)

    def band(self, box, top, height, colour, names=SIDES):
        """A horizontal stripe round a box."""
        for name in names:
            self.face(box, name, 0, top, faces(*box)[name][2], height, colour)


def skin(tone, female, sheet):
    base = SKINS[tone]
    darker = tuple(int(c * 0.82) for c in base)
    for part in (HEAD, BODY, LEG, ARM):
        sheet.box(part, base)
    sheet.box(NOSE, darker)
    for x in (1, 5):
        sheet.face(HEAD, "front", x, 3, 2, 1, (70, 48, 34), 0)
        sheet.face(HEAD, "front", x, 4, 1, 1, (245, 245, 240), 0)
        sheet.face(HEAD, "front", x + 1, 4, 1, 1, (74, 104, 62) if female else (60, 80, 120), 0)
    if female:
        sheet.face(HEAD, "front", 0, 4, 1, 1, (60, 40, 30), 0)
        sheet.face(HEAD, "front", 7, 4, 1, 1, (60, 40, 30), 0)
    sheet.face(HEAD, "front", 2, 8, 4, 1, (168, 92, 84) if female else (140, 90, 76), 0)
    sheet.rect(*LID, 2, 1, darker, 0)  # closed eyelids
    for x, colour in enumerate(accessories.MATERIALS.values()):  # what glasses and jewellery are made of
        sheet.rect(2 * x, accessories.SWATCH_ROW - 1, 2, 2, colour, 0)


def hair(style, colour, sheet):
    c = HAIR[colour]
    if style == "balding":
        sheet.band(HEAD, 3, 3, c, ("back", "left", "right"))
        return
    sheet.box(HEAD, c, names={"top"})
    length = {"short": 4, "shaggy": 7, "long": 8, "bun": 6}[style]
    sheet.band(HEAD, 0, length, c, ("back", "left", "right"))
    sheet.face(HEAD, "front", 0, 0, 8, 2, c)
    if style == "shaggy":
        sheet.face(HEAD, "front", 1, 2, 2, 1, c)
        sheet.face(HEAD, "front", 6, 2, 1, 1, c)
    if style == "long":
        sheet.face(HEAD, "front", 0, 2, 1, 5, c)
        sheet.face(HEAD, "front", 7, 2, 1, 5, c)
        sheet.box(BACK_HAIR, c)
    if style == "bun":
        x, y, _, _ = faces(*BACK_HAIR)["back"]
        sheet.rect(x + 2, y + 1, 4, 4, c)
        x, y, _, _ = faces(*BACK_HAIR)["front"]
        sheet.rect(x + 2, y + 1, 4, 4, c)


def trousers(colour, sheet):
    c = DARK[colour]
    sheet.box(LEG, c, names=set(SIDES) | {"top"})
    sheet.band(BODY, 9, 3, c)
    sheet.band(BODY, 8, 1, BELT)


def skirt(colour, sheet):
    c = CLOTH[colour]
    sheet.box(SKIRT, c, names=set(SIDES) | {"top"})
    sheet.band(SKIRT, 7, 1, TRIM)
    sheet.band(LEG, 0, 12, tuple(int(v * 0.6) for v in c))
    sheet.band(BODY, 9, 3, c)


def shoes(colour, sheet):
    sheet.band(LEG, 9, 3, LEATHER[colour])
    sheet.box(LEG, LEATHER[colour], names={"bottom"})


def sleeves(c, sheet, length=7):
    sheet.box(ARM, c, names={"top"})
    sheet.band(ARM, 0, length, c)


def tunic(colour, sheet):
    c = CLOTH[colour]
    sheet.band(BODY, 0, 10, c)
    sheet.box(BODY, c, names={"top"})
    sheet.band(BODY, 8, 1, BELT)
    sheet.face(BODY, "front", 3, 0, 2, 3, TRIM)
    sheet.face(BODY, "front", 3, 8, 2, 1, (214, 186, 90))
    sleeves(c, sheet)
    sheet.band(ARM, 6, 1, TRIM)


def vest(colour, sheet):
    c = CLOTH[colour]
    sheet.band(BODY, 0, 9, TRIM)
    sheet.box(BODY, c, names={"top"})
    sheet.band(BODY, 0, 9, c, ("back", "left", "right"))
    sheet.face(BODY, "front", 0, 0, 3, 9, c)
    sheet.face(BODY, "front", 5, 0, 3, 9, c)
    sleeves(TRIM, sheet)


def apron(colour, sheet):
    c = CLOTH[colour]
    sheet.band(BODY, 0, 10, c)
    sheet.box(BODY, c, names={"top"})
    sheet.face(BODY, "front", 1, 3, 6, 9, TRIM)
    sheet.face(BODY, "front", 1, 0, 1, 3, TRIM)
    sheet.face(BODY, "front", 6, 0, 1, 3, TRIM)
    sleeves(c, sheet, 5)


def straw_hat(_, sheet):
    straw = (208, 176, 98)
    sheet.box(HAT, straw, names={"top"})
    sheet.band(HAT, 0, 2, straw)
    sheet.band(HAT, 1, 1, (140, 60, 50))
    sheet.box(BRIM, straw)


def cap(colour, sheet):
    c = CLOTH[colour]
    sheet.box(HAT, c, names={"top"})
    sheet.band(HAT, 0, 2, c)
    sheet.face(HAT, "front", 0, 2, 8, 1, tuple(int(v * 0.6) for v in c))


def pieces():
    """(slot, name, sex or None, painter, argument)"""
    for tone in SKINS:
        for female in (False, True):
            sex = "female" if female else "male"
            yield "skin", f"{tone}_{sex}", sex, lambda s, t=tone, f=female: skin(t, f, s)
    for colour in HAIR:
        for style, sex in (("short", "male"), ("shaggy", "male"), ("balding", "male"), ("long", "female"),
                           ("bun", "female")):
            yield "hair", f"{style}_{colour}", sex, lambda s, st=style, c=colour: hair(st, c, s)
    for colour in DARK:
        yield "legs", f"trousers_{colour}", None, lambda s, c=colour: trousers(c, s)
    for colour in CLOTH:
        yield "legs", f"skirt_{colour}", "female", lambda s, c=colour: skirt(c, s)
        for painter in (tunic, vest, apron):
            yield "top", f"{painter.__name__}_{colour}", None, lambda s, p=painter, c=colour: p(c, s)
        yield "hat", f"cap_{colour}", None, lambda s, c=colour: cap(c, s)
    for colour in LEATHER:
        yield "shoes", f"shoes_{colour}", None, lambda s, c=colour: shoes(c, s)
    yield "hat", "straw", None, lambda s: straw_hat(None, s)


# How often the extras are worn. Kept low: most villagers have none, so the ones who do stand out.
CHANCES = {"glasses": 0.12, "earrings": 0.15, "pendant": 0.08, "wrist": 0.12}


# Job theme -> the start of the names it wears, per clothing slot. Each job reads by its colours and hat.
JOB_CLOTHES = {
    "farmer": {"top": ("vest_ochre", "vest_green", "tunic_ochre"), "legs": ("trousers_brown", "skirt_ochre"),
               "shoes": ("shoes_brown",), "hat": ("straw",)},
    "lumberjack": {"top": ("vest_red", "tunic_red"), "legs": ("trousers_moss", "trousers_brown"),
                   "shoes": ("shoes_black",), "hat": ("cap_green",)},
    "cook": {"top": ("apron_grey", "apron_red"), "legs": ("trousers_black", "skirt_grey"), "hat": ("cap_grey",)},
    "courier": {"top": ("tunic_blue",), "legs": ("trousers_black", "trousers_blue", "skirt_blue"),
                "shoes": ("shoes_tan",), "hat": ("cap_blue",)},
    "builder": {"top": ("vest_ochre", "tunic_red"), "legs": ("trousers_blue", "trousers_brown"), "shoes": ("shoes_black",),
                "hat": ("cap_grey", "cap_blue")},
    "miner": {"top": ("tunic_grey", "vest_ochre"), "legs": ("trousers_brown", "trousers_black"), "shoes": ("shoes_black",),
              "hat": ("cap_red", "cap_grey")},
    "merchant": {"top": ("vest_blue",), "legs": ("trousers_brown", "skirt_ochre"), "shoes": ("shoes_tan",),
                 "hat": ("straw",)},
    "guard": {"top": ("tunic_grey",), "legs": ("trousers_black",), "shoes": ("shoes_black",), "hat": ("cap_red",)},
}


if __name__ == "__main__":
    shutil.rmtree(OUT, ignore_errors=True)
    slots = {}
    for slot, name, sex, paint in pieces():
        sheet = Sheet(f"{slot}/{name}")
        paint(sheet)
        (OUT / slot).mkdir(parents=True, exist_ok=True)
        sheet.image.save(OUT / slot / f"{name}.png")
        slots.setdefault(slot, []).append({"name": name} | ({"sex": sex} if sex else {}))
    shapes = []
    for slot, name, sex, anchor, boxes in accessories.catalogue():
        if slot != "gear":  # given by the job file, never picked at random
            slots.setdefault(slot, []).append({"name": name} | ({"sex": sex} if sex else {}))
        shapes.append({"slot": slot, "name": name, "anchor": anchor, "boxes": boxes})
    SHAPES.write_text(json.dumps({"materials": list(accessories.MATERIALS), "swatch_row": accessories.SWATCH_ROW,
                                  "pieces": shapes}, separators=(",", ":")) + "\n")
    WARDROBE.parent.mkdir(parents=True, exist_ok=True)
    WARDROBE.write_text(json.dumps({"chances": CHANCES | {"hat": 0.25}, "slots": slots}, indent=2) + "\n")
    for theme, wanted in JOB_CLOTHES.items():
        chosen = {slot: [piece for piece in names if slot not in wanted or piece["name"].startswith(wanted[slot])]
                  for slot, names in slots.items()}
        WARDROBE.with_name(f"{theme}.json").write_text(
            json.dumps({"chances": CHANCES | {"hat": 1.0}, "slots": chosen}, indent=2) + "\n")
    print({slot: len(names) for slot, names in slots.items()})
