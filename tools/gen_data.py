"""Writes the structure tokens' block and item data of both versions, and their textures.

Usage: python3 tools/gen_data.py  (needs Pillow). Run it after changing TOKENS; commit the output.
Files with the same format in both versions go to src/main/resources, the others to versions/<v>/src/generated."""
import json, pathlib, random, zlib
from PIL import Image

MOD = "villagesim"
MAIN = pathlib.Path("src/main/resources")
VERSIONS = {"1.21.1": pathlib.Path("versions/1.21.1/src/generated/resources"),
            "26.3": pathlib.Path("versions/26.3/src/generated/resources")}

FRAME, BAD, PARCHMENT, INK, GOLD = (98, 70, 40), (190, 48, 40), (222, 204, 170), (70, 48, 34), (214, 166, 52)
RED, GREEN, WOOD = (150, 52, 60), (86, 116, 60), (150, 104, 56)

# building type -> (the item crafted with paper, picture rows of the 8x8 emblem)
TOKENS = {
    "town_hall": ("minecraft:gold_ingot", ["...gg...", "..gggg..", ".gggggg.", ".i.ii.i.", ".i.ii.i.",
                                           ".i.ii.i.", "iiiiiiii", "........"]),
    "home": ("#minecraft:wool", ["........", "w.......", "wpprrrrr", "wpprrrrr", "wwwwwwww", "w......w",
                                 "w......w", "........"]),
    "storage": ("minecraft:chest", ["........", ".iiiiii.", "iwwwwwwi", "iiiggiii", "iwwggwwi", "iwwwwwwi",
                                    "iiiiiiii", "........"]),
}
EMBLEM = {"g": GOLD, "i": INK, "w": WOOD, "r": RED, "p": (245, 245, 240)}


def write(root, path, data):
    target = root / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, indent=2) + "\n")


def texture(name, emblem, frame):
    """A framed parchment plate filling the middle 10x10 pixels, which is what the block model shows."""
    image = Image.new("RGBA", (16, 16))
    noise = random.Random(zlib.crc32(name.encode()))
    for x in range(3, 13):
        for y in range(3, 13):
            if x in (3, 12) or y in (3, 12):
                colour = frame
            else:
                colour = EMBLEM.get(emblem[y - 4][x - 4], PARCHMENT)
            shade = noise.randint(-6, 6)
            image.putpixel((x, y), tuple(max(0, min(255, c + shade)) for c in colour) + (255,))
    target = MAIN / f"assets/{MOD}/textures/block/{name}.png"
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


def token(building, ingredient, emblem):
    name = f"{building}_token"
    variants = {}
    for valid, suffix, frame in (("true", "", FRAME), ("false", "_invalid", BAD)):
        texture(name + suffix, emblem, frame)
        # A plate one pixel thick on the wall behind, drawn for a token facing north.
        face = {"uv": [3, 3, 13, 13], "texture": "#plate"}
        edge = {"uv": [3, 3, 13, 4], "texture": "#plate"}
        write(MAIN, f"assets/{MOD}/models/block/{name}{suffix}.json", {
            "textures": {"plate": f"{MOD}:block/{name}{suffix}", "particle": f"{MOD}:block/{name}{suffix}"},
            "elements": [{"from": [3, 3, 15], "to": [13, 13, 16], "faces": {
                "north": face, "up": edge, "down": edge, "east": edge, "west": edge}}]})
        for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            variants[f"facing={facing},valid={valid}"] = {"model": f"{MOD}:block/{name}{suffix}"} | (
                {"y": turn} if turn else {})
    write(MAIN, f"assets/{MOD}/blockstates/{name}.json", {"variants": variants})
    write(MAIN, f"assets/{MOD}/models/item/{name}.json", {
        "parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{name}"}})  # both versions
    write(MAIN, f"assets/{MOD}/items/{name}.json", {
        "model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"}})  # 26.3
    write(MAIN, f"data/{MOD}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    recipe = {"type": "minecraft:crafting_shapeless", "category": "misc",
              "result": {"id": f"{MOD}:{name}", "count": 1}}
    paper = "minecraft:paper"
    old = [{"tag": i[1:]} if i.startswith("#") else {"item": i} for i in (paper, ingredient)]
    write(VERSIONS["1.21.1"], f"data/{MOD}/recipe/{name}.json", recipe | {"ingredients": old})
    write(VERSIONS["26.3"], f"data/{MOD}/recipe/{name}.json", recipe | {"ingredients": [paper, ingredient]})


if __name__ == "__main__":
    for building, (ingredient, emblem) in TOKENS.items():
        token(building, ingredient, emblem)
    print("wrote", len(TOKENS), "token(s)")
