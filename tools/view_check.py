"""Screenshot of a scene in a real client. Usage: python3 tools/view_check.py VERSION OUT.png [village|villagers|sleep|tokens|recognition|jobs|accessories|work|guard|gear|lunch|merchant|maze|paths|build|mine]

Needs X, wmctrl, Pillow and an unlocked screen. Opens a game window; sends no keyboard or mouse input."""
import os, pathlib, shutil, signal, subprocess, sys, time
from PIL import ImageGrab
import devserver

version, out = sys.argv[1], sys.argv[2]
scene = sys.argv[3] if len(sys.argv) > 3 else "village"


def village_scene(run):
    run("execute positioned 8 140 8 run villagesim village create Oakford")
    run("tp Dev 8 200 -40 facing 8 141 8")  # high enough for the whole claim
    run("execute as Dev run villagesim debug village")


def clear_villagers(run):
    run("kill @e[type=villagesim:villager]")
    time.sleep(2)  # dying villagers stay for a second and would take the next commands


def villagers_scene(run):
    """One villager per action in a row, men and women alternating, plus a child."""
    clear_villagers(run)
    actions = ["idle", "work", "carry", "eat", "talk", "fight", "mourn", "sleep"]
    tools = {"work": "iron_hoe", "carry": "oak_log", "eat": "bread", "fight": "iron_sword"}
    for index, action in enumerate(actions):
        x = 14 - index * 1.7
        run(f"summon villagesim:villager {x} 140 8 {{NoAI:1b,Rotation:[180f,0f],female:{index % 2}b,Tags:[\"{action}\"]}}")
        if action in tools:
            run(f"item replace entity @e[tag={action},limit=1] weapon.mainhand with minecraft:{tools[action]}")
        print(action, run(f"execute positioned {x} 140 8 run villagesim action {action}"))
    run("summon villagesim:villager 0 140 8 {NoAI:1b,Rotation:[180f,0f],female:1b,child:1b}")
    run("tp Dev 8 141 0.5 facing 7.5 140.8 8")


def gear_scene(run):
    """Archers from behind and from the side: the quiver and its arrows."""
    clear_villagers(run)
    for x, job, yaw in ((10, "archer", 0), (8, "archer", 30), (6, "archer", 90)):
        run(f"summon villagesim:villager {x} 140 8 {{NoAI:1b,Rotation:[{yaw}f,0f],job:\"{job}\"}}")
    run("tp Dev 8 141.8 5.2 facing 8 141.1 8")


def furniture_scene(run):
    """The notice board, ledger, street lamp and bench side by side, facing the camera."""
    clear_villagers(run)
    for x, piece in ((11, "notice_board"), (9, "village_ledger"), (7, "street_lamp"), (5, "bench")):
        run(f"setblock {x} 140 8 villagesim:{piece}[facing=north]")
    run("tp Dev 8 142 3.5 facing 8 140.5 8")


def sleep_scene(run):
    """A sleeping and an awake villager seen from close by: closed eyes against open ones, with glasses."""
    clear_villagers(run)
    outfit = "skin=fair_male;hair=short_brown;top=vest_blue;legs=trousers_brown;shoes=shoes_black"
    run(f"summon villagesim:villager 8 140 8 {{NoAI:1b,Rotation:[180f,0f],outfit:\"{outfit}\",Tags:[\"sleeper\"]}}")
    run(f"summon villagesim:villager 11 140 9 {{NoAI:1b,Rotation:[180f,0f],outfit:\"{outfit};glasses=round\"}}")
    run("execute positioned 8 140 8 run villagesim action sleep")
    run("tp Dev 8 141.2 8 0 90")  # straight down


def tokens_scene(run):
    """Three rooms with a token beside each door: a finished town hall, a finished home and an unfinished storage."""
    clear_villagers(run)
    for x in (2, 8, 14):
        run(f"fill {x} 140 8 {x + 5} 143 13 minecraft:oak_planks hollow")
        run(f"setblock {x + 2} 141 8 minecraft:oak_door[half=lower,facing=south]")
        run(f"setblock {x + 2} 142 8 minecraft:oak_door[half=upper,facing=south]")
        run(f"setblock {x + 1} 141 12 minecraft:torch")
    run("setblock 3 141 11 minecraft:lectern")
    run("setblock 4 141 12 minecraft:chest")
    run("setblock 10 141 11 minecraft:red_bed[part=head,facing=south]")
    for x, token in ((2, "town_hall"), (8, "home"), (14, "storage")):
        run(f"setblock {x + 3} 142 7 villagesim:{token}_token[facing=north,valid={str(token != 'storage').lower()}]")
    run("tp Dev 11 142.5 0 facing 11 141.5 8")


