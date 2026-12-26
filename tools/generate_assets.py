"""Generates authentic vanilla-Minecraft-style pixel art textures for Oddhatch: Living Bestiary.
Inspired directly by vanilla turtle_egg, sniffer_egg, dragon_egg, sweet_berry_bush, and book textures:
- Soft low-noise 4-5 color palettes
- Natural matte shading (NO diagonal stripes, NO glitter spam, NO black cartoon outlines)
- Irregular open-air branching foliage for kinberry_bush
- Clean framed copper/oak/glass textures for the Incubator block
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(r"D:\Project\Oddhatch\common\src\main\resources\assets\oddhatch")
BLOCK_TEX = ROOT / "textures" / "block"
ITEM_TEX = ROOT / "textures" / "item"
BLOCK_TEX.mkdir(parents=True, exist_ok=True)
ITEM_TEX.mkdir(parents=True, exist_ok=True)

def rgba(hex_str, a=255):
    h = hex_str.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)

# Classic vanilla ovoid egg silhouette (16x16, gentle natural curve matching turtle_egg/egg)
EGG_MASK = [
    "................",
    "................",
    "......####......",
    ".....######.....",
    "....########....",
    "...##########...",
    "...##########...",
    "..############..",
    "..############..",
    "..############..",
    "..############..",
    "...##########...",
    "...##########...",
    "....########....",
    ".....######.....",
    "................",
]

def make_egg_item(outline, dark, mid, light, spot_dark, spot_light, spot_coords):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(EGG_MASK):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            edge = (
                y == 0 or y == 15 or x == 0 or x == 15
                or EGG_MASK[y - 1][x] != "#"
                or EGG_MASK[y + 1][x] != "#"
                or EGG_MASK[y][x - 1] != "#"
                or EGG_MASK[y][x + 1] != "#"
            )
            if edge:
                px[x, y] = rgba(outline)
            else:
                # Smooth natural radial-like matte shading (bright top-left, shadowed bottom-right)
                score = (y - 3) * 0.8 + (x - 5) * 0.65
                if score < 2.2:
                    px[x, y] = rgba(light)
                elif score < 6.4:
                    px[x, y] = rgba(mid)
                else:
                    px[x, y] = rgba(dark)
    # Minimal organic spots (2-4 soft marks only, turtle_egg style)
    for (x, y, is_hi) in spot_coords:
        if 0 <= x < 16 and 0 <= y < 16 and px[x, y][3] > 0:
            px[x, y] = rgba(spot_light if is_hi else spot_dark)
    return img

def make_egg_block(dark, mid, light, spot_dark, spot_light, spots):
    """Smooth matte shell texture designed for clean 3D block faces (turtle_egg / dragon_egg feel)."""
    img = Image.new("RGBA", (16, 16), rgba(mid))
    px = img.load()
    for y in range(16):
        for x in range(16):
            # Very subtle vertical ambient occlusion + gentle organic pixel variation
            if y >= 14 or x == 0 or x == 15:
                px[x, y] = rgba(dark)
            elif y <= 2:
                px[x, y] = rgba(light)
            elif y >= 11:
                px[x, y] = rgba(dark) if (x + y) % 3 == 0 else rgba(mid)
            elif y <= 5 and (x * 3 + y) % 5 == 0:
                px[x, y] = rgba(light)
            elif (x * 7 + y * 13) % 19 == 0:
                px[x, y] = rgba(dark)
            else:
                px[x, y] = rgba(mid)
    # Clean, sparse organic markings (never noisy diagonal stripes!)
    for (x, y, w, h, is_hi) in spots:
        c = rgba(spot_light if is_hi else spot_dark)
        for dy in range(h):
            for dx in range(w):
                if 0 <= x + dx < 16 and 0 <= y + dy < 16:
                    px[x + dx, y + dy] = c
    return img

def save_egg(name, outline, dark, mid, light, spot_dark, spot_light, item_spots, block_spots):
    it = make_egg_item(outline, dark, mid, light, spot_dark, spot_light, item_spots)
    bk = make_egg_block(dark, mid, light, spot_dark, spot_light, block_spots)
    it.save(ITEM_TEX / f"odd_egg_{name}.png")
    if name == "default":
        it.save(ITEM_TEX / "odd_egg.png")
    bk.save(BLOCK_TEX / f"odd_egg_{name}.png")

# 1. Default Strange Egg (clean turtle_egg-inspired cream parchment with muted teal flecks)
save_egg(
    "default",
    outline="#6e6552", dark="#b5aa91", mid="#d6ccb2", light="#e9e2ce",
    spot_dark="#5d8c86", spot_light="#8cb3ad",
    item_spots=[(6, 7, False), (7, 7, False), (6, 8, True), (10, 9, False), (9, 10, False)],
    block_spots=[(4, 6, 2, 2, False), (5, 6, 1, 1, True), (10, 8, 2, 2, False), (7, 11, 2, 1, False)]
)

# 2. Ender Dragon (vanilla dragon_egg matte obsidian-charcoal with subtle deep plum facets)
save_egg(
    "ender_dragon",
    outline="#0b0812", dark="#191423", mid="#282036", light="#3c304f",
    spot_dark="#5c2d73", spot_light="#9b4db8",
    item_spots=[(5, 7, False), (6, 7, True), (9, 9, False), (10, 9, False), (8, 5, False)],
    block_spots=[(4, 5, 2, 2, False), (4, 5, 1, 1, True), (10, 9, 2, 2, False), (7, 7, 1, 1, True)]
)

# 3. Wither (matte weathered basalt shell with faint pale soul-blue star specks)
save_egg(
    "wither",
    outline="#18191d", dark="#2c2e34", mid="#43464f", light="#5c606b",
    spot_dark="#385b69", spot_light="#8cb8c4",
    item_spots=[(6, 6, True), (9, 6, True), (7, 9, False), (8, 9, True)],
    block_spots=[(5, 6, 2, 1, True), (9, 6, 2, 1, True), (7, 9, 2, 2, False)]
)

# 4. Warden (matte deep sculk shell with subtle recessed soul-cyan heart mark)
save_egg(
    "warden",
    outline="#06141a", dark="#0f2b35", mid="#18414e", light="#275c6a",
    spot_dark="#19818c", spot_light="#54c4c9",
    item_spots=[(7, 7, False), (8, 7, True), (7, 8, True), (8, 8, False), (6, 5, False)],
    block_spots=[(6, 7, 4, 2, False), (7, 7, 2, 1, True), (3, 10, 2, 1, False), (11, 5, 2, 1, False)]
)

# 5. Guardian (matte prismarine teal with calm terracotta spine accents)
save_egg(
    "guardian",
    outline="#2c4f4c", dark="#4a807a", mid="#66a199", light="#84bbb2",
    spot_dark="#a85e3a", spot_light="#cc7d52",
    item_spots=[(6, 7, False), (7, 8, True), (10, 7, False), (9, 10, False)],
    block_spots=[(4, 6, 2, 2, False), (5, 6, 1, 1, True), (10, 9, 2, 1, True), (7, 4, 2, 1, False)]
)

# 6. Elder Guardian (weathered pale slate prismarine with soft dusty-indigo markings)
save_egg(
    "elder_guardian",
    outline="#5d616b", dark="#9297a3", mid="#b8bcc5", light="#d4d7de",
    spot_dark="#5d658a", spot_light="#8e82b0",
    item_spots=[(6, 7, False), (7, 7, True), (9, 9, False), (10, 10, False)],
    block_spots=[(4, 6, 2, 2, False), (4, 6, 1, 1, True), (10, 8, 2, 2, False), (7, 11, 2, 1, True)]
)

# Authentic vanilla sweet_berry_bush-style pixel art for Kinberry Bush (stages 0..3)
# NO ovals, NO black outlines, NO childish huge dots — airy branching twigs & muted greens!
FOLIAGE_MAPS = {
    0: [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "......l..l......",
        ".....lm..ml.....",
        "......s..s......",
        ".......t.t......",
        ".......tt.......",
        ".......t........",
    ],
    1: [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        ".....l...l......",
        "....lmm.mmd.....",
        "...lmmddmmdm....",
        "....dmmdmdd.....",
        "...lm.dtt.dm....",
        "....dm.tt.d.....",
        ".....d.tt.......",
        "......ttt.......",
        "......t.t.......",
    ],
    2: [
        "................",
        "................",
        "................",
        "....l.....l.....",
        "...lmm...mmd....",
        "..lmmdd.mmbmd...",
        "..dmmdm.dmmdm...",
        "...lmbmdmddm....",
        "..lmmdmddmdmd...",
        ".lmdmmmdmddmmd..",
        "..dmd.mttdm.d...",
        "...dm.mttd.dm...",
        "....d..tt..d....",
        "......ttt.......",
        "......t.t.......",
        ".....t...t......",
    ],
    3: [
        "................",
        "................",
        ".....l...l......",
        "...lmm...mmd....",
        "..lmmdd.mmrMd...",
        "..dmrMd.dmrdm...",
        "...lmdmdmddml...",
        ".lmmdmddmdmmdm..",
        ".dmmrdmdmddrmd..",
        "..dmdmmttdMmd...",
        ".lmd..mttd.dm...",
        "..dm..mtt..d....",
        "...d.rMtt.d.....",
        "......ttt.......",
        ".....t.t.t......",
        ".....t...t......",
    ],
}

BUSH_PALETTE = {
    ".": (0, 0, 0, 0),
    "l": rgba("#6d9142"),  # muted sage highlight (vanilla foliage)
    "m": rgba("#4d752e"),  # natural moss midtone
    "d": rgba("#31501d"),  # deep forest shadow
    "t": rgba("#59412b"),  # natural bark twig
    "s": rgba("#6e8042"),  # tender sprout stem
    "b": rgba("#b5738c"),  # tiny dusty-rose bud (stage 2)
    "r": rgba("#7d223e"),  # muted wild plum-crimson berry shadow
    "M": rgba("#b33f5e"),  # muted wild berry highlight
}

for stage, grid in FOLIAGE_MAPS.items():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            px[x, y] = BUSH_PALETTE[ch]
    img.save(BLOCK_TEX / f"kinberry_bush_stage{stage}.png")

# Refined vanilla-style Kinberry item (cluster of 2 wild berries on twig, sweet_berries style)
BERRY_ITEM = [
    "................",
    "................",
    ".........t......",
    "........tt......",
    ".......lm.l.....",
    "......lmm.ml....",
    "......s..s......",
    ".....rr..RR.....",
    "....rMrr.RMR....",
    "....rMMr.RMr....",
    "....rrrr.rrr....",
    ".....rr..rr.....",
    "......rMrr......",
    "......rrr.......",
    "................",
    "................",
]
BERRY_PAL = {
    ".": (0, 0, 0, 0),
    "t": rgba("#5e432b"),
    "s": rgba("#466929"),
    "l": rgba("#6f9443"),
    "m": rgba("#4f752f"),
    "r": rgba("#631932"),
    "R": rgba("#872646"),
    "M": rgba("#b84b6b"),
}
b_img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
bpx = b_img.load()
for y, row in enumerate(BERRY_ITEM):
    for x, ch in enumerate(row):
        bpx[x, y] = BERRY_PAL[ch]
b_img.save(ITEM_TEX / "kinberry.png")

# Minimal vanilla-style Kinberry seeds
SEEDS_ITEM = [
    "................",
    "................",
    "................",
    "................",
    ".......ab.......",
    "......bc..ab....",
    "..........bc....",
    "....ab..........",
    "...bc....ab.....",
    ".........bc..a..",
    ".....ab.....bc..",
    "....bc...ab.....",
    ".........bc.....",
    "................",
    "................",
    "................",
]
SEEDS_PAL = {
    ".": (0, 0, 0, 0),
    "a": rgba("#a36b84"),
    "b": rgba("#78485e"),
    "c": rgba("#523140"),
}
s_img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
spx = s_img.load()
for y, row in enumerate(SEEDS_ITEM):
    for x, ch in enumerate(row):
        spx[x, y] = SEEDS_PAL[ch]
s_img.save(ITEM_TEX / "kinberry_seeds.png")

# Refined vanilla book-style Living Bestiary item
book = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
bd = ImageDraw.Draw(book)
bd.rectangle([2, 2, 13, 14], fill=rgba("#6e4326"), outline=rgba("#3b2212"))
bd.rectangle([3, 3, 12, 13], fill=rgba("#875431"))
bd.rectangle([3, 3, 4, 13], fill=rgba("#4f2f19"))  # leather spine
bd.rectangle([12, 3, 13, 13], fill=rgba("#d6cbb2"))  # parchment pages edge
bd.line([12, 5, 13, 5], fill=rgba("#b5aa91"))
bd.line([12, 9, 13, 9], fill=rgba("#b5aa91"))
bd.rectangle([6, 6, 10, 10], fill=rgba("#527f78"), outline=rgba("#c29c4c"))  # subtle muted gold/teal emblem
bd.point((7, 7), fill=rgba("#b8cfc9"))
bd.point((5, 2), fill=rgba("#c29c4c"))
bd.point((11, 2), fill=rgba("#c29c4c"))
bd.point((5, 14), fill=rgba("#c29c4c"))
bd.point((11, 14), fill=rgba("#c29c4c"))
book.save(ITEM_TEX / "living_bestiary.png")

# Incubator Block textures (authentic vanilla copper + dark oak + clean glass chamber!)
inc_side = Image.new("RGBA", (16, 16), rgba("#d6e4e6", 90))  # transparent glass interior
idw = ImageDraw.Draw(inc_side)
# Oak wooden base plinth (y=12..15)
idw.rectangle([0, 12, 15, 15], fill=rgba("#6b4c2f"))
idw.line([0, 12, 15, 12], fill=rgba("#8a6440"))
idw.line([0, 15, 15, 15], fill=rgba("#47301c"))
for x in (3, 8, 12):
    idw.line([x, 13, x, 14], fill=rgba("#593e25"))
# Copper corner pillars & top rim (vanilla copper palette!)
idw.rectangle([0, 0, 15, 2], fill=rgba("#a66346"))
idw.line([0, 0, 15, 0], fill=rgba("#c98160"))
idw.line([0, 2, 15, 2], fill=rgba("#75422d"))
for x in (0, 14):
    idw.rectangle([x, 2, x + 1, 12], fill=rgba("#a66346"))
    idw.line([x + (0 if x == 0 else 1), 2, x + (0 if x == 0 else 1), 12], fill=rgba("#c98160"))
# Subtle oxidized verdigris rivets at corners
for (rx, ry) in [(1, 1), (14, 1), (1, 13), (14, 13)]:
    idw.point((rx, ry), fill=rgba("#5f9c88"))
# Subtle diagonal glass sheen pixels (vanilla glass style)
for (gx, gy) in [(4, 5), (5, 4), (4, 6), (10, 9), (11, 8)]:
    idw.point((gx, gy), fill=rgba("#eef7f8", 180))
# Hay nest strip visible inside bottom
for x in range(3, 13):
    idw.point((x, 11), fill=rgba("#c2a14a" if x % 2 == 0 else "#a38336"))
inc_side.save(BLOCK_TEX / "incubator_side.png")

inc_top = Image.new("RGBA", (16, 16), rgba("#d6e4e6", 90))
itd = ImageDraw.Draw(inc_top)
itd.rectangle([0, 0, 15, 15], outline=rgba("#a66346"), width=2)
itd.rectangle([0, 0, 15, 15], outline=rgba("#c98160"), width=1)
for (rx, ry) in [(1, 1), (14, 1), (1, 14), (14, 14)]:
    itd.point((rx, ry), fill=rgba("#5f9c88"))
for (gx, gy) in [(4, 4), (5, 3), (3, 5), (11, 11), (12, 10)]:
    itd.point((gx, gy), fill=rgba("#eef7f8", 170))
inc_top.save(BLOCK_TEX / "incubator_top.png")

inc_bot = Image.new("RGBA", (16, 16), rgba("#6b4c2f"))
ibd = ImageDraw.Draw(inc_bot)
ibd.rectangle([0, 0, 15, 15], outline=rgba("#47301c"), width=1)
for y in (4, 8, 12):
    ibd.line([1, y, 14, y], fill=rgba("#593e25"))
inc_bot.save(BLOCK_TEX / "incubator_bottom.png")

# Icon (256x256 nearest-neighbor with clean dark slate background)
icon = Image.new("RGBA", (256, 256), rgba("#211f24"))
ic = ImageDraw.Draw(icon)
ic.rectangle([10, 10, 245, 245], outline=rgba("#a66346"), width=6)
ic.rectangle([20, 20, 235, 235], fill=rgba("#2c2a30"))
egg_big = Image.open(ITEM_TEX / "odd_egg_default.png").resize((176, 176), Image.Resampling.NEAREST)
icon.paste(egg_big, (40, 40), egg_big)
icon.save(ROOT / "icon.png")

# Generate v2 preview contact sheet
out_sheet = Path(r"D:\Project\Oddhatch\docs\reports\assets-contact-sheet-v2.png")
out_sheet.parent.mkdir(parents=True, exist_ok=True)
items = [
    ("Default Egg", ITEM_TEX / "odd_egg_default.png"),
    ("Ender Dragon", ITEM_TEX / "odd_egg_ender_dragon.png"),
    ("Wither", ITEM_TEX / "odd_egg_wither.png"),
    ("Warden", ITEM_TEX / "odd_egg_warden.png"),
    ("Guardian", ITEM_TEX / "odd_egg_guardian.png"),
    ("Elder Guard.", ITEM_TEX / "odd_egg_elder_guardian.png"),
    ("Bestiary", ITEM_TEX / "living_bestiary.png"),
    ("Kin. Seeds", ITEM_TEX / "kinberry_seeds.png"),
    ("Kinberry", ITEM_TEX / "kinberry.png"),
    ("Bush Stg 0", BLOCK_TEX / "kinberry_bush_stage0.png"),
    ("Bush Stg 1", BLOCK_TEX / "kinberry_bush_stage1.png"),
    ("Bush Stg 2", BLOCK_TEX / "kinberry_bush_stage2.png"),
    ("Bush Stg 3", BLOCK_TEX / "kinberry_bush_stage3.png"),
    ("Incubator", BLOCK_TEX / "incubator_side.png"),
]
cols = 7
cw, ch = 136, 136
canvas = Image.new("RGBA", (cols * cw + 24, 2 * ch + 60), rgba("#2b292e"))
cd = ImageDraw.Draw(canvas)
cd.text((20, 14), "Oddhatch v2 - Vanilla-Style Pixel Art Textures (Eggs, Kinberry Bush, Incubator)", fill=rgba("#e9e2ce"))
for idx, (label, path) in enumerate(items):
    r, c = divmod(idx, cols)
    x0, y0 = 12 + c * cw, 48 + r * ch
    cd.rectangle([x0 + 5, y0 + 5, x0 + cw - 5, y0 + ch - 5], fill=rgba("#47444a"), outline=rgba("#8c8376"))
    spr = Image.open(path).convert("RGBA").resize((84, 84), Image.Resampling.NEAREST)
    canvas.paste(spr, (x0 + (cw - 84) // 2, y0 + 14), spr)
    cd.text((x0 + 16, y0 + 106), label, fill=rgba("#e9e2ce"))
canvas.save(out_sheet)
print("Generated v2 vanilla-style textures and contact sheet!")
