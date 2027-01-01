"""Tick time of a village with many villagers. Usage: python3 tools/load_test.py VERSION [VILLAGERS]

One village with a storage room, ripe fields and loose items; villagers with all jobs and without. Prints the server's
own tick times before and after they arrive, and what they are doing."""
import shutil, sys, pathlib, time
import devserver

version = sys.argv[1]
count = int(sys.argv[2]) if len(sys.argv) > 2 else 500
JOBS = ["farmer", "lumberjack", "cook", "courier", "guard", None, None, None]
shutil.rmtree(pathlib.Path("run") / version / "server" / "load-test", ignore_errors=True)
with devserver.running(version, "load-test") as run:
    for command in ["forceload add -48 -48 79 79", "fill -40 139 -40 72 139 72 minecraft:grass_block",
                    "kill @e[type=!player]", "time set day",
                    "execute positioned 8 140 8 run villagesim village create Big",
                    "fill 0 140 8 7 144 14 minecraft:oak_planks hollow",
                    "setblock 3 141 8 minecraft:oak_door[half=lower,facing=south]",
                    "setblock 3 142 8 minecraft:oak_door[half=upper,facing=south]",
                    "setblock 1 141 10 minecraft:torch"]:
        run(command)
    for x in (2, 3, 4, 5):
        run(f"setblock {x} 141 12 minecraft:chest[facing=north]")
    run("setblock 4 142 7 villagesim:storage_token[facing=north,valid=false]")
    print(run("execute positioned 4 142 7 run villagesim building check"))
    # Half the fields are ripe, and a few trees stand: work for some, long searches for the rest.
    for x in range(-34, 60, 24):
        run(f"fill {x} 139 30 {x + 8} 139 38 minecraft:farmland[moisture=7]")
        run(f"fill {x} 140 30 {x + 8} 140 38 minecraft:wheat[age=7]")
        run(f"setblock {x} 139 50 minecraft:dirt")
        run(f"fill {x - 1} 143 49 {x + 1} 144 51 minecraft:oak_leaves[persistent=false]")
        run(f"fill {x} 140 50 {x} 143 50 minecraft:oak_log")
    time.sleep(20)
    print("empty:", run("tick query"))
    for i in range(count):
        x, z = -36 + (i % 25) * 4, -36 + (i // 25) * 4
        job = JOBS[i % len(JOBS)]
        data = f'{{job:"{job}",since_meal:{i * 24}}}' if job else f"{{since_meal:{i * 24}}}"
        run(f"summon villagesim:villager {x} 140 {z} {data}")
    time.sleep(60)
    print(f"{count} villagers:", run("tick query"))
    print(run("execute if entity @e[type=villagesim:villager]"))