def recognition_scene(run):
    """A home hung by the player: the sweep and the highlighted bed must show through the walls."""
    clear_villagers(run)
    run("fill 4 140 8 12 144 15 minecraft:oak_planks hollow")
    run("setblock 8 141 8 minecraft:oak_door[half=lower,facing=south]")
    run("setblock 8 142 8 minecraft:oak_door[half=upper,facing=south]")
    run("setblock 10 141 13 minecraft:torch")
    run("setblock 6 141 12 minecraft:red_bed[part=head,facing=south]")
    run("execute positioned 8 140 2 run villagesim village create Sweep")
    run("setblock 9 142 7 villagesim:home_token[facing=north,valid=false]")
    run("tp Dev 8 147 -2 facing 8 141.5 11")
    return lambda: run("execute as Dev positioned 9 142 7 run villagesim building check")


def jobs_scene(run):
    """One villager per job in its work clothes, each with its profession token in a frame below."""
    clear_villagers(run)
    run("kill @e[type=minecraft:item_frame]")
    run("fill 2 140 10 14 142 10 minecraft:smooth_stone")
    for index, job in enumerate(["farmer", "lumberjack", "cook", "courier", "guard"]):
        x = 13 - index * 2.5
        run(f"summon villagesim:villager {x} 140 8 {{NoAI:1b,Rotation:[180f,0f],female:{index % 2}b,job:\"{job}\"}}")
        run(f"summon minecraft:item_frame {int(x)} 142 9 {{Facing:2b,Item:{{id:\"villagesim:{job}_token\",count:1}}}}")
    run("tp Dev 8 141.5 1.5 facing 8 140.8 8")


def accessories_scene(run):
    """Close up, two rows of villagers wearing different glasses and jewellery."""
    clear_villagers(run)
    run("kill @e[type=minecraft:item_frame]")
    base = "skin=fair_female;hair=bun_brown;top=tunic_green;legs=trousers_brown;shoes=shoes_black;"
    extras = ["glasses=square_black;earrings=hoop_gold;wrist=watch_round_silver;pendant=ruby",
              "glasses=round_gold;earrings=drop_silver;wrist=cuff_gold;pendant=heart",
              "glasses=cateye_red;earrings=tassel_red;wrist=beads_red;pendant=key",
              "glasses=monocle_gold;earrings=pearl_gold;wrist=watch_square_gold;pendant=locket",
              "glasses=halfmoon_silver;earrings=stud_gold;wrist=leather_leather;pendant=coin"]
    for index, extra in enumerate(extras):
        run(f"summon villagesim:villager {10.4 - index * 1.15} 140 8 "
            f"{{NoAI:1b,Rotation:[{150 + index * 15}f,0f],female:1b,outfit:\"{base}{extra}\"}}")
    run("tp Dev 8 140.9 5.2 facing 8 141.1 8")


