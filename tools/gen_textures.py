"""Draws the mod's textures (original art, deterministic). Usage: python3 tools/gen_textures.py  (needs Pillow)

The box layout matches client/VillagerParts."""
import pathlib, random
from PIL import Image

OUT = pathlib.Path("src/main/resources/assets/villagesim/textures")


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


class Sheet:
    def __init__(self, seed):
        self.image = Image.new("RGBA", (64, 64))
        self.random = random.Random(seed)

    def rect(self, x, y, w, h, colour, grain=6):
        for i in range(x, x + w):
            for j in range(y, y + h):
                shade = self.random.randint(-grain, grain)
                self.image.putpixel((i, j), tuple(max(0, min(255, c + shade)) for c in colour) + (255,))

    def box(self, box, colour, names=None):
        for name, area in faces(*box).items():
            if names is None or name in names:
                self.rect(*area, colour)

    def face(self, box, name, dx, dy, w, h, colour, grain=0):
        x, y, _, _ = faces(*box)[name]
        self.rect(x + dx, y + dy, w, h, colour, grain)


def villager(female):
    sheet = Sheet(2 if female else 1)
    skin, hair = (197, 152, 116), (130, 72, 40) if female else (72, 50, 34)
    shirt, trim = ((138, 58, 66), (226, 207, 170)) if female else ((92, 110, 62), (196, 160, 96))
    trousers, boots, belt = (90, 74, 62) if not female else (116, 50, 60), (52, 38, 28), (98, 68, 40)
    head, nose, body, leg, arm = (0, 0, 8, 10, 8), (32, 0, 2, 4, 2), (16, 20, 8, 12, 6), (0, 20, 4, 12, 4), \
        (44, 20, 4, 12, 4)

    sheet.box(head, skin)
    sheet.box(nose, (180, 132, 100))
    sheet.box(head, hair, names={"top", "back"})
    for side in ("left", "right"):
        sheet.face(head, side, 0, 0, 8, 7 if female else 4, hair, 6)
    sheet.face(head, "front", 0, 0, 8, 2, hair, 6)
    if female:
        sheet.face(head, "front", 0, 2, 1, 5, hair, 6)
        sheet.face(head, "front", 7, 2, 1, 5, hair, 6)
    for x in (1, 5):
        sheet.face(head, "front", x, 3, 2, 1, (60, 42, 30))
        sheet.face(head, "front", x, 4, 1, 1, (245, 245, 240))
        sheet.face(head, "front", x + 1, 4, 1, 1, (74, 104, 62) if female else (60, 80, 120))
    sheet.face(head, "front", 2, 8, 4, 1, (150, 88, 76))
    if not female:
        sheet.face(head, "front", 0, 7, 1, 3, hair, 6)
        sheet.face(head, "front", 7, 7, 1, 3, hair, 6)
        sheet.face(head, "front", 1, 9, 6, 1, hair, 6)

    sheet.box(body, shirt)
    for name in ("front", "back", "left", "right"):
        width = faces(*body)[name][2]
        sheet.face(body, name, 0, 8, width, 1, belt, 4)
        sheet.face(body, name, 0, 11, width, 1, trim, 4)
    sheet.face(body, "front", 3, 0, 2, 3, trim, 3)
    sheet.face(body, "front", 3, 8, 2, 1, (214, 186, 90))
    if female:
        sheet.face(body, "front", 1, 4, 6, 7, trim, 5)  # apron

    sheet.box(leg, trousers)
    for name in ("front", "back", "left", "right"):
        sheet.face(leg, name, 0, 9, 4, 3, boots, 4)
    sheet.box(leg, boots, names={"bottom"})

    sheet.box(arm, shirt)
    for name in ("front", "back", "left", "right"):
        sheet.face(arm, name, 0, 7, 4, 1, trim, 4)
        sheet.face(arm, name, 0, 8, 4, 4, skin, 4)
    sheet.box(arm, skin, names={"bottom"})

    sheet.box((0, 40, 8, 11, 1), hair)  # long hair, shown on women only
    return sheet.image


if __name__ == "__main__":
    folder = OUT / "entity/villager"
    folder.mkdir(parents=True, exist_ok=True)
    villager(False).save(folder / "male.png")
    villager(True).save(folder / "female.png")
    print("wrote", folder)
