"""Glasses and jewellery as extruded pixel art, in quarter pixels of the villager model.

A style is a few lines of ASCII art; each filled cell becomes 3D. To add one, add its picture here and run
python3 tools/gen_textures.py. Coordinates: x right, y down, z back; the face is at z=-16, the head sides at x=+-16."""

# name -> RGB. Each is a 2x2 swatch on the villager's skin sheet, around row SWATCH_ROW, sampled at its middle.
MATERIALS = {
    "gold": (232, 190, 70), "silver": (206, 210, 218), "copper": (184, 112, 70), "black": (38, 34, 42),
    "tortoise": (124, 78, 40), "red": (168, 44, 54), "ruby": (184, 36, 60), "sapphire": (50, 92, 186),
    "emerald": (38, 140, 88), "pearl": (238, 232, 224), "leather": (98, 64, 38), "ink": (52, 46, 60),
}
SWATCH_ROW = 95


def cells(picture, mirror=False):
    """Filled cells of a picture as (column, row, run length, character), one per horizontal run."""
    for row, line in enumerate(picture):
        line = line[::-1] if mirror else line
        column = 0
        while column < len(line):
            end = column
            while end < len(line) and line[end] == line[column]:
                end += 1
            if line[column] != ".":
                yield column, row, end - column, line[column]
            column = end


def front(picture, x, y, z, materials, mirror=False):
    """A picture facing forward with its top left corner at x, y."""
    return [[x + c, y + r, z, n, 1, 1, materials[ch]] for c, r, n, ch in cells(picture, mirror)]


def side(picture, x, y, z, materials):
    """A picture seen from the side: columns run back along z."""
    return [[x, y + r, z + c, 1, 1, n, materials[ch]] for c, r, n, ch in cells(picture)]


# ---- glasses: one lens as seen on the villager's left (+x) side, 12 wide
LENSES = {
    "square": ["############", "#..........#", "#..........#", "#..........#", "#..........#", "#..........#",
               "#..........#", "#..........#", "############"],
    "round": ["...######...", ".##......##.", "#..........#", "#..........#", "#..........#", "#..........#",
              "#..........#", ".##......##.", "...######..."],
    "halfmoon": ["............", "............", "............", "############", "#..........#", "#..........#",
                 ".#........#.", "..##....##..", "....####...."],
    "cateye": ["..........##", "##########.#", "#..........#", "#..........#", "#..........#", "#..........#",
               ".#........#.", "..##....##..", "....####...."],
    "shades": ["############", "############", "############", "############", "############", ".##########.",
               "..########..", "............", "............"],
}
LENS_X, LENS_Y, FRONT = 2, -27, -18


def glasses(lens, material):
    materials = {"#": material}
    top = LENS_Y + next(row for row, line in enumerate(LENSES[lens]) if "#" in line) + 1
    boxes = front(LENSES[lens], LENS_X, LENS_Y, FRONT, materials)
    boxes += front(LENSES[lens], -LENS_X - 12, LENS_Y, FRONT, materials, mirror=True)
    boxes.append([-LENS_X, top + 1, FRONT, 2 * LENS_X, 1, 1, material])  # bridge
    for x, hinge in ((16, LENS_X + 12), (-17, -17)):  # arms back along the sides of the head
        boxes.append([hinge, top, FRONT, 3, 1, 1, material])
        boxes.append([x, top, FRONT + 1, 1, 1, 18, material])
    return boxes


def monocle(material):
    boxes = front(LENSES["round"], LENS_X, LENS_Y, FRONT, {"#": material})
    # The cord hangs from the outer edge in a gentle zigzag.
    for step in range(9):
        boxes.append([LENS_X + 11 + step % 2, -19 + step * 2, FRONT, 1, 2, 1, material])
    return boxes


