import os
from PIL import Image, ImageDraw

main_src = Image.open("app/src/main/assets/nl_logo_main.webp").convert("RGBA")
bgr_src = Image.open("app/src/main/assets/nl_logo_bgr.webp").convert("RGBA")

os.makedirs("app/src/main/res/drawable", exist_ok=True)

# 1. Home Screen Adaptive Icon foreground (432x432, NOT zoomed in - clean margin)
fg = Image.new("RGBA", (432, 432), (0, 0, 0, 255))
inner = main_src.resize((276, 276), Image.LANCZOS)
fg.paste(inner, (78, 78), inner)
fg.save("app/src/main/res/drawable/ic_nl_launcher_fg.png")

# 2. Legacy mipmap launcher icons (clean padding, not zoomed)
for dens, sz in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    d = f"app/src/main/res/mipmap-{dens}"
    os.makedirs(d, exist_ok=True)
    main_src.resize((sz, sz), Image.LANCZOS).save(f"{d}/ic_launcher.png")

# 3. Transparent BGR logo for top-left navbar next to NL Launcher
bgr_src.resize((192, 192), Image.LANCZOS).save("app/src/main/res/drawable/ic_nl_nav_logo.png")
for dens, sz in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    d = f"app/src/main/res/drawable-{dens}"
    os.makedirs(d, exist_ok=True)
    bgr_src.resize((sz, sz), Image.LANCZOS).save(f"{d}/ic_nl_nav_logo.png")

# 4. Circular main NL logo (for Splash, Back-to-Launcher, Floating Mod Button, About) - unzoomed
def make_circle(im_src, sz):
    canvas = Image.new("RGBA", (sz, sz), (0, 0, 0, 255))
    pad = int(sz * 0.08)
    inner_sz = sz - 2 * pad
    resized = im_src.resize((inner_sz, inner_sz), Image.LANCZOS)
    canvas.paste(resized, (pad, pad), resized)
    mask = Image.new("L", (sz, sz), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, sz - 1, sz - 1), fill=255)
    out = Image.new("RGBA", (sz, sz), (0, 0, 0, 0))
    out.paste(canvas, (0, 0), mask)
    return out

make_circle(main_src, 192).save("app/src/main/res/drawable/ic_leaf_logo.png")
for dens, sz in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    d = f"app/src/main/res/drawable-{dens}"
    os.makedirs(d, exist_ok=True)
    c = make_circle(main_src, sz)
    c.save(f"{d}/ic_leaf_logo.png")
    c.save(f"{d}/ic_leaf_logo_mono.png")

print("Generated all crisp NL icons (BGR transparent for navbar + unzoomed main logo)!")
