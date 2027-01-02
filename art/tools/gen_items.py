#!/usr/bin/env python3
"""Batch item-icon generator for the Livingstead art spec (docs/ART_SPEC.md).

usage: gen_items.py <prompts.json> <out_dir> [--candidates 4] [--only id1,id2]
prompts.json: {"id": "subject text", ...}; a profession token is {"id": {"subject": ..., "face": [r, g, b]}}
and comes out as an emblem on the shared round coin (see coin()).

For every id it renders candidates with SDXL + pixel-art-xl (loaded once), keys out the plain background,
crops and centres the sprite, scales it to 14x14 with nearest neighbour, snaps every pixel to the TT-32 palette
(no dithering), adds the 1 px ink outline and writes <out_dir>/<id>/<seed>.png (16x16, alpha 0/255).
A contact sheet per run (8x upscaled, labelled) is written to <out_dir>/sheet_<n>.png.
Stop llama.service first (GPU shared). Prompts and seeds are the provenance: keep the JSON in art/prompts/."""
import argparse, json, os, sys
import numpy as np
import torch
from PIL import Image, ImageDraw
from collections import deque

HERE = os.path.dirname(os.path.abspath(__file__))
PAL = [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in open(os.path.join(HERE, "..", "palette", "tt32.hex")).read().split()]
INK = PAL[5]  # 2b1d2e
PALARR = np.array(PAL, dtype=np.int32)


def key_background(img: Image.Image, tol=48):
    """Flood-fill from the border: pixels connected to the border that are close to the border colour become transparent."""
    small = img.convert("RGB").resize((256, 256), Image.LANCZOS)
    a = np.asarray(small).astype(np.int32)
    h, w, _ = a.shape
    corner = np.median(np.concatenate([a[0], a[-1], a[:, 0], a[:, -1]]), axis=0)
    near = (np.abs(a - corner).sum(axis=2) < tol * 3)
    bg = np.zeros((h, w), dtype=bool)
    q = deque()
    for x in range(w):
        for y in (0, h - 1):
            if near[y, x] and not bg[y, x]:
                bg[y, x] = True; q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if near[y, x] and not bg[y, x]:
                bg[y, x] = True; q.append((y, x))
    while q:
        y, x = q.popleft()
        for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            ny, nx = y + dy, x + dx
            if 0 <= ny < h and 0 <= nx < w and near[ny, nx] and not bg[ny, nx]:
                bg[ny, nx] = True; q.append((ny, nx))
    return a, ~bg


def to_sprite(img: Image.Image, size=16) -> Image.Image:
    a, fg = key_background(img)
    ys, xs = np.where(fg)
    if len(ys) < 50:
        return Image.new("RGBA", (size, size), (0, 0, 0, 0))
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    rgb = Image.fromarray(a[y0:y1, x0:x1].astype(np.uint8))
    mask = Image.fromarray((fg[y0:y1, x0:x1] * 255).astype(np.uint8))
    inner = size - 2
    s = max(rgb.width, rgb.height)
    # square canvas, content centred
    cv = Image.new("RGB", (s, s), (0, 0, 0)); cm = Image.new("L", (s, s), 0)
    ox, oy = (s - rgb.width) // 2, (s - rgb.height) // 2
    cv.paste(rgb, (ox, oy)); cm.paste(mask, (ox, oy))
    cv = cv.resize((inner, inner), Image.BOX); cm = cm.resize((inner, inner), Image.BOX)
    px = np.asarray(cv).astype(np.int32); alpha = np.asarray(cm) > 127
    d = ((px[:, :, None, :] - PALARR[None, None, :, :]) ** 2).sum(axis=3)
    idx = d.argmin(axis=2)
    out = np.zeros((size, size, 4), dtype=np.uint8)
    for y in range(inner):
        for x in range(inner):
            if alpha[y, x]:
                out[y + 1, x + 1, :3] = PALARR[idx[y, x]]; out[y + 1, x + 1, 3] = 255
    # outline: transparent pixels touching the sprite (4-neighbourhood) become ink
    solid = out[:, :, 3] == 255
    for y in range(size):
        for x in range(size):
            if not solid[y, x]:
                for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    ny, nx = y + dy, x + dx
                    if 0 <= ny < size and 0 <= nx < size and solid[ny, nx]:
                        out[y, x] = (*INK, 255); break
    return Image.fromarray(out, "RGBA")


