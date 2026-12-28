"""Draw the GMNH G1 textures (16x16 pixel art) with Pillow.

Run:
    python tools/draw_g1_textures.py
from the modpack root.  Outputs go to kubejs/assets/{gmnh,gtceu}/
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "kubejs" / "assets"


def save(img: Image.Image, rel: str) -> None:
    out = ASSETS / rel
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    print("wrote", out.relative_to(ROOT), img.size)


# --- palette (warm brass) ---------------------------------------------------
K = (43, 31, 12, 255)      # deepest outline
D = (93, 66, 24, 255)      # shadow brass
M = (141, 101, 38, 255)    # mid-dark brass
B = (184, 143, 63, 255)    # base brass
H = (222, 184, 100, 255)   # highlight
L = (247, 222, 148, 255)   # top-left glint
# glass / fire colours
G0 = (27, 54, 52, 255)     # idle glass
G1 = (49, 83, 70, 255)
G2 = (76, 119, 92, 255)
F0 = (74, 45, 22, 255)     # unlit firebox bars
F1 = (255, 168, 48, 255)   # lit firebox
F2 = (255, 226, 122, 255)  # bright core
F3 = (196, 107, 46, 255)   # ember


def empty() -> Image.Image:
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


# ---------------------------------------------------------------------------
# 1. Brass overpressure furnace casing (cube_all)
# ---------------------------------------------------------------------------
def make_casing() -> Image.Image:
    im = empty()
    px = im.load()

    # slightly lighter toward the top-left so the rivets read in 3D
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                continue
            shade = (x + y) % 7
            if shade == 0:
                px[x, y] = M
            elif shade == 1:
                px[x, y] = H
            else:
                px[x, y] = B
    # outer bevel
    for i in range(16):
        px[i, 0] = H
        px[0, i] = H
        px[i, 15] = D
        px[15, i] = D
    px[0, 0] = K
    px[15, 0] = K
    px[0, 15] = K
    px[15, 15] = K
    # inner shadow ring, then plate seam (two horizontal bands)
    for i in range(2, 14):
        px[i, 1] = H if i < 10 else B
        px[1, i] = H if i < 10 else B
        px[i, 14] = D
        px[14, i] = D
    for x in range(2, 14):
        px[x, 8] = D
        px[x, 7] = H if x % 3 else L
        px[x, 9] = M
    # diagonal braces (very GT-casing like)
    for i in range(2, 7):
        px[i + 1, i] = D if i < 4 else M
        px[14 - i, 12 - i] = D if i < 4 else M
    # four corner rivets (2x2)
    for cx, cy in ((3, 3), (12, 3), (3, 12), (12, 12)):
        px[cx, cy] = L
        px[cx + 1, cy] = H
        px[cx, cy + 1] = H
        px[cx + 1, cy + 1] = D
    # small centre boss
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
        px[7 + dx, 4 + dy] = H if dx == 0 or dy == 0 else D
    return im


# ---------------------------------------------------------------------------
# 2. Brass overpressure furnace front overlay (4 states)
# ---------------------------------------------------------------------------
def _furnace_front(active: bool, emissive_only: bool) -> Image.Image:
    im = empty()
    px = im.load()

    def put(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            px[x, y] = c

    if not emissive_only:
        # dark frame around a full-front furnace face
        for x in range(2, 14):
            put(x, 1, K)
            put(x, 14, K)
        for y in range(1, 15):
            put(2, y, K)
            put(13, y, K)
        # brass inner frame
        for x in range(3, 13):
            put(x, 2, H)
            put(x, 13, D)
        for y in range(2, 14):
            put(3, y, H)
            put(12, y, D)
        # recessed dark face
        for y in range(3, 13):
            for x in range(4, 12):
                put(x, y, (27, 22, 16, 255))

        # pressure gauge, upper centre: brass rim + cream dial
        for y in range(3, 8):
            for x in range(4, 12):
                # ellipse mask around (7.5, 5)
                dx = (x - 7.5) / 3.6
                dy = (y - 4.6) / 2.2
                if dx * dx + dy * dy <= 1.0:
                    put(x, y, H if (x + y) % 2 else L)
        for y in range(4, 8):
            for x in range(5, 11):
                dx = (x - 7.5) / 2.4
                dy = (y - 4.8) / 1.3
                if dx * dx + dy * dy <= 1.0:
                    put(x, y, (235, 227, 196, 255))
        # needle
        put(7, 5, (90, 52, 25, 255))
        put(8, 6, (140, 48, 30, 255))
        put(8, 4, (140, 48, 30, 255))
        put(7, 6, (60, 40, 30, 255))

        # firebox mouth: dark recess with bars
        for y in range(8, 13):
            for x in range(4, 12):
                put(x, y, (19, 14, 10, 255))
        # brass sill
        for x in range(4, 12):
            put(x, 12, D)
    # firebox bars (emissive part)
    bars = (5, 7, 9)
    for by in bars:
        for y in range(9, 12):
            put(by, y, (F1 if active else F0))
            if active:
                put(by, 10, F2)
    if not emissive_only:
        # rivets at the mouth corners
        for rx, ry in ((4, 8), (11, 8), (4, 11), (11, 11)):
            put(rx, ry, D)
    return im


# ---------------------------------------------------------------------------
# 3. Grace refining tower front overlay (4 states)
# ---------------------------------------------------------------------------
TOWER_IDLE = [
    "....kkkkkkkk....",
    "...kHHHHHHHHk...",
    "...kHBBBBBBHk...",
    "....kkkkkkkk....",
    "....kDggggDk....",
    "....kDgGGgDk....",
    "....kDgGGgDk....",
    "....kDggggDk....",
    "...kkkkkkkkkk...",
    "...kHHHHHHHHk...",
    "....kDggggDk....",
    "....kDgGGgDk....",
    "...kkkkkkkkkk...",
    "..kHHHHHHHHHHk..",
    "..kHBBBBBBBBHk..",
    "..kkkkkkkkkkkk..",
]


def _tower_front(active: bool, emissive_only: bool) -> Image.Image:
    im = empty()
    px = im.load()
    for y, row in enumerate(TOWER_IDLE):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            if emissive_only:
                # only the glowing drop / indicator is emissive
                if ch in ("G", "g"):
                    if y in (10, 11) and x in (7, 8):
                        px[x, y] = F2 if active else (74, 52, 30, 255)
                    elif active and ch == "G":
                        px[x, y] = F1
                continue
            if ch == "k":
                px[x, y] = K
            elif ch == "D":
                px[x, y] = D
            elif ch == "B":
                px[x, y] = B
            elif ch == "H":
                px[x, y] = H
            elif ch == "g":
                px[x, y] = G2 if active else G0
            elif ch == "G":
                px[x, y] = G1 if active else G0
    if not emissive_only:
        # the amber furnace tear floating in the sight glass
        for y in (9, 10, 11):
            px[7, y] = F2 if active else F3
            px[8, y] = F1 if active else F0
    else:
        # halo around the active drop
        if active:
            for x, y in ((6, 9), (9, 9), (6, 10), (9, 10), (7, 12), (8, 12)):
                px[x, y] = F1
    return im


def main() -> None:
    casing = make_casing()
    save(casing, "gmnh/textures/block/brass_overpressure_casing.png")
    # High-pressure steam hulls on this pack are brass: override the shared steel hull textures.
    for face in ("side", "top", "bottom"):
        save(casing, f"gtceu/textures/block/casings/steam/steel/{face}.png")

    for suffix, active in (("", False), ("_active", True)):
        save(_furnace_front(active=active, emissive_only=False),
             f"gmnh/textures/block/machines/brass_overpressure_furnace/overlay_front{suffix}.png")
        save(_tower_front(active=active, emissive_only=False),
             f"gmnh/textures/block/machines/grace_refining_tower/overlay_front{suffix}.png")
    save(_furnace_front(active=False, emissive_only=True),
         "gmnh/textures/block/machines/brass_overpressure_furnace/overlay_front_emissive.png")
    save(_furnace_front(active=True, emissive_only=True),
         "gmnh/textures/block/machines/brass_overpressure_furnace/overlay_front_active_emissive.png")
    save(_tower_front(active=False, emissive_only=True),
         "gmnh/textures/block/machines/grace_refining_tower/overlay_front_emissive.png")
    save(_tower_front(active=True, emissive_only=True),
         "gmnh/textures/block/machines/grace_refining_tower/overlay_front_active_emissive.png")


if __name__ == "__main__":
    main()
