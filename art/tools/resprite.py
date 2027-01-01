#!/usr/bin/env python3
"""resprite.py <candidates_dir> <size> <out_dir> - re-derives every <id>/<seed>_full.png at another sprite size (no GPU needed)."""
import os, sys
from PIL import Image
sys.argv, args = sys.argv[:1], sys.argv[1:]
from gen_items import to_sprite
src, size, out = args[0], int(args[1]), args[2]
for aid in sorted(os.listdir(src)):
    d = os.path.join(src, aid)
    if not os.path.isdir(d): continue
    os.makedirs(os.path.join(out, aid), exist_ok=True)
    for f in os.listdir(d):
        if f.endswith("_full.png"):
            to_sprite(Image.open(os.path.join(d, f)), size).save(os.path.join(out, aid, f.replace("_full", "")))
print("done")
