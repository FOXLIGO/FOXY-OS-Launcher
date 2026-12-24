import os
from PIL import Image, ImageDraw, ImageFilter

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS_DIR = os.path.join(BASE, "assets")
RES_DIR = os.path.join(BASE, "app", "src", "main", "res")

SIZE = 1024  # 2x supersampling
OUT_SIZE = 512

BG_DARK = (15, 23, 42, 255)       # #0F172A
BG_BORDER = (51, 65, 85, 255)     # #334155
ORANGE_MAIN = (249, 115, 22, 255) # #F97316
ORANGE_DEEP = (234, 88, 12, 255)  # #EA580C
ORANGE_LITE = (251, 146, 60, 255) # #FB923C
CYAN = (34, 211, 238, 255)        # #22D3EE
CYAN_SOFT = (34, 211, 238, 190)
SLATE_FACE = (30, 41, 59, 255)    # #1E293B
WHITE_ICE = (241, 245, 249, 255)

def draw_bg(img):
    draw = ImageDraw.Draw(img)
    pad = 24
    radius = 210
    draw.rounded_rectangle(
        [pad, pad, SIZE - pad, SIZE - pad],
        radius=radius,
        fill=BG_DARK,
        outline=BG_BORDER,
        width=10,
    )
    # Subtle ambient glow behind fox
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([200, 180, SIZE - 200, SIZE - 220], fill=(249, 115, 22, 34))
    gd.ellipse([300, 460, SIZE - 300, SIZE - 140], fill=(34, 211, 238, 26))
    glow = glow.filter(ImageFilter.GaussianBlur(75))
    mask = Image.new("L", (SIZE, SIZE), 0)
    ImageDraw.Draw(mask).rounded_rectangle([pad, pad, SIZE - pad, SIZE - pad], radius=radius, fill=255)
    img.paste(Image.alpha_composite(img, glow), (0, 0), mask)

def draw_fox_emblem(img):
    cx = SIZE // 2

    # Soft cyan/orange halo ring accent
    ring = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    rd = ImageDraw.Draw(ring)
    rd.ellipse([160, 160, SIZE - 160, SIZE - 160], outline=(34, 211, 238, 45), width=6)
    img.alpha_composite(ring)

    # Low-poly geometric fox head facets
    # Coordinates designed symmetrically around cx=512
    ear_l_tip = (232, 188)
    ear_l_outer = (196, 476)
    ear_l_inner = (412, 360)

    ear_r_tip = (SIZE - 232, 188)
    ear_r_outer = (SIZE - 196, 476)
    ear_r_inner = (SIZE - 412, 360)

    forehead_top = (cx, 376)
    cheek_l = (244, 594)
    cheek_r = (SIZE - 244, 594)
    snout_l = (414, 718)
    snout_r = (SIZE - 414, 718)
    chin = (cx, 818)
    bridge_mid = (cx, 636)

    # Glow under fox
    shadow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.polygon([ear_l_tip, ear_l_outer, cheek_l, chin, cheek_r, ear_r_outer, ear_r_tip, ear_r_inner, forehead_top, ear_l_inner],
               fill=(249, 115, 22, 60))
    shadow = shadow.filter(ImageFilter.GaussianBlur(28))
    img.alpha_composite(shadow)

    d = ImageDraw.Draw(img)

    # Outer ears
    d.polygon([ear_l_tip, ear_l_outer, ear_l_inner], fill=ORANGE_DEEP)
    d.polygon([ear_r_tip, ear_r_outer, ear_r_inner], fill=ORANGE_DEEP)

    # Inner ear geometric cyan highlights
    d.polygon([(264, 274), (244, 434), (376, 374)], fill=SLATE_FACE)
    d.polygon([(SIZE - 264, 274), (SIZE - 244, 434), (SIZE - 376, 374)], fill=SLATE_FACE)
    d.polygon([(276, 304), (264, 408), (344, 374)], fill=CYAN_SOFT)
    d.polygon([(SIZE - 276, 304), (SIZE - 264, 408), (SIZE - 344, 374)], fill=CYAN_SOFT)

    # Forehead facets
    d.polygon([ear_l_inner, forehead_top, bridge_mid, ear_l_outer], fill=ORANGE_MAIN)
    d.polygon([ear_r_inner, forehead_top, bridge_mid, ear_r_outer], fill=ORANGE_LITE)

    # Cheek facets (dark slate + crisp contrast)
    d.polygon([ear_l_outer, cheek_l, bridge_mid], fill=ORANGE_DEEP)
    d.polygon([ear_r_outer, cheek_r, bridge_mid], fill=ORANGE_MAIN)

    # Lower cheek / muzzle (cool ice-white geometric triangles for iconic fox silhouette)
    d.polygon([cheek_l, snout_l, bridge_mid], fill=WHITE_ICE)
    d.polygon([cheek_r, snout_r, bridge_mid], fill=(203, 213, 225, 255))

    # Chin / nose bridge
    d.polygon([snout_l, chin, bridge_mid], fill=SLATE_FACE)
    d.polygon([snout_r, chin, bridge_mid], fill=(24, 34, 52, 255))

    # Sharp cyan geometric eyes
    eye_layer = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    ed = ImageDraw.Draw(eye_layer)
    ed.polygon([(304, 502), (434, 548), (350, 566)], fill=CYAN)
    ed.polygon([(SIZE - 304, 502), (SIZE - 434, 548), (SIZE - 350, 566)], fill=CYAN)
    # Glowing nose diamond
    ed.polygon([(cx, 720), (cx + 42, 764), (cx, 818), (cx - 42, 764)], fill=CYAN)
    img.alpha_composite(eye_layer.filter(ImageFilter.GaussianBlur(14)))
    img.alpha_composite(eye_layer)

    # Crisp dark bevel nose core for sharpness
    d.polygon([(cx, 742), (cx + 22, 766), (cx, 796), (cx - 22, 766)], fill=BG_DARK)

    # Subtle edge stroke for razor sharpness at 48x48
    d.line([ear_l_tip, ear_l_outer, cheek_l, chin, cheek_r, ear_r_outer, ear_r_tip, ear_r_inner, forehead_top, ear_l_inner, ear_l_tip],
           fill=(255, 255, 255, 90), width=4)

def main():
    os.makedirs(ASSETS_DIR, exist_ok=True)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    draw_bg(img)
    draw_fox_emblem(img)

    master = img.resize((OUT_SIZE, OUT_SIZE), Image.Resampling.LANCZOS)
    master_path = os.path.join(ASSETS_DIR, "icon_source.png")
    master.save(master_path, "PNG")
    print(f"Saved {master_path} ({master.size})")

    densities = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
    }
    for folder, px in densities.items():
        out_dir = os.path.join(RES_DIR, folder)
        os.makedirs(out_dir, exist_ok=True)
        out_path = os.path.join(out_dir, "ic_launcher.png")
        master.resize((px, px), Image.Resampling.LANCZOS).save(out_path, "PNG")
        print(f"Saved {out_path} ({px}x{px})")

if __name__ == "__main__":
    main()
