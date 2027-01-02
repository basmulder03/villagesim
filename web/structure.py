"""Reads a structure block's .nbt file and turns it into levels of a mod blueprint. Uploads are untrusted."""
import gzip, io, json, pathlib, re, struct, zlib

MAX_FILE = 256 * 1024       # compressed upload
MAX_NBT = 4 * 1024 * 1024   # after unpacking
MAX_SIDE, MAX_HEIGHT = 24, 24
MAX_LEVELS = 5
# One character per distinct block state; '.' is air and ' ' leaves a cell alone.
KEYS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!#$%&()*+,-:;<=>?@[]^_{|}~"
AIR = {"minecraft:air", "minecraft:cave_air"}
ALLOWED = re.compile(
    r"minecraft:[a-z_]*(planks|_log|_wood|_stairs|_slab|_fence|_fence_gate|_door|_trapdoor|glass|glass_pane|_wool"
    r"|_carpet|bricks|terracotta|concrete|_bed|_wall)$"
    r"|minecraft:(stripped_[a-z_]+|stone|smooth_stone|cobblestone|mossy_cobblestone|andesite|polished_andesite"
    r"|granite|polished_granite|diorite|polished_diorite|sandstone|smooth_sandstone|cut_sandstone|deepslate"
    r"|cobbled_deepslate|polished_deepslate|dirt|gravel|sand|torch|wall_torch|lantern|chest|barrel|crafting_table"
    r"|furnace|smoker|blast_furnace|smithing_table|loom|stonecutter|grindstone|anvil|cartography_table|fletching_table|cauldron|brewing_stand|bookshelf|lectern|candle|[a-z_]+_candle|ladder|flower_pot|composter|hay_block|iron_bars)$")
REQUIREMENTS = pathlib.Path(__file__).parent.parent / "src/main/resources/data/villagesim/building"
# The mod's block tags, as far as its requirements use them.
TAGS = {"#minecraft:beds": "_bed", "#minecraft:wool": "_wool", "#minecraft:candles": "candle",
        "#minecraft:wooden_stairs": "_stairs"}
LIGHTS = ("torch", "lantern")


class Rejected(ValueError):
    pass


def read_nbt(data):
    """The root compound of a gzipped NBT file."""
    if len(data) > MAX_FILE:
        raise Rejected("the file is too large")
    try:
        with gzip.GzipFile(fileobj=io.BytesIO(data)) as packed:
            raw = packed.read(MAX_NBT + 1)
    except (OSError, EOFError, zlib.error):
        raise Rejected("not a structure .nbt file")
    if len(raw) > MAX_NBT:
        raise Rejected("the structure is too large")
    stream = io.BytesIO(raw)

    def take(count):
        chunk = stream.read(count)
        if len(chunk) != count:
            raise Rejected("the file ends early")
        return chunk

    def number(code):
        return struct.unpack(">" + code, take(struct.calcsize(code)))[0]

    def text():
        return take(number("H")).decode("utf-8", "replace")

    def length(size):
        count = number("i")
        if count < 0 or count * size > MAX_NBT:
            raise Rejected("bad length")
        return count

    def value(tag, depth):
        if depth > 16:
            raise Rejected("nested too deeply")
        if 1 <= tag <= 6:
            return number("bhiqfd"[tag - 1])
        if tag == 8:
            return text()
        if tag == 7:
            return take(length(1))
        if tag in (11, 12):
            code = "i" if tag == 11 else "q"
            return [number(code) for _ in range(length(struct.calcsize(code)))]
        if tag == 9:
            of = number("b")
            count = length(1)
            if of == 0 and count:
                raise Rejected("bad list")
            return [value(of, depth + 1) for _ in range(count)]
        if tag == 10:
            entries = {}
            while (child := number("b")) != 0:
                key = text()  # read first: Python would evaluate the right side before the subscript
                entries[key] = value(child, depth + 1)
            return entries
        raise Rejected("unknown tag")

    if number("b") != 10:
        raise Rejected("not a structure .nbt file")
    text()
    return value(10, 0)


