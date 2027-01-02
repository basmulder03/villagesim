"""Writes the data of the structure tokens (blocks) and profession tokens (items), for both versions.

Usage: python3 tools/gen_data.py  (needs Pillow). Run it after adding a token; commit the output.
The icons are not drawn here: put a 32x32 PNG made like art/PROVENANCE.md describes in textures/block or
textures/item. Only a structure token's red "not recognised" variant is derived from it.
Files with the same format in both versions go to src/main/resources, the others to versions/<v>/src/generated."""
import json, pathlib
from PIL import Image

MOD = "villagesim"
MAIN = pathlib.Path("src/main/resources")
VERSIONS = {"1.21.1": pathlib.Path("versions/1.21.1/src/generated/resources"),
            "26.3": pathlib.Path("versions/26.3/src/generated/resources")}

BAD = (190, 48, 40)

# building type -> the item crafted with paper
TOKENS = {"town_hall": "minecraft:gold_ingot", "home": "#minecraft:wool", "storage": "minecraft:chest",
          "market": "minecraft:emerald", "church": "minecraft:candle",
          "school": "minecraft:book", "library": "minecraft:bookshelf",
          "university": "minecraft:lectern"}
# job -> the item crafted with paper
JOBS = {"farmer": "minecraft:wooden_hoe", "lumberjack": "minecraft:wooden_axe", "cook": "minecraft:bowl",
        "courier": "minecraft:leather", "guard": "minecraft:wooden_sword",
        "builder": "minecraft:brick",
        "miner": "minecraft:stone_pickaxe",
        "blacksmith": "minecraft:furnace", "priest": "minecraft:candle", "teacher": "minecraft:feather", "librarian": "minecraft:writable_book", "cartographer": "minecraft:compass", "professor": "minecraft:bookshelf", "enchanter": "minecraft:lapis_lazuli", "knight": "minecraft:iron_ingot", "archer": "minecraft:bow"}


def write(root, path, data):
    target = root / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, indent=2) + "\n")


def invalid_texture(name):
    """The icon with its outer rim turned red."""
    folder = MAIN / f"assets/{MOD}/textures/block"
    image = Image.open(folder / f"{name}.png").convert("RGBA")
    solid = {(x, y) for x in range(image.width) for y in range(image.height) if image.getpixel((x, y))[3]}
    for x, y in solid:
        if any((x + dx, y + dy) not in solid for dx in range(-3, 4) for dy in range(-3, 4)):
            image.putpixel((x, y), BAD + (255,))
    image.save(folder / f"{name}_invalid.png")


BLOCK_NAMES = {f"{building}_token" for building in TOKENS}


def item_models(name):
    write(MAIN, f"assets/{MOD}/models/item/{name}.json", {  # both versions
        "parent": "minecraft:item/generated", "textures": {
            "layer0": f"{MOD}:{'block' if name in BLOCK_NAMES else 'item'}/{name}"}})
    write(MAIN, f"assets/{MOD}/items/{name}.json", {  # 26.3
        "model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"}})


def recipe(name, ingredient, paper="minecraft:paper"):
    shapeless = {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "result": {"id": f"{MOD}:{name}", "count": 1}}
    old = [{"tag": i[1:]} if i.startswith("#") else {"item": i} for i in (paper, ingredient)]
    write(VERSIONS["1.21.1"], f"data/{MOD}/recipe/{name}.json", shapeless | {"ingredients": old})
    write(VERSIONS["26.3"], f"data/{MOD}/recipe/{name}.json", shapeless | {"ingredients": [paper, ingredient]})


def job_token(job, ingredient):
    item_models(f"{job}_token")
    recipe(f"{job}_token", ingredient)


