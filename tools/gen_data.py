"""Writes the data and textures of the structure tokens (blocks) and profession tokens (items), for both versions.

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
# job -> (the item crafted with paper, emblem)
JOBS = {
    "farmer": ("minecraft:wooden_hoe", ["........", ".wwwww..", ".....wi.", "....w.i.", "...w....", "..w.....",
                                        ".w......", "........"]),
    "lumberjack": ("minecraft:wooden_axe", ["....ii..", "...iiii.", "...wiii.", "..w.ii..", "..w.....", ".w......",
                                            ".w......", "........"]),
    "cook": ("minecraft:bowl", ["..i..i..", "...i..i.", "..i..i..", "........", "wwwwwwww", ".wwwwww.",
                                "..wwww..", "........"]),
    "courier": ("minecraft:leather", ["........", "..iiii..", "..i..i..", "wwwwwwww", "wwwggwww", "wwwwwwww",
                                      "wwwwwwww", "........"]),
    "guard": ("minecraft:wooden_sword", ["rrrrrrrr", "rrrggrrr", "rrggggrr", "rrrggrrr", "rrrggrrr", ".rrrrrr.",
                                         "..rrrr..", "...rr..."]),
}
EMBLEM = {"g": GOLD, "i": INK, "w": WOOD, "r": RED, "p": (245, 245, 240)}


def write(root, path, data):
    target = root / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, indent=2) + "\n")


def texture(name, emblem, frame, folder="block"):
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
    target = MAIN / f"assets/{MOD}/textures/{folder}/{name}.png"
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


BLOCK_NAMES = {f"{building}_token" for building in TOKENS}


def item_models(name):
    write(MAIN, f"assets/{MOD}/models/item/{name}.json", {  # both versions
        "parent": "minecraft:item/generated", "textures": {
            "layer0": f"{MOD}:{'block' if name in BLOCK_NAMES else 'item'}/{name}"}})
    write(MAIN, f"assets/{MOD}/items/{name}.json", {  # 26.3
        "model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"}})


def recipe(name, ingredient):
    shapeless = {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "result": {"id": f"{MOD}:{name}", "count": 1}}
    paper = "minecraft:paper"
    old = [{"tag": i[1:]} if i.startswith("#") else {"item": i} for i in (paper, ingredient)]
    write(VERSIONS["1.21.1"], f"data/{MOD}/recipe/{name}.json", shapeless | {"ingredients": old})
    write(VERSIONS["26.3"], f"data/{MOD}/recipe/{name}.json", shapeless | {"ingredients": [paper, ingredient]})


def job_token(job, ingredient, emblem):
    """Like a structure token, with a green frame, as a plain item."""
    name = f"{job}_token"
    texture(name, emblem, GREEN, "item")
    item_models(name)
    recipe(name, ingredient)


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
    item_models(name)
    write(MAIN, f"data/{MOD}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    recipe(name, ingredient)


if __name__ == "__main__":
    for building, (ingredient, emblem) in TOKENS.items():
        token(building, ingredient, emblem)
    for job, (ingredient, emblem) in JOBS.items():
        job_token(job, ingredient, emblem)
    print("wrote", len(TOKENS), "structure and", len(JOBS), "profession token(s)")
