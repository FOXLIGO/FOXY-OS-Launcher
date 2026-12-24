import os
from PIL import Image, ImageDraw

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES_DIR = os.path.join(BASE, "app", "src", "main", "res")

SIZE = 512  # supersample for crisp edges
WHITE = (255, 255, 255, 255)
TRANSPARENT = (0, 0, 0, 0)

def generate_drawer_icon():
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)

    dot = 96
    gap = 48
    total = dot * 3 + gap * 2
    start = (SIZE - total) // 2
    radius = 28

    for row in range(3):
        for col in range(3):
            x0 = start + col * (dot + gap)
            y0 = start + row * (dot + gap)
            d.rounded_rectangle([x0, y0, x0 + dot, y0 + dot], radius=radius, fill=WHITE)

    sizes = {
        "drawable-mdpi": 32,
        "drawable-hdpi": 48,
        "drawable-xhdpi": 64,
    }
    for folder, px in sizes.items():
        out_dir = os.path.join(RES_DIR, folder)
        os.makedirs(out_dir, exist_ok=True)
        out_path = os.path.join(out_dir, "ic_drawer.png")
        img.resize((px, px), Image.Resampling.LANCZOS).save(out_path, "PNG")
        print(f"Saved {out_path} ({px}x{px})")

if __name__ == "__main__":
    generate_drawer_icon()