def token(building, ingredient):
    name = f"{building}_token"
    invalid_texture(name)
    variants = {}
    for valid, suffix in (("true", ""), ("false", "_invalid")):
        # A 12x12 plate one pixel thick on the wall behind, drawn for a token facing north.
        face = {"uv": [0, 0, 16, 16], "texture": "#plate"}
        write(MAIN, f"assets/{MOD}/models/block/{name}{suffix}.json", {
            "render_type": "minecraft:cutout",
            "textures": {"plate": f"{MOD}:block/{name}{suffix}", "particle": f"{MOD}:block/{name}{suffix}"},
            "elements": [{"from": [2, 2, 15], "to": [14, 14, 16], "faces": {"north": face}}]})
        for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            variants[f"facing={facing},valid={valid}"] = {"model": f"{MOD}:block/{name}{suffix}"} | (
                {"y": turn} if turn else {})
    write(MAIN, f"assets/{MOD}/blockstates/{name}.json", {"variants": variants})
    item_models(name)
    write(MAIN, f"data/{MOD}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    recipe(name, ingredient)


def box(from_, to, texture):
    return {"from": from_, "to": to,
            "faces": {side: {"texture": "#" + texture} for side in ("up", "down", "north", "south", "east", "west")}}


# furniture -> vanilla textures, boxes facing north, and the two things it is made of
FURNITURE = {
    "notice_board": ({"wood": "stripped_oak_log", "board": "oak_planks", "note": "birch_planks"},
                     [box([2, 0, 7], [4, 15, 9], "wood"), box([12, 0, 7], [14, 15, 9], "wood"),
                      box([1, 6, 7], [15, 14, 9], "board"), box([3, 8, 6.5], [7, 13, 7], "note"),
                      box([9, 7, 6.5], [13, 11, 7], "note")], ("minecraft:paper", "#minecraft:planks")),
    "village_ledger": ({"wood": "dark_oak_planks", "page": "birch_planks", "cover": "spruce_planks"},
                       [box([3, 0, 3], [13, 2, 13], "wood"), box([6, 2, 6], [10, 10, 10], "wood"),
                        box([2, 10, 2], [14, 12, 14], "cover"), box([3, 12, 3], [13, 13, 13], "page")],
                       ("minecraft:book", "#minecraft:planks")),
    "street_lamp": ({"wood": "dark_oak_log", "glow": "glowstone", "cap": "dark_oak_planks"},
                    [box([7, 0, 7], [9, 10, 9], "wood"), box([5, 10, 5], [11, 15, 11], "glow"),
                     box([4, 15, 4], [12, 16, 12], "cap")], ("minecraft:torch", "#minecraft:wooden_fences")),
    "bench": ({"wood": "spruce_planks", "leg": "stripped_spruce_log"},
              [box([0, 5, 4], [16, 7, 12], "wood"), box([1, 0, 5], [3, 5, 11], "leg"),
               box([13, 0, 5], [15, 5, 11], "leg"), box([0, 7, 11], [16, 12, 12], "wood")],
              ("minecraft:stick", "#minecraft:wooden_slabs"))}


def furniture(name, textures, elements, ingredients):
    textures = {key: f"minecraft:block/{value}" for key, value in textures.items()}
    write(MAIN, f"assets/{MOD}/models/block/{name}.json", {"parent": "minecraft:block/block",
        "textures": textures | {"particle": next(iter(textures.values()))}, "elements": elements})
    write(MAIN, f"assets/{MOD}/blockstates/{name}.json", {"variants": {
        f"facing={facing}": {"model": f"{MOD}:block/{name}"} | ({"y": turn} if turn else {})
        for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(MAIN, f"assets/{MOD}/models/item/{name}.json", {"parent": f"{MOD}:block/{name}"})
    write(MAIN, f"assets/{MOD}/items/{name}.json", {"model": {"type": "minecraft:model",
                                                              "model": f"{MOD}:item/{name}"}})
    write(MAIN, f"data/{MOD}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    recipe(name, ingredients[1], ingredients[0])


if __name__ == "__main__":
    for building, ingredient in TOKENS.items():
        token(building, ingredient)
    for job, ingredient in JOBS.items():
        job_token(job, ingredient)
    for name, piece in FURNITURE.items():
        furniture(name, *piece)
    print("wrote", len(TOKENS), "structure and", len(JOBS), "profession token(s)")