# ---- earrings: seen from the side, hung under the ear
EARRINGS = {
    "stud": ["##", "##"],
    "hoop": [".###.", "#...#", "#...#", "#...#", ".###."],
    "drop": [".#.", ".#.", ".#.", "###", "###", ".#."],
    "tassel": ["###", "###", "#.#", "#.#", "#.#", "#.#", "#.#"],
    "pearl": [".#.", ".#.", "...", ".oo.", "oooo", "oooo", ".oo."],
}


def earrings(style, material):
    picture = EARRINGS[style]
    materials = {"#": material, "o": "pearl"}
    return [box for x in (16, -17) for box in side(picture, x, -19, -4, materials)]


# ---- pendants: a chain from the collar and a charm, centred on the chest
CHARMS = {
    "gem": ["..##..", ".#oo#.", "#oooo#", "#oooo#", ".#oo#.", "..##.."],
    "heart": [".oo..oo.", "oooooooo", "oooooooo", ".oooooo.", "..oooo..", "...oo..."],
    "coin": ["..####..", ".######.", "###..###", "###..###", ".######.", "..####.."],
    "key": ["..###..", "..#.#..", "..###..", "...#...", "...#...", "...##..", "...#...", "...##.."],
    "locket": [".######.", "########", "##oooo##", "##oooo##", "########", ".######."],
}


