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


def recipe(name, ingredient):
    shapeless = {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "result": {"id": f"{MOD}:{name}", "count": 1}}
    paper = "minecraft:paper"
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


if __name__ == "__main__":
    for building, ingredient in TOKENS.items():
        token(building, ingredient)
    for job, ingredient in JOBS.items():
        job_token(job, ingredient)
    print("wrote", len(TOKENS), "structure and", len(JOBS), "profession token(s)")
