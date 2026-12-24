import math
import os
from PIL import Image, ImageDraw

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES_DIR = os.path.join(BASE, "app", "src", "main", "res")

SIZE = 512  # high supersampling for crisp edges
COLOR = (226, 232, 240, 255)  # #E2E8F0 light slate
TRANSPARENT = (0, 0, 0, 0)

def generate_gear():
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    cx, cy = SIZE / 2.0, SIZE / 2.0

    num_teeth = 8
    r_outer = 212
    r_base = 162
    r_hole = 82

    # Build smooth geometric gear polygon
    pts = []
    step = 2 * math.pi / num_teeth
    for i in range(num_teeth):
        a0 = i * step
        # tooth root -> bevel up -> flat top -> bevel down
        angles_radii = [
            (a0 - step * 0.28, r_base),
            (a0 - step * 0.19, r_outer),
            (a0 + step * 0.19, r_outer),
            (a0 + step * 0.28, r_base),
        ]
        for ang, rad in angles_radii:
            pts.append((cx + rad * math.cos(ang), cy + rad * math.sin(ang)))

    d.polygon(pts, fill=COLOR)
    d.ellipse([cx - r_base, cy - r_base, cx + r_base, cy + r_base], fill=COLOR)
    # Punch crisp center hole
    d.ellipse([cx - r_hole, cy - r_hole, cx + r_hole, cy + r_hole], fill=TRANSPARENT)

    sizes = {
        "drawable-mdpi": 24,
        "drawable-hdpi": 36,
        "drawable-xhdpi": 48,
    }
    for folder, px in sizes.items():
        out_dir = os.path.join(RES_DIR, folder)
        os.makedirs(out_dir, exist_ok=True)
        out_path = os.path.join(out_dir, "ic_settings.png")
        img.resize((px, px), Image.Resampling.LANCZOS).save(out_path, "PNG")
        print(f"Saved {out_path} ({px}x{px})")

if __name__ == "__main__":
    generate_gear()
