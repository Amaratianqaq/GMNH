"""Build the GMNH brass texture candidate v1.

This is a candidate folder; it does NOT overwrite kubejs/assets yet.
The silhouettes come from GTCEu 7.0.2's steam_oven / steam_grinder reference
textures; every bronze shade is remapped to an 8-step brass ramp.  GTCEu
itself is never modified: only gmnh: candidates are written here.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
REF = ROOT / ".tools" / "gtceu-7.0.2-assets" / "assets" / "gtceu" / "textures" / "block"
OUT = Path(__file__).resolve().parent
TEX = OUT / "assets" / "gmnh" / "textures" / "block"

# bronze ramp (GTCEu steam casing) sorted by luminance
BRONZE = [
    (0x6C, 0x53, 0x20), (0x77, 0x5B, 0x28), (0x86, 0x67, 0x32), (0x93, 0x71, 0x3B),
    (0xA4, 0x7B, 0x41), (0xAB, 0x85, 0x4C), (0xBB, 0x8E, 0x53), (0xC9, 0x96, 0x65),
]
# B ramp: brighter yellow brass, same 8-step structure (see .tmp_ref/brass_palette_options.png)
BRASS = [
    (0x5D, 0x42, 0x1B), (0x6F, 0x51, 0x1F), (0x86, 0x62, 0x26), (0x9B, 0x73, 0x2C),
    (0xB1, 0x85, 0x35), (0xC6, 0x98, 0x3F), (0xDC, 0xAE, 0x4A), (0xF4, 0xC7, 0x5A),
]
MAP = {b: p for b, p in zip(BRONZE, BRASS)}

CASING_SRC = REF / "casings" / "steam" / "bronze" / "top.png"
STEEL_SRC = REF / "casings" / "steam" / "steel" / "side.png"
FURNACE_DIR = REF / "multiblock" / "steam_oven"
TOWER_DIR = REF / "multiblock" / "steam_grinder"
BRICK_SRC = REF / "casings" / "steam" / "bricked_bronze" / "bottom.png"


def make_tower_brick() -> Image.Image:
    """GTCEu bricked_bronze 的 7 级砖面 → 黄铜砖（用 BRASS 的前 7 阶）。"""
    im = Image.open(BRICK_SRC).convert("RGBA")
    cols = sorted({p[:3] for p in im.getdata() if p[3] > 200},
                  key=lambda c: 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2])
    remap = dict(zip(cols, BRASS[:7]))
    px = im.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a and (r, g, b) in remap:
                px[x, y] = (*remap[(r, g, b)], a)
    return im
FURNACE_DST = TEX / "machines" / "brass_overpressure_furnace"
TOWER_DST = TEX / "machines" / "grace_refining_tower"


def recolour(src: Path) -> Image.Image:
    im = Image.open(src).convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a and (r, g, b) in MAP:
                px[x, y] = (*MAP[(r, g, b)], a)
    return im


def save(im: Image.Image, dst: Path) -> None:
    dst.parent.mkdir(parents=True, exist_ok=True)
    im.save(dst)
    print("wrote", dst.relative_to(ROOT), im.size)


def main() -> None:
    casing = recolour(CASING_SRC)
    save(casing, TEX / "brass_overpressure_casing.png")
    save(make_tower_brick(), TEX / "grace_tower_brick.png")

    for suffix in ("", "_active", "_emissive", "_active_emissive"):
        # steam_oven: all 4 states are single 16x16 frames
        save(recolour(FURNACE_DIR / f"overlay_front{suffix}.png"),
             FURNACE_DST / f"overlay_front{suffix}.png")

    # steam_grinder active overlay is 16x64 (4 animated frames). Use frame 0 as a
    # normal 16x16 static overlay for this candidate (same pixel scale, no mcmeta).
    for suffix in ("", "_emissive", "_active_emissive"):
        save(recolour(TOWER_DIR / f"overlay_front{suffix}.png"),
             TOWER_DST / f"overlay_front{suffix}.png")
    active = Image.open(TOWER_DIR / "overlay_front_active.png").convert("RGBA").crop((0, 0, 16, 16))
    px = active.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a and (r, g, b) in MAP:
                px[x, y] = (*MAP[(r, g, b)], a)
    save(active, TOWER_DST / "overlay_front_active.png")

    # ----- preview ---------------------------------------------------------
    steel = Image.open(STEEL_SRC).convert("RGBA")
    furnace_states = [recolour(FURNACE_DIR / f"overlay_front{s}.png") for s in ("", "_active")]
    tower_states = [recolour(TOWER_DIR / "overlay_front.png"), active]

    def composited(base, overlay):
        out = base.copy()
        out.alpha_composite(overlay)
        return out

    furnace_tiles = [casing, composited(casing, furnace_states[0]), composited(casing, furnace_states[1])]
    tower_tiles = [composited(steel, tower_states[0]), composited(steel, tower_states[1])]
    orig_tiles = [
        Image.open(CASING_SRC).convert("RGBA"),
        Image.open(FURNACE_DIR / "overlay_front.png").convert("RGBA"),
        Image.open(FURNACE_DIR / "overlay_front_active.png").convert("RGBA"),
        Image.open(TOWER_DIR / "overlay_front.png").convert("RGBA"),
        Image.open(TOWER_DIR / "overlay_front_active.png").convert("RGBA").crop((0, 0, 16, 16)),
    ]

    W = 1320
    BG = (28, 27, 24, 255)
    CARD = (46, 43, 37, 255)
    sheet = Image.new("RGBA", (W, 930), BG)
    d = ImageDraw.Draw(sheet)
    try:
        title = ImageFont.truetype(r"C:\Windows\Fonts\msyhbd.ttc", 30)
        sub = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 18)
        small = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 15)
    except OSError:
        title = sub = small = ImageFont.load_default()

    d.text((24, 14), "GMNH · 黄铜贴图候选 v1", font=title, fill=(246, 226, 162, 255))
    d.text((24, 56), "GTCEu 7.0.2 参考构图 → 8 阶黄铜重映射；原版贴图未改动（只写 gmnh 候选）",
           font=sub, fill=(208, 201, 180, 255))

    labels = ["黄铜超压炉壁", "黄铜超压熔炉 · 待机", "黄铜超压熔炉 · 运行", "炉泪精炼塔 · 待机", "炉泪精炼塔 · 运行"]
    tiles = furnace_tiles + tower_tiles
    S = 240
    for i, (tile, lab) in enumerate(zip(tiles, labels)):
        x = 24 + i * (S + 15)
        y = 98
        d.rectangle([x - 1, y - 1, x + S, y + S], fill=CARD, outline=(82, 73, 54, 255))
        sheet.alpha_composite(tile.resize((S, S), Image.NEAREST), (x, y))
        d.text((x + 2, y + S + 5), lab, font=sub, fill=(235, 230, 212, 255))

    d.text((24, 402), "原版 GTCEu 7.0.2 参考（左起：bronze 顶面 / steam_oven 待机 / 运行 / steam_grinder 待机 / 运行首帧）",
           font=sub, fill=(208, 201, 180, 255))
    S2 = 180
    for i, tile in enumerate(orig_tiles):
        x = 24 + i * (S2 + 12)
        y = 438
        d.rectangle([x - 1, y - 1, x + S2, y + S2], fill=CARD, outline=(70, 64, 50, 255))
        sheet.alpha_composite(tile.resize((S2, S2), Image.NEAREST), (x, y))

    # brass ramp swatches
    d.text((24, 648), "黄铜 8 阶色板（由 GTCEu 原 bronze 8 阶的明度位置重映射）", font=sub, fill=(208, 201, 180, 255))
    for i, c in enumerate(BRASS):
        x = 24 + i * 116
        d.rectangle([x, 684, x + 104, 744], fill=(*c, 255))
        d.text((x, 750), "#%02X%02X%02X" % c, font=small, fill=(205, 198, 178, 255))

    d.text((24, 800), "说明：炉壁=原版 bronze 顶面的明暗结构；熔炉正面=原版 steam_oven 的四态炉口；",
           font=small, fill=(188, 181, 162, 255))
    d.text((24, 824), "塔正面=原版 steam_grinder 四态机械窗（active 取首帧，候选阶段静态）。",
           font=small, fill=(188, 181, 162, 255))
    d.text((24, 868), "候选位于 art-candidates/brass-v1/；确认后才会替换 kubejs/assets/gmnh 下的占位稿。",
           font=small, fill=(150, 143, 124, 255))
    sheet.save(OUT / "preview.png")
    print("preview:", OUT / "preview.png")


if __name__ == "__main__":
    main()