def work_scene(run):
    """A working village: storage room, wheat field, tree, dropped items and one villager per day job."""
    clear_villagers(run)
    run("execute positioned 8 140 8 run villagesim village create Oakford")
    run("fill -6 139 -6 22 139 22 minecraft:grass_block")
    run("fill 9 140 3 15 140 9 minecraft:oak_fence outline")
    run("setblock 12 140 3 minecraft:oak_fence_gate[open=true]")
    run("fill 12 140 3 12 140 3 minecraft:air")
    for x, z, flower in ((1, 3, "poppy"), (2, 4, "dandelion"), (0, 5, "cornflower"), (17, 3, "oxeye_daisy"),
                         (18, 6, "poppy"), (7, 16, "dandelion"), (10, 14, "cornflower")):
        run(f"setblock {x} 140 {z} minecraft:{flower}")
    run("setblock 9 141 3 minecraft:lantern")
    run("setblock 15 141 3 minecraft:lantern")
    run("fill 0 145 8 7 145 14 minecraft:dark_oak_slab hollow")
    # Storage with a door, four chests and a torch; its token registers it.
    run("fill 0 140 8 7 144 14 minecraft:oak_planks hollow")
    run("setblock 3 141 8 minecraft:oak_door[half=lower,facing=south]")
    run("setblock 3 142 8 minecraft:oak_door[half=upper,facing=south]")
    run("setblock 1 141 10 minecraft:torch")
    for x in (2, 3, 4, 5):
        run(f"setblock {x} 141 12 minecraft:chest[facing=north]")
    run("setblock 4 142 7 villagesim:storage_token[facing=north,valid=false]")
    print(run("execute as Dev positioned 4 142 7 run villagesim building check"))
    # Wheat field with water, ripe.
    run("fill 10 139 4 14 139 8 minecraft:farmland[moisture=7]")
    run("setblock 12 139 6 minecraft:water")
    run("fill 10 140 4 14 140 8 minecraft:wheat[age=7]")
    run("setblock 12 140 6 minecraft:air")
    for x, z in ((17, 12), (14, 17)):
        run(f"setblock {x} 139 {z} minecraft:dirt")
        run(f"fill {x - 2} 143 {z - 2} {x + 2} 144 {z + 2} minecraft:oak_leaves[persistent=false]")
        run(f"fill {x} 140 {z} {x} 143 {z} minecraft:oak_log")
    for x, item in ((6, "apple"), (8, "egg"), (9, "leather")):
        run(f"summon minecraft:item {x} 140 1 {{Age:700,Item:{{id:\"minecraft:{item}\",count:3}}}}")
    for female, (x, job) in enumerate(((11, "farmer"), (15, "lumberjack"), (7, "courier"), (5, "cook"))):
        run(f"summon villagesim:villager {x} 140 2 {{job:\"{job}\",female:{female % 2}b}}")
    run("execute as Dev run villagesim debug villagers")
    run("tp Dev 10 146 -4 facing 8.5 140 8")

    def watch():
        for number, wait in enumerate((4, 12, 25), 1):
            time.sleep(wait)
            shot(out.replace(".png", f"_{number}.png"))
        time.sleep(40)
        run("execute as Dev run villagesim debug villagers")  # off, for a clean picture
        report = [run(f"data get block {x} 141 12 Items") for x in (2, 3, 4, 5)]
        report.append(run("data get entity @e[type=villagesim:villager,limit=1,sort=random] job_experience"))
        return "\n".join(report)
    return watch


def guard_scene(run):
    """At night a knight and an archer meet two zombies."""
    clear_villagers(run)
    run("execute positioned 8 140 8 run villagesim village create Oakford")
    run("fill -6 139 -6 22 139 22 minecraft:grass_block")
    run("fill 3 140 13 15 140 13 minecraft:oak_fence")
    for x in (3, 9, 15):
        run(f"setblock {x} 141 13 minecraft:lantern")
    run("time set 14000")
    run("summon villagesim:villager 5 140 8 {job:\"knight\",Tags:[\"guard\"],tool:{id:\"minecraft:iron_sword\",count:1}}")
    run("summon villagesim:villager 6 140 6 {job:\"archer\",tool:{id:\"minecraft:bow\",count:1}}")
    run("effect give Dev minecraft:night_vision infinite 0 true")
    run("tp Dev 9 142.2 3.5 facing 9 140.8 8.5")

    def watch():
        time.sleep(10)  # until the client's notices are gone
        for z in (7, 9):
            run(f"summon minecraft:zombie 12 140 {z} {{PersistenceRequired:1b}}")
        for number, wait in enumerate((1.5, 1, 1.2), 1):
            time.sleep(wait)
            shot(out.replace(".png", f"_{number}.png"))
        time.sleep(15)
        return run("execute if entity @e[type=minecraft:zombie]") + " | " + run("data get entity @e[tag=guard,limit=1] Health")
    return watch


