"""Renders every scene of art.html to an optimised PNG (the single phones: WebP with alpha) with Chromium.
Usage: python3 docs/art/render.py <output dir> [scene ...]   (needs playwright and Pillow)
The pictures are illustrations drawn for the project: every screen is invented, and there are no screenshots or personal data.
The files used by the stable README are copied from the output into release/stable/images/."""
import io, pathlib, sys
from PIL import Image
from playwright.sync_api import sync_playwright
here = pathlib.Path(__file__).resolve().parent
out = pathlib.Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
only = sys.argv[2:]
def squeeze(png: bytes, alpha: bool) -> Image.Image:
    im = Image.open(io.BytesIO(png))
    if alpha:
        return im.convert("RGBA").quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG)
    return im.convert("RGB").quantize(256, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.FLOYDSTEINBERG)
with sync_playwright() as p:
    b = p.chromium.launch()
    probe = b.new_page(); probe.goto((here / "art.html").as_uri())
    names = probe.evaluate("window.__scenes"); probe.close()
    for name in names:
        if only and name not in only: continue
        url = (here / "art.html").as_uri() + f"?s={name}"
        probe = b.new_page(); probe.goto(url); w, h = probe.evaluate("window.__size"); probe.close()
        single = name.startswith("phone-")
        page = b.new_page(viewport={"width": w, "height": h}, device_scale_factor=2 if single else 1)
        page.goto(url); page.evaluate("document.fonts.ready"); page.wait_for_timeout(200)
        png = page.screenshot(omit_background=single); page.close()
        if single:  # soft shadows band in a 256-colour PNG, so the single phones are lossy WebP with alpha
            Image.open(io.BytesIO(png)).convert("RGBA").save(out / f"{name}.webp", quality=90, method=6)
        else:
            squeeze(png, False).save(out / f"{name}.png", optimize=True)
        print(name, w, h)
    b.close()