def read_level(data):
    """One .nbt file as (data version, size, {(x, y, z): block state}); entities and block data are dropped."""
    root = read_nbt(data)
    try:
        width, height, depth = root["size"]
        if not (1 <= width <= MAX_SIDE and 1 <= depth <= MAX_SIDE and 1 <= height <= MAX_HEIGHT):
            raise Rejected(f"at most {MAX_SIDE} x {MAX_HEIGHT} x {MAX_SIDE} blocks")
        states = []
        for entry in root["palette"]:
            # 26.x writes id and properties, 1.21.1 Name and Properties.
            name = entry["id"] if "id" in entry else entry["Name"]
            properties = entry.get("properties", entry.get("Properties", {}))
            if not all(re.fullmatch(r"[a-z0-9_]+", str(part)) for pair in properties.items() for part in pair):
                raise Rejected("bad block properties")
            if name not in AIR and name != "minecraft:structure_void" and not ALLOWED.fullmatch(name):
                raise Rejected(f"{name} is not allowed")
            states.append((name, properties))
        cells = {}
        for block in root["blocks"]:
            x, y, z = block["pos"]
            if not (0 <= x < width and 0 <= y < height and 0 <= z < depth and 0 <= block["state"] < len(states)):
                raise Rejected("a block lies outside the structure")
            cells[x, y, z] = states[block["state"]]
        return int(root["DataVersion"]), (width, height, depth), cells
    except Rejected:
        raise
    except (KeyError, TypeError, ValueError, AttributeError):
        raise Rejected("not a structure .nbt file")


def _second_half(name, properties):
    """The half of a door or bed that the builder places by itself."""
    return (name.endswith("_door") and properties.get("half") == "upper"
            or name.endswith("_bed") and properties.get("part") == "head")


def _check(kind, cells):
    needed = json.loads((REQUIREMENTS / f"{kind}.json").read_text())
    names = [name for name, properties in cells.values() if not _second_half(name, properties)]
    if not any(name.endswith("_door") and z == 0 for (_, _, z), (name, _) in cells.items()):
        raise Rejected("put the door in the front wall, the north side (z = 0) of the structure")
    lights = sum(name.endswith(LIGHTS) for name in names)
    if lights < needed.get("lights", 0):
        raise Rejected(f"needs {needed['lights']} light(s)")
    for block in needed.get("blocks", []):
        match, count = block["match"], block.get("count", 1)
        if match.startswith("#") and match not in TAGS:
            raise Rejected(f"this server cannot check {match}")
        found = sum(name.endswith(TAGS[match]) if match in TAGS else name == match for name in names)
        if found < count:
            raise Rejected(f"needs {count} of {match}")


def blueprint(kind, files):
    """The blueprint, the newest data version used and the materials of the last level."""
    if not re.fullmatch(r"[a-z_]{1,32}", kind) or not (REQUIREMENTS / f"{kind}.json").is_file():
        raise Rejected("unknown building type")
    if not 1 <= len(files) <= MAX_LEVELS:
        raise Rejected(f"1 to {MAX_LEVELS} levels, one file each")
    palette, levels, version, footprint, materials = {}, [], 0, None, {}
    for data in files:
        data_version, (width, height, depth), cells = read_level(data)
        version = max(version, data_version)
        if footprint not in (None, (width, depth)):
            raise Rejected("every level needs the same width and depth")
        footprint = (width, depth)
        _check(kind, cells)
        materials = {}
        layers = []
        for y in range(height):
            rows = []
            for z in range(depth):
                row = ""
                for x in range(width):
                    name, properties = cells.get((x, y, z), ("minecraft:structure_void", {}))
                    if name == "minecraft:structure_void" or _second_half(name, properties):
                        row += " "
                    elif name in AIR:
                        row += "."
                    else:
                        state = name
                        if properties:
                            state += "[" + ",".join(f"{k}={v}" for k, v in sorted(properties.items())) + "]"
                        if state not in palette:
                            if len(palette) == len(KEYS):
                                raise Rejected("too many different blocks")
                            palette[state] = KEYS[len(palette)]
                        row += palette[state]
                        materials[name] = materials.get(name, 0) + 1
                rows.append(row)
            layers.append(rows)
        levels.append(layers)
    return {"palette": {key: state for state, key in palette.items()}, "levels": levels}, version, materials