def lunch_scene(run):
    """Three hungry villagers and a courier who brings bread from storage."""
    clear_villagers(run)
    run("execute positioned 8 140 8 run villagesim village create Oakford")
    run("fill -6 139 -6 22 139 22 minecraft:grass_block")
    run("fill 0 140 9 6 144 14 minecraft:oak_planks hollow")
    run("fill 0 145 9 6 145 14 minecraft:dark_oak_slab")
    run("setblock 3 141 9 minecraft:oak_door[half=lower,facing=south]")
    run("setblock 3 142 9 minecraft:oak_door[half=upper,facing=south]")
    run("setblock 1 141 11 minecraft:torch")
    for x in (1, 2, 4, 5):
        run(f"setblock {x} 141 13 minecraft:chest[facing=north]")
    run("item replace block 1 141 13 container.0 with minecraft:bread 16")
    run("setblock 4 142 8 villagesim:storage_token[facing=north,valid=false]")
    print(run("execute as Dev positioned 4 142 8 run villagesim building check"))
    run("fill 8 140 13 16 140 13 minecraft:oak_fence")
    for x, flower in ((8, "poppy"), (10, "dandelion"), (13, "cornflower"), (15, "oxeye_daisy")):
        run(f"setblock {x} 140 12 minecraft:{flower}")
    run("setblock 8 141 13 minecraft:lantern")
    run("setblock 16 141 13 minecraft:lantern")
    run("tp Dev 9 142.6 3 facing 9.5 140.8 9")

    def watch():
        time.sleep(10)  # until the client's notices are gone
        for x, female in ((9, 1), (12, 0), (14, 1)):
            run(f"summon villagesim:villager {x} 140 8 {{since_meal:12000,female:{female}b}}")
        run("summon villagesim:villager 5 140 5 {job:\"courier\"}")
        for number, wait in enumerate((2, 1.5, 1.5, 1.5, 1.5, 1.5, 1.5, 1.5), 1):
            time.sleep(wait)
            shot(out.replace(".png", f"_{number}.png"))
        time.sleep(30)
        return run("execute as Dev positioned 8 140 8 run villagesim village requests") + " | " + run(
            "data get block 1 141 13 Items")
    return watch


def merchant_scene(run):
    """A market morning: the travelling merchant walks in and buys the storage's surplus."""
    clear_villagers(run)
    run("fill -6 139 -6 22 139 22 minecraft:grass_block")
    run("fill 0 140 9 6 144 14 minecraft:oak_planks hollow")
    run("fill 0 145 9 6 145 14 minecraft:dark_oak_slab")
    run("setblock 3 141 9 minecraft:oak_door[half=lower,facing=south]")
    run("setblock 3 142 9 minecraft:oak_door[half=upper,facing=south]")
    run("setblock 1 141 11 minecraft:torch")
    for x in (1, 2, 4, 5):
        run(f"setblock {x} 141 13 minecraft:chest[facing=north]")
    for slot, item in enumerate(("wheat 64", "oak_log 64", "bread 40", "apple 30", "leather 12")):
        run(f"item replace block 1 141 13 container.{slot} with minecraft:{item}")
    run("execute positioned 10 140 6 run villagesim village create Oakford")
    run("setblock 4 142 8 villagesim:storage_token[facing=north,valid=false]")
    print(run("execute as Dev positioned 4 142 8 run villagesim building check"))
    for x in (9, 13):
        run(f"fill {x} 140 9 {x} 141 9 minecraft:oak_fence")
    run("fill 9 142 8 13 142 10 minecraft:red_wool")
    run("setblock 10 140 9 minecraft:barrel[facing=up]")
    run("setblock 12 140 9 minecraft:composter")
    run("setblock 11 141 9 minecraft:lantern[hanging=true]")
    for x, flower in ((8, "poppy"), (15, "dandelion"), (16, "cornflower")):
        run(f"setblock {x} 140 7 minecraft:{flower}")
    run("tp Dev 9 142.8 1.5 facing 8 141 10")

    def watch():
        time.sleep(10)  # until the client's notices are gone
        run("execute as Dev positioned 10 140 6 run villagesim merchant")
        for number, wait in enumerate((1, 2, 2, 2, 2), 1):
            time.sleep(wait)
            shot(out.replace(".png", f"_{number}.png"))
        time.sleep(15)
        return run("data get block 1 141 13 Items") + " | " + run(
            "execute positioned 10 140 6 run villagesim village keep")
    return watch