def pendant(charm, metal, stone=None):
    boxes = []
    for step in range(5):  # a chain that narrows into a V
        for x in (-6 + step, 5 - step):
            boxes.append([x, -48 + step * 2, -13, 1, 2, 1, metal])
    picture = CHARMS[charm]
    return boxes + front(picture, -(len(picture[0]) // 2), -38, -14, {"#": metal, "o": stone or metal})


# ---- wrists: rings round the arm, plus a face on the outer side for watches
ARM_X = {"right_arm": (-12, 4), "left_arm": (-4, 12)}
FACES = {"round": [".####.", "#ooio#", "#ooio#", "#oiio#", "#oooo#", ".####."],
         "square": ["######", "#ooio#", "#ooio#", "#oiio#", "#oooo#", "######"]}


def ring(arm, y, height, material, proud=0):
    """A band round the arm; proud lifts an inlay off the band under it so the two do not flicker."""
    x0, x1 = ARM_X[arm][0] - proud, ARM_X[arm][1] + proud
    back = 8 + proud
    return [[x0 - 1, y, -back - 1, x1 - x0 + 2, height, 1, material], [x0 - 1, y, back, x1 - x0 + 2, height, 1, material],
            [x0 - 1, y, -back, 1, height, 2 * back, material], [x1, y, -back, 1, height, 2 * back, material]]


def bracelet(style, material, second=None):
    if style == "cuff":
        return ring("right_arm", 23, 5, material) + ring("right_arm", 25, 1, second or material, proud=0.3)
    if style == "bangle":
        return ring("right_arm", 25, 1, material)
    if style == "double":
        return ring("right_arm", 23, 1, material) + ring("right_arm", 27, 1, second or material)
    if style == "leather":
        return ring("right_arm", 24, 3, material) + [[-14, 24, -2, 1, 3, 4, second]]  # with a buckle
    # beads: little cubes round the arm, alternating colours
    x0, x1 = ARM_X["right_arm"]
    spots = [(x, z) for x in range(x0, x1, 3) for z in (-10, 8)] + [(x, z) for z in range(-7, 7, 3) for x in (x0 - 2, x1)]
    return [[x, 24, z, 2, 2, 2, (material, second or material)[i % 2]] for i, (x, z) in enumerate(spots)]


def watch(face, metal, strap):
    x1 = ARM_X["left_arm"][1]
    picture = FACES[face]
    dial = side(picture, x1 + 1, 22, -3, {"#": metal, "o": "pearl", "i": "ink"})
    return ring("left_arm", 23, 3, strap) + dial


# ---- gear on the body: x +-16, shoulders at y=-48, hips at y=0, chest at z=-12, back at z=12
def quiver():
    """A leather tube slung across the back, arrows standing over the right shoulder."""
    boxes = [[4 - 2 * i, -12 - 5 * i, 12, 9, 5, 6, "leather"] for i in range(8)]
    boxes += [[-10, -49, 12, 9, 2, 7, "gold"], [4, -8, 12, 9, 2, 7, "gold"]]
    # Shafts lean along the quiver, 2 across for 5 up, so a hand over the shoulder reaches them.
    for x, steps in ((-10, 7), (-7, 8), (-4, 6)):
        boxes += [[x - 6 * i // 5, -50 - 3 * i, 17, 1, 3, 1, "tortoise"] for i in range(steps)]
        tip = x - 6 * steps // 5
        boxes += [[tip - 1 + i, -50 - 3 * steps - 3 * i + 3, 17, 3, 3, 1, "pearl"] for i in (1, 0)]
        boxes += [[tip - 2, -53 - 3 * steps, 17, 1, 3, 1, "red"]]
    boxes += [[-12 + 3 * i, -47 + 5 * i, -13, 4, 5, 1, "leather"] for i in range(8)]  # strap over the chest
    return boxes


def scabbard():
    """An empty sheath at the left hip, trailing back past the arm, on a belt."""
    boxes = [[18, -10 + 3 * i, -4 + 4 * i, 3, 6, 6, "leather"] for i in range(8)]
    boxes += [[17, -11, -5, 5, 3, 8, "gold"], [17, 13, 25, 5, 5, 5, "silver"]]
    boxes += [[-17, -8, -13, 34, 3, 1, "black"], [-17, -8, 12, 34, 3, 1, "black"],
              [-17, -8, -12, 1, 3, 24, "black"], [16, -8, -12, 2, 3, 24, "black"], [-3, -9, -14, 6, 5, 1, "gold"]]
    return boxes


def catalogue():
    """(slot, name, sex or None, part of the model it hangs from, boxes)"""
    for lens, material in [("square", "black"), ("square", "tortoise"), ("round", "gold"), ("round", "silver"),
                           ("halfmoon", "silver"), ("halfmoon", "gold"), ("cateye", "red"), ("cateye", "black"),
                           ("shades", "ink")]:
        yield "glasses", f"{lens}_{material}", None, "head", glasses(lens, material)
    yield "glasses", "monocle_gold", None, "head", monocle("gold")
    for style in ("stud", "hoop", "drop", "tassel", "pearl"):
        for material in ("gold", "silver") if style != "tassel" else ("red", "emerald"):
            yield "earrings", f"{style}_{material}", "female", "head", earrings(style, material)
    for name, charm, metal, stone in [("ruby", "gem", "gold", "ruby"), ("sapphire", "gem", "silver", "sapphire"),
                                      ("emerald", "gem", "gold", "emerald"), ("heart", "heart", "gold", "ruby"),
                                      ("coin", "coin", "copper", None), ("key", "key", "silver", None),
                                      ("locket", "locket", "gold", "ink")]:
        yield "pendant", name, None, "body", pendant(charm, metal, stone)
    for style, first, second in [("cuff", "gold", "ruby"), ("cuff", "silver", "sapphire"), ("bangle", "gold", None),
                                 ("bangle", "copper", None), ("double", "silver", None), ("leather", "leather", "silver"),
                                 ("beads", "red", "pearl"), ("beads", "emerald", "gold")]:
        yield "wrist", f"{style}_{first}", None, "right_arm", bracelet(style, first, second)
    for face, metal, strap in [("round", "gold", "leather"), ("round", "silver", "black"), ("square", "silver", "leather"),
                               ("square", "gold", "black")]:
        yield "wrist", f"watch_{face}_{metal}", None, "left_arm", watch(face, metal, strap)
    yield "gear", "quiver", None, "body", quiver()
    yield "gear", "scabbard", None, "body", scabbard()