def coin(emblem_img: Image.Image, face) -> Image.Image:
    """The shared profession token: an exact 32 px circle (ink edge, gold rim, coloured face) with the emblem on it."""
    size, mid = 32, 16.0
    nearest = lambda rgb: PAL[int(((PALARR - np.array(rgb)) ** 2).sum(axis=1).argmin())]
    light, gold, dark = nearest((250, 214, 100)), nearest((214, 150, 50)), nearest((140, 90, 45))
    face, emblem = nearest(face), to_sprite(emblem_img, 22)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            dx, dy = x + 0.5 - mid, y + 0.5 - mid
            r = (dx * dx + dy * dy) ** 0.5
            if r > 16:
                continue
            lit = -(dx + dy) / (r * 1.414 or 1)  # light from top left
            colour = INK if r > 15 else (light if lit > 0.5 else dark if lit < -0.5 else gold) if r > 12.5 \
                else dark if r > 11.5 else face
            ex, ey = x - 5, y - 5
            if r <= 14 and 0 <= ex < emblem.width and 0 <= ey < emblem.height and emblem.getpixel((ex, ey))[3]:
                colour = emblem.getpixel((ex, ey))[:3]
            out.putpixel((x, y), (*colour, 255))
    return out


def save_sheet(rows, a):
    if not rows:
        return
    cell = a.size * 6 + 8
    sheet = Image.new("RGB", (160 + a.candidates * cell, cell * len(rows) + 8), (96, 120, 96))
    d = ImageDraw.Draw(sheet)
    for r, (aid, cands) in enumerate(rows):
        d.text((6, r * cell + 30), aid, fill=(255, 255, 255))
        for c, sp in enumerate(cands):
            up = sp.resize((a.size * 6, a.size * 6), Image.NEAREST)
            sheet.paste(up, (160 + c * cell, r * cell + 6), up)
    n = len([f for f in os.listdir(a.out) if f.startswith("sheet_")])
    sheet.save(os.path.join(a.out, f"sheet_{n}.png"))
    print("sheet", n, flush=True)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("prompts"); p.add_argument("out")
    p.add_argument("--candidates", type=int, default=4)
    p.add_argument("--only", default="")
    p.add_argument("--steps", type=int, default=24)
    p.add_argument("--seed0", type=int, default=1000)
    p.add_argument("--size", type=int, default=16, help="output sprite size in px (16, 32, 64)")
    a = p.parse_args()
    prompts = json.load(open(a.prompts))
    if a.only:
        prompts = {k: v for k, v in prompts.items() if k in a.only.split(",")}
    from diffusers import StableDiffusionXLPipeline
    pipe = StableDiffusionXLPipeline.from_pretrained("stabilityai/stable-diffusion-xl-base-1.0", torch_dtype=torch.float16, variant="fp16")
    pipe.load_lora_weights("nerijs/pixel-art-xl", weight_name="pixel-art-xl.safetensors")
    pipe.enable_model_cpu_offload()
    os.makedirs(a.out, exist_ok=True)
    rows = []
    for aid, subject in prompts.items():
        # {"subject": ..., "face": [r, g, b]} makes a round profession token.
        face = None
        if isinstance(subject, dict):
            subject, face, a.size = subject["subject"], subject["face"], 32
        os.makedirs(os.path.join(a.out, aid), exist_ok=True)
        cands = []
        for i in range(a.candidates):
            seed = a.seed0 + i
            g = torch.Generator("cpu").manual_seed(seed)
            img = pipe(f"pixel art game icon, {subject}, 16x16 sprite style, flat colours, strong dark outline, light from top left, limited palette, centered, plain white background",
                       negative_prompt="blurry, gradient, anti-aliasing, text, watermark, 3d render, shadow, background scenery, frame",
                       num_inference_steps=a.steps, guidance_scale=6.5, generator=g).images[0]
            sp = coin(img, face) if face else to_sprite(img, a.size)
            sp.save(os.path.join(a.out, aid, f"{seed}.png"))
            img.save(os.path.join(a.out, aid, f"{seed}_full.png"))
            cands.append(sp)
        rows.append((aid, cands))
        print("done", aid, flush=True)
        if len(rows) % 8 == 0:
            save_sheet(rows[-8:], a)
            rows_saved = True
    if len(rows) % 8:
        save_sheet(rows[-(len(rows) % 8):], a)


if __name__ == "__main__":
    main()