def maze_scene(run):
    """A courier's long way to the storage: around two walls whose gaps lie at opposite ends."""
    clear_villagers(run)
    run("forceload add -16 -16 79 31")
    run("fill -4 139 -6 64 139 22 minecraft:grass_block")
    run("fill -4 140 -6 64 145 22 minecraft:air")
    run("execute positioned 30 140 8 run villagesim village create Longwalk")
    for x, gap in ((20, 19), (38, -3)):
        run(f"fill {x} 140 -6 {x} 142 22 minecraft:cobblestone_wall")
        run(f"fill {x} 140 -6 {x} 141 22 minecraft:stone_bricks")
        run(f"fill {x} 140 {gap - 1} {x} 142 {gap + 1} minecraft:air")
    run("fill 52 140 4 59 144 11 minecraft:oak_planks hollow")
    run("setblock 52 141 7 minecraft:oak_door[half=lower,facing=east]")
    run("setblock 52 142 7 minecraft:oak_door[half=upper,facing=east]")
    run("setblock 57 141 9 minecraft:torch")
    for z in (6, 7, 8, 9):
        run(f"setblock 58 141 {z} minecraft:chest[facing=west]")
    run("setblock 51 142 8 villagesim:storage_token[facing=west,valid=false]")
    print(run("execute as Dev positioned 51 142 8 run villagesim building check"))
    run("summon minecraft:item 4 140 8 {Age:700,Item:{id:\"minecraft:apple\",count:5}}")
    run("execute as Dev run villagesim debug paths")
    run("execute as Dev run villagesim debug villagers")
    run("tp Dev 29 180 -10 facing 29 140 10")

    def watch():
        time.sleep(10)  # until the client's notices are gone
        run("summon villagesim:villager 2 140 8 {job:\"courier\"}")
        positions = []
        for number in range(1, 31):
            time.sleep(2)
            if number in (3, 5, 8):
                shot(out.replace(".png", f"_{number}.png"))
            positions.append(run("data get entity @e[type=villagesim:villager,limit=1] Pos").split("data: ")[-1])
        return "\n".join(positions[::3]) + "\n" + run("data get block 58 141 6 Items") + run(
            "data get block 58 141 7 Items") + run("data get block 58 141 8 Items") + run("data get block 58 141 9 Items")
    return watch


def paths_scene(run):
    """A courier's errands, run at five times the speed, wear paths from the storage door."""
    clear_villagers(run)
    run("kill @e[type=item]")
    run("fill -6 139 -6 22 139 22 minecraft:grass_block")
    run("execute positioned 8 140 8 run villagesim village create Oakford")
    run("fill 5 140 13 11 144 19 minecraft:oak_planks hollow")
    run("fill 5 145 13 11 145 19 minecraft:dark_oak_slab")
    run("setblock 8 141 13 minecraft:oak_door[half=lower,facing=south]")
    run("setblock 8 142 13 minecraft:oak_door[half=upper,facing=south]")
    run("fill 6 140 12 10 140 12 minecraft:smooth_stone_slab")
    run("setblock 6 141 15 minecraft:torch")
    for x in (6, 7, 9, 10):
        run(f"setblock {x} 141 18 minecraft:chest[facing=north]")
    run("setblock 9 142 12 villagesim:storage_token[facing=north,valid=false]")
    print(run("execute positioned 9 142 12 run villagesim building check"))
    for x, z, flower in ((-2, 6, "poppy"), (18, 8, "dandelion"), (3, -2, "cornflower"), (15, -1, "oxeye_daisy"),
                         (1, 14, "poppy"), (16, 15, "dandelion")):
        run(f"setblock {x} 140 {z} minecraft:{flower}")
    run("tp Dev 8 156 -4 facing 8 140 8")

    def watch():
        run("summon villagesim:villager 8 140 10 {job:\"courier\"}")
        run("tick rate 100")
        for errand in range(50):
            x, z = ((-1, 1), (17, 3), (8, -3))[errand % 3]
            run(f"summon minecraft:item {x} 140 {z} {{Age:700,Item:{{id:\"minecraft:apple\",count:1}}}}")
            time.sleep(2)
            run("time set 1000")
        run("tick rate 20")
        run("villagesim wear")
        time.sleep(3)
        shot(out.replace(".png", "_1.png"))
        run("execute as Dev run villagesim debug wear")
        time.sleep(2)
        shot(out.replace(".png", "_2.png"))
        return ""
    return watch


