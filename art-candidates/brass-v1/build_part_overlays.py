"""Part overlays for the GMNH brass steam parts (candidate v1).

The casing comes from the same gmnh:brass_overpressure_casing texture as the
furnace wall.  Only the front overlay changes:
  input bus  = original green pipe_in frame + orange item_hatch marks
  output bus = original red pipe_out frame  + orange item_hatch marks
  input hatch= original grey pump frame

Outputs go to art-candidates/brass-v1/assets/gmnh/... (same layout as final);
copy that assets tree into gmnh-modpack/kubejs when applying.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
REF = ROOT / ".tools" / "gtceu-7.0.2-assets" / "assets" / "gtceu" / "textures" / "block"
OUT = Path(__file__).resolve().parent / "assets" / "gmnh" / "textures" / "block" / "machines"


def first_frame(im: Image.Image) -> Image.Image:
    im = im.convert("RGBA")
    return im.crop((0, 0, 16, 16)) if im.height > 16 else im


def save_all_states(img: Image.Image, part: str) -> None:
    for suffix in ("", "_active", "_emissive", "_active_emissive"):
        dst = OUT / part / f"overlay_front{suffix}.png"
        dst.parent.mkdir(parents=True, exist_ok=True)
        img.save(dst)
        print("wrote", dst.relative_to(ROOT))


def main() -> None:
    marks = Image.open(REF / "overlay" / "machine" / "overlay_item_hatch.png").convert("RGBA")

    for part, pipe in (
        ("brass_steam_input_bus", "overlay_pipe_in_emissive.png"),
        ("brass_steam_output_bus", "overlay_pipe_out_emissive.png"),
    ):
        icon = first_frame(Image.open(REF / "overlay" / "machine" / pipe))
        icon.alpha_composite(marks)
        save_all_states(icon, part)

    pump = first_frame(Image.open(REF / "cover" / "pump.png"))
    save_all_states(pump, "brass_steam_input_hatch")


if __name__ == "__main__":
    main()
