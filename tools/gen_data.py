"""Writes the block and item data of both versions, and their textures, from one description.

Usage: python3 tools/gen_data.py  (needs Pillow). Run it after changing BLOCKS; commit the output.
Files with the same format in both versions go to src/main/resources, the others to versions/<v>/src/generated."""
import json, pathlib, random, zlib
from PIL import Image

MOD = "villagesim"
MAIN = pathlib.Path("src/main/resources")
VERSIONS = {"1.21.1": pathlib.Path("versions/1.21.1/src/generated/resources"),
            "26.3": pathlib.Path("versions/26.3/src/generated/resources")}

# name -> recipe (pattern, key); a key starting with # is a tag
BLOCKS = {"town_hall": (["PPP", "PGP", "LLL"],
                        {"P": "#minecraft:planks", "G": "minecraft:gold_ingot", "L": "#minecraft:logs"})}


def write(root, path, data):
    target = root / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, indent=2) + "\n")


def block(name, recipe):
    ident = f"{MOD}:block/{name}"
    write(MAIN, f"assets/{MOD}/blockstates/{name}.json", {"variants": {"": {"model": ident}}})
    write(MAIN, f"assets/{MOD}/models/block/{name}.json", {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {"top": f"{ident}_top", "side": f"{ident}_side", "bottom": f"{ident}_bottom"}})
    write(MAIN, f"assets/{MOD}/models/item/{name}.json", {"parent": ident})  # 1.21.1
    write(MAIN, f"assets/{MOD}/items/{name}.json", {"model": {"type": "minecraft:model", "model": ident}})  # 26.3
    write(MAIN, f"data/{MOD}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    pattern, key = recipe
    shaped = {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern,
              "result": {"id": f"{MOD}:{name}", "count": 1}}
    old = {k: {"tag": v[1:]} if v.startswith("#") else {"item": v} for k, v in key.items()}
    write(VERSIONS["1.21.1"], f"data/{MOD}/recipe/{name}.json", shaped | {"key": old})
    write(VERSIONS["26.3"], f"data/{MOD}/recipe/{name}.json", shaped | {"key": key})


def texture(name, paint):
    image = Image.new("RGBA", (16, 16))
    noise = random.Random(zlib.crc32(name.encode()))
    for x in range(16):
        for y in range(16):
            colour = paint(x, y)
            shade = noise.randint(-7, 7)
            image.putpixel((x, y), tuple(max(0, min(255, c + shade)) for c in colour) + (255,))
    target = MAIN / f"assets/{MOD}/textures/block/{name}.png"
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


PLANK, DARK, STONE, GOLD, ROOF = (172, 136, 84), (98, 70, 40), (130, 128, 124), (222, 184, 74), (138, 58, 66)


def town_hall_side(x, y):
    if y >= 13:
        return STONE
    if x in (0, 15) or y == 0:
        return DARK
    if 5 <= x <= 10 and 2 <= y <= 7:  # a banner with the village's mark
        if y == 7 and x in (7, 8):
            return PLANK
        return GOLD if (x in (7, 8) and 3 <= y <= 5) else ROOF
    return DARK if y % 4 == 0 else PLANK


def town_hall_top(x, y):
    if x in (0, 15) or y in (0, 15):
        return DARK
    if abs(x - 7.5) + abs(y - 7.5) <= 4:
        return GOLD
    return ROOF


if __name__ == "__main__":
    for name, recipe in BLOCKS.items():
        block(name, recipe)
    texture("town_hall_side", town_hall_side)
    texture("town_hall_top", town_hall_top)
    texture("town_hall_bottom", lambda x, y: STONE)
    write(MAIN, "data/minecraft/tags/block/mineable/axe.json", {"values": [f"{MOD}:{name}" for name in BLOCKS]})
    print("wrote", len(BLOCKS), "block(s)")
