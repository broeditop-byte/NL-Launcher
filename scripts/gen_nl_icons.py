import os
from PIL import Image, ImageDraw

src = Image.open("app/src/main/assets/nl_logo_raw.jpg").convert("RGBA")
w, h = src.size
side = min(w, h)
src = src.crop(((w - side) // 2, (h - side) // 2, (w + side) // 2, (h + side) // 2))

# 1. Adaptive icon foreground (432x432 with safe-zone padding on black)
os.makedirs("app/src/main/res/drawable", exist_ok=True)
fg = Image.new("RGBA", (432, 432), (0, 0, 0, 255))
inner = src.resize((300, 300), Image.LANCZOS)
fg.paste(inner, (66, 66), inner)
fg.save("app/src/main/res/drawable/ic_nl_launcher_fg.png")

# 2. Legacy mipmap launcher icons
for dens, sz in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    d = f"app/src/main/res/mipmap-{dens}"
    os.makedirs(d, exist_ok=True)
    src.resize((sz, sz), Image.LANCZOS).save(f"{d}/ic_launcher.png")

# 3. Circular NL logo for Top Bar, Splash, Back-to-Launcher & In-Game Floating Mod Button
def make_circle(sz):
    im = src.resize((sz, sz), Image.LANCZOS)
    mask = Image.new("L", (sz, sz), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, sz - 1, sz - 1), fill=255)
    out = Image.new("RGBA", (sz, sz), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out

make_circle(192).save("app/src/main/res/drawable/ic_leaf_logo.png")
for dens, sz in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    d = f"app/src/main/res/drawable-{dens}"
    os.makedirs(d, exist_ok=True)
    c = make_circle(sz)
    c.save(f"{d}/ic_leaf_logo.png")
    c.save(f"{d}/ic_leaf_logo_mono.png")

print("All NL Launcher icons generated!")