def build_scene(run):
    """A builder puts up a house from full chests, then raises it a level."""
    clear_villagers(run)
    run("kill @e[type=item]")
    run("fill -6 139 -6 22 139 22 minecraft:grass_block")
    run("execute positioned 8 140 8 run villagesim village create Oakford")
    run("fill 0 140 10 6 144 16 minecraft:oak_planks hollow")
    run("fill 0 145 10 6 145 16 minecraft:dark_oak_slab")
    run("setblock 3 141 10 minecraft:oak_door[half=lower,facing=south]")
    run("setblock 3 142 10 minecraft:oak_door[half=upper,facing=south]")
    run("setblock 1 141 12 minecraft:torch")
    stock = [("oak_planks", 64), ("oak_planks", 64), ("oak_log", 32), ("spruce_planks", 64), ("glass", 16),
             ("oak_door", 1), ("torch", 4), ("red_bed", 1)]
    for number, x in enumerate((1, 2, 4, 5)):
        run(f"setblock {x} 141 15 minecraft:chest[facing=north]")
        for slot, (item, count) in enumerate(stock[number * 2:number * 2 + 2]):
            run(f"item replace block {x} 141 15 container.{slot} with minecraft:{item} {count}")
    run("setblock 4 142 9 villagesim:storage_token[facing=north,valid=false]")
    print(run("execute positioned 4 142 9 run villagesim building check"))
    # Ordered from a spot on the ground, facing south, so the door is towards the camera.
    print(run("execute positioned 12 140 5 rotated 0 0 as Dev run villagesim village build house"))
    run("tp Dev 18 147 -1 facing 11 141 9")

    def state(label):
        for what in ("Pos", "Inventory"):
            print(label, run("data get entity @e[type=villagesim:villager,limit=1] " + what).split("data: ")[-1])

    def watch():
        run("execute as Dev run villagesim debug villagers")
        run("execute as Dev run villagesim debug build")
        run("summon villagesim:villager 9 140 5 {job:\"builder\"}")
        for i in range(3):
            time.sleep(7)
            state(i)
        shot(out.replace(".png", "_1.png"))
        run("execute as Dev run villagesim debug villagers")
        run("execute as Dev run villagesim debug build")
        run("tick rate 100")
        for i in range(4):
            time.sleep(15)
            run("time set 1000")
        run("tick rate 20")
        state("built")
        shot(out.replace(".png", "_2.png"))
        print(run("execute positioned 12 140 7 as Dev run villagesim village upgrade"))
        run("time set 1000")
        run("tick rate 100")
        time.sleep(40)
        run("tick rate 20")
        time.sleep(3)
        state("upgraded")
        shot(out.replace(".png", "_3.png"))
        return ""
    return watch


def mine_scene(run):
    """A miner digs a mine; one side of the hill is then cut away to show it."""
    clear_villagers(run)
    run("kill @e[type=item]")
    run("fill -6 123 -6 30 138 34 minecraft:stone")
    run("fill -6 139 -6 30 139 34 minecraft:grass_block")
    run("setblock 12 134 9 minecraft:water")
    run("setblock 11 129 16 minecraft:lava")
    for x, y, z in ((10, 133, 12), (10, 128, 18), (14, 128, 21), (7, 127, 19), (17, 128, 23)):
        run(f"fill {x} {y} {z} {x} {y + 1} {z + 1} minecraft:iron_ore")
    run("execute positioned 8 140 8 run villagesim village create Oakford")
    run("fill -4 140 2 2 144 8 minecraft:oak_planks hollow")
    run("fill -4 145 2 2 145 8 minecraft:dark_oak_slab")
    run("setblock -1 141 2 minecraft:oak_door[half=lower,facing=south]")
    run("setblock -1 142 2 minecraft:oak_door[half=upper,facing=south]")
    run("setblock -3 141 4 minecraft:torch")
    for x, item in ((-3, "oak_fence"), (-2, "oak_planks"), (0, "torch"), (1, "cobblestone")):
        run(f"setblock {x} 141 7 minecraft:chest[facing=north]")
        run(f"item replace block {x} 141 7 container.0 with minecraft:{item} 64")
    run("setblock 0 142 1 villagesim:storage_token[facing=north,valid=false]")
    print(run("execute positioned 0 142 1 run villagesim building check"))
    print(run("execute positioned 12 140 2 rotated 0 0 as Dev run villagesim village mine"))
    run("tp Dev 24 149 -6 facing 10 139 10")

    def watch():
        run("summon villagesim:villager 12 140 0 {job:\"miner\"}")
        time.sleep(30)
        shot(out.replace(".png", "_1.png"))
        run("tick rate 100")
        for i in range(8):
            time.sleep(15)
            run("time set 1000")
        run("tick rate 20")
        print(run("villagesim village requests"))
        print(run("execute if block 12 128 19 minecraft:air"))
        run("effect give Dev minecraft:night_vision infinite 0 true")
        run("fill 13 123 -6 30 139 34 minecraft:air")
        run("kill @e[type=item]")
        run("tp Dev 30 134 14 facing 12 131 14")
        time.sleep(5)
        shot(out.replace(".png", "_2.png"))
        return ""
    return watch


