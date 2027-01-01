"""Villages survive a restart and a 1.21.1 -> 26.3 world upgrade; an unreadable index is never overwritten.

Usage: python3 tools/persistence_check.py   (from the repository root; uses its own throwaway worlds)"""
import pathlib, shutil
import devserver

LEVEL = "persistence-check"
OLD = pathlib.Path("run/1.21.1/server") / LEVEL
NEW = pathlib.Path("run/26.3/server") / LEVEL


def expect(reply, text):
    assert text in reply, f"expected {text!r} in {reply!r}"
    print("ok:", text)


for world in (OLD, NEW):
    shutil.rmtree(world, ignore_errors=True)

for version, world in (("1.21.1", OLD), ("26.3", NEW)):
    with devserver.running(version, LEVEL) as run:
        expect(run("villagesim village create Oakford"), "Created village Oakford")
        expect(run("execute in minecraft:the_nether run villagesim village create Deep"), "Created village Deep")
    with devserver.running(version, LEVEL) as run:
        expect(run("villagesim village list"), "Oakford")
        expect(run("execute in minecraft:the_nether run villagesim village list"), "Deep")

shutil.rmtree(NEW)
shutil.copytree(OLD, NEW)
with devserver.running("26.3", LEVEL) as run:
    expect(run("villagesim village list"), "Oakford")
    expect(run("execute in minecraft:the_nether run villagesim village list"), "Deep")

for version, index in (("1.21.1", OLD / "data/villagesim_villages.dat"), ("26.3", NEW / "data/villagesim/villages.dat")):
    index.parent.mkdir(parents=True, exist_ok=True)
    index.write_bytes(b"damaged")
    with devserver.running(version, LEVEL) as run:
        expect(run("villagesim village create Intruder"), "cannot be read")
        expect(run("villagesim village list"), "cannot be read")
    assert index.read_bytes() == b"damaged", f"{index} was overwritten"
    print("ok: damaged index left alone on", version)