SCENES = {"furniture": furniture_scene, "mine": mine_scene, "build": build_scene, "paths": paths_scene, "maze": maze_scene, "merchant": merchant_scene, "lunch": lunch_scene, "work": work_scene, "guard": guard_scene, "gear": gear_scene, "village": village_scene, "villagers": villagers_scene, "sleep": sleep_scene, "tokens": tokens_scene, "recognition": recognition_scene, "jobs": jobs_scene, "accessories": accessories_scene}


def shot(path):
    """Saves a picture of our client window."""
    if locked():
        sys.exit("the screen got locked: no screenshot")
    _, x, y, w, h = windows()[mine]
    ImageGrab.grab(bbox=(x, y, x + w, y + h), xdisplay=":0").save(path)
    print("saved", path)


def locked():
    sessions = subprocess.run(["loginctl", "show-user", os.environ["USER"], "-p", "Sessions", "--value"],
                              capture_output=True, text=True).stdout.split()
    return any("yes" in subprocess.run(["loginctl", "show-session", s, "-p", "LockedHint"],
                                       capture_output=True, text=True).stdout for s in sessions)


def windows():
    """Minecraft windows as {id: (pid, x, y, width, height)}."""
    lines = subprocess.run(["wmctrl", "-lpG"], capture_output=True, text=True).stdout.splitlines()
    parts = [line.split(None, 8) for line in lines if "Minecraft" in line and "NeoForge" in line]
    return {p[0]: (int(p[2]), *map(int, p[3:7])) for p in parts}


if locked():
    sys.exit("the screen is locked: not starting the client")
options = pathlib.Path("run") / version / "client" / "options.txt"
if not options.exists():
    options.parent.mkdir(parents=True, exist_ok=True)
    options.write_text("pauseOnLostFocus:false\nonboardAccessibility:false\nchatVisibility:2\ntutorialStep:none\n")

signal.signal(signal.SIGTERM, lambda *_: sys.exit("terminated"))  # so the cleanup below still runs
before = set(windows())
shutil.rmtree(pathlib.Path("run") / version / "server" / "view-check", ignore_errors=True)  # a fresh world each time
with devserver.running(version, "view-check") as run:
    client = subprocess.Popen(["./gradlew", f":{version}:runClient", "-PjoinServer=127.0.0.1:25598", "-q"],
                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
    mine = None
    try:
        for _ in range(150):
            mine = next(iter(set(windows()) - before), None)
            if mine and "Dev" in run("list"):
                break
            time.sleep(1)
        else:
            sys.exit("the client did not join")
        # A flat platform high up, so terrain never hides the shapes.
        for command in ["op Dev", "time set day", "weather clear", "gamemode spectator Dev", "tp Dev 8 150 8"]:
            run(command)
        time.sleep(3)
        run("fill -6 139 -6 22 139 22 minecraft:smooth_stone")
        before_shot = SCENES[scene](run)
        subprocess.run(["wmctrl", "-i", "-r", mine, "-b", "add,maximized_vert,maximized_horz"])
        subprocess.run(["wmctrl", "-i", "-a", mine])
        time.sleep(15 if scene not in ("work", "guard", "lunch", "merchant", "maze", "paths", "build", "mine") else 1)
        if before_shot:  # something short-lived: start it just before the picture
            print(before_shot().strip())
            time.sleep(2.5)
        shot(out)
    finally:
        if mine and mine in windows():
            os.kill(windows()[mine][0], signal.SIGTERM)  # only the window this script opened
        os.killpg(client.pid, signal.SIGTERM)
