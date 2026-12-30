import math
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

OUT_DIR = "play_store/graphics"
SHOTS_DIR = "play_store/screenshots"
os.makedirs(OUT_DIR, exist_ok=True)


def load_font(size: int, bold: bool = False):
    candidates = [
        r"C:\Windows\Fonts\segoeuib.ttf" if bold else r"C:\Windows\Fonts\segoeui.ttf",
        r"C:\Windows\Fonts\arialbd.ttf" if bold else r"C:\Windows\Fonts\arial.ttf",
        r"C:\Windows\Fonts\calibrib.ttf" if bold else r"C:\Windows\Fonts\calibri.ttf",
    ]
    for path in candidates:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def draw_gradient_bg(size, c_top, c_bot):
    w, h = size
    img = Image.new("RGBA", size)
    px = img.load()
    for y in range(h):
        t = y / max(1, h - 1)
        r = int(c_top[0] + (c_bot[0] - c_top[0]) * t)
        g = int(c_top[1] + (c_bot[1] - c_top[1]) * t)
        b = int(c_top[2] + (c_bot[2] - c_top[2]) * t)
        for x in range(w):
            px[x, y] = (r, g, b, 255)
    return img


def render_emblem(size: int) -> Image.Image:
    """Supersampled OffVox microphone + keyboard emblem matching ic_launcher."""
    s = 4
    S = size * s
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Soft outer blue ring
    pad = int(S * 0.04)
    d.ellipse([pad, pad, S - pad, S - pad], fill=(23, 37, 84, 255))
    pad2 = int(S * 0.11)
    d.ellipse([pad2, pad2, S - pad2, S - pad2], fill=(29, 78, 216, 255))

    # Subtle inner highlight ring
    d.ellipse([pad2, pad2, S - pad2, S - pad2], outline=(96, 165, 250, 110), width=int(S * 0.012))

    # Side sound waves
    w_thick = int(S * 0.036)
    for lx in [0.245, 0.755]:
        x = int(S * lx)
        y1 = int(S * 0.305)
        y2 = int(S * 0.425)
        d.line([(x, y1), (x, y2)], fill=(147, 197, 253, 255), width=w_thick)
        r = w_thick // 2
        d.ellipse([x - r, y1 - r, x + r, y1 + r], fill=(147, 197, 253, 255))
        d.ellipse([x - r, y2 - r, x + r, y2 + r], fill=(147, 197, 253, 255))

    # Gold mic capsule
    mw = int(S * 0.195)
    mh = int(S * 0.32)
    mx0 = (S - mw) // 2
    my0 = int(S * 0.18)
    d.rounded_rectangle([mx0, my0, mx0 + mw, my0 + mh], radius=mw // 2, fill=(250, 204, 21, 255))
    # Subtle warm highlight on mic
    d.rounded_rectangle(
        [mx0 + int(mw * 0.18), my0 + int(mh * 0.12), mx0 + int(mw * 0.38), my0 + int(mh * 0.52)],
        radius=int(mw * 0.1),
        fill=(254, 240, 138, 170),
    )

    # White mic cradle arc
    cradle_r = int(S * 0.155)
    cx, cy = S // 2, int(S * 0.39)
    cradle_w = int(S * 0.035)
    d.arc(
        [cx - cradle_r, cy - cradle_r, cx + cradle_r, cy + cradle_r],
        start=0,
        end=180,
        fill=(255, 255, 255, 255),
        width=cradle_w,
    )
    # Round end caps
    for ang in (0, 180):
        px = cx + (cradle_r - cradle_w // 2) * (1 if ang == 0 else -1)
        rr = cradle_w // 2
        d.ellipse([px - rr, cy - rr, px + rr, cy + rr], fill=(255, 255, 255, 255))

    # Stem down to keyboard
    stem_x = S // 2
    d.line([(stem_x, cy + cradle_r - cradle_w // 2), (stem_x, int(S * 0.61))], fill=(255, 255, 255, 255), width=cradle_w)

    # Keyboard deck
    kx0, ky0 = int(S * 0.21), int(S * 0.60)
    kx1, ky1 = int(S * 0.79), int(S * 0.83)
    d.rounded_rectangle(
        [kx0, ky0, kx1, ky1],
        radius=int(S * 0.042),
        fill=(15, 23, 42, 255),
        outline=(226, 232, 240, 255),
        width=int(S * 0.025),
    )
    # Top row keys
    key_w = int(S * 0.064)
    key_h = int(S * 0.048)
    gap = int(S * 0.018)
    row1_w = 6 * key_w + 5 * gap
    rx0 = (S - row1_w) // 2
    ry1 = int(S * 0.652)
    for i in range(6):
        x = rx0 + i * (key_w + gap)
        d.rounded_rectangle([x, ry1, x + key_w, ry1 + key_h], radius=int(S * 0.01), fill=(226, 232, 240, 255))

    # Bottom row keys + emerald spacebar
    ry2 = int(S * 0.728)
    side_w = int(S * 0.072)
    d.rounded_rectangle([rx0, ry2, rx0 + side_w, ry2 + key_h], radius=int(S * 0.01), fill=(148, 163, 184, 255))
    d.rounded_rectangle([rx0 + row1_w - side_w, ry2, rx0 + row1_w, ry2 + key_h], radius=int(S * 0.01), fill=(148, 163, 184, 255))
    sb_x0 = rx0 + side_w + gap
    sb_x1 = rx0 + row1_w - side_w - gap
    d.rounded_rectangle([sb_x0, ry2, sb_x1, ry2 + key_h], radius=int(S * 0.016), fill=(16, 185, 129, 255))

    return img.resize((size, size), Image.Resampling.LANCZOS)


def make_icon_512():
    bg = draw_gradient_bg((512, 512), (11, 18, 32), (9, 11, 16))
    emblem = render_emblem(440)
    bg.alpha_composite(emblem, ((512 - 440) // 2, (512 - 440) // 2))
    out = os.path.join(OUT_DIR, "icon_512.png")
    bg.convert("RGB").save(out, "PNG")
    print("Saved", out)


def make_feature_graphic():
    W, H = 1024, 500
    bg = draw_gradient_bg((W, H), (11, 18, 36), (17, 29, 64))

    # Ambient radial glow behind emblem
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([40, 40, 440, 440], fill=(37, 99, 235, 95))
    gd.ellipse([660, -100, 1140, 380], fill=(16, 185, 129, 55))
    glow = glow.filter(ImageFilter.GaussianBlur(70))
    bg.alpha_composite(glow)

    emblem = render_emblem(270)
    bg.alpha_composite(emblem, (96, (H - 270) // 2))

    d = ImageDraw.Draw(bg)
    f_title = load_font(78, bold=True)
    f_sub = load_font(30, bold=False)
    f_pill = load_font(20, bold=True)

    tx = 420
    d.text((tx, 108), "OffVox", font=f_title, fill=(248, 250, 252, 255))
    d.text((tx, 206), "100% Offline Voice Keyboard", font=f_sub, fill=(147, 197, 253, 255))
    d.text((tx, 248), "Private on-device dictation powered by TinyASR", font=load_font(22), fill=(203, 213, 225, 255))

    # Pills
    def draw_pill(x, y, text, fill, border, fg):
        bbox = d.textbbox((0, 0), text, font=f_pill)
        tw = bbox[2] - bbox[0]
        th = bbox[3] - bbox[1]
        pw = tw + 34
        ph = 44
        d.rounded_rectangle([x, y, x + pw, y + ph], radius=22, fill=fill, outline=border, width=2)
        d.text((x + 17, y + (ph - th) // 2 - 3), text, font=f_pill, fill=fg)
        return x + pw + 14

    nx = draw_pill(tx, 316, "English • Hindi • Tamil", (19, 36, 72, 255), (96, 165, 250, 255), (248, 250, 252, 255))
    draw_pill(nx, 316, "Zero Ads • GPLv3", (6, 78, 59, 255), (52, 211, 153, 255), (209, 250, 229, 255))

    d.text((tx, 386), "Built for universal accessibility by YAASH", font=load_font(18), fill=(148, 163, 184, 255))

    out = os.path.join(OUT_DIR, "feature_graphic_1024x500.png")
    bg.convert("RGB").save(out, "PNG")
    print("Saved", out)


def make_promo_screenshot(src_name: str, out_name: str, kicker: str, headline: str, sub: str, accent):
    W, H = 1080, 1920
    bg = draw_gradient_bg((W, H), (10, 16, 32), (17, 24, 45))

    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([180, -140, 900, 560], fill=(accent[0], accent[1], accent[2], 70))
    glow = glow.filter(ImageFilter.GaussianBlur(90))
    bg.alpha_composite(glow)

    d = ImageDraw.Draw(bg)
    f_kick = load_font(30, bold=True)
    f_head = load_font(76, bold=True)
    f_sub = load_font(36, bold=False)

    # Kicker pill
    kb = d.textbbox((0, 0), kicker, font=f_kick)
    kw = (kb[2] - kb[0]) + 48
    kx = (W - kw) // 2
    d.rounded_rectangle([kx, 96, kx + kw, 156], radius=30, fill=(19, 23, 34, 230), outline=accent + (255,), width=3)
    d.text((kx + 24, 108), kicker, font=f_kick, fill=accent + (255,))

    # Headline
    hb = d.textbbox((0, 0), headline, font=f_head)
    d.text(((W - (hb[2] - hb[0])) // 2, 186), headline, font=f_head, fill=(248, 250, 252, 255))

    # Subtitle
    sb = d.textbbox((0, 0), sub, font=f_sub)
    d.text(((W - (sb[2] - sb[0])) // 2, 286), sub, font=f_sub, fill=(203, 213, 225, 255))

    # Phone frame with real screenshot
    shot_path = os.path.join(SHOTS_DIR, src_name)
    shot = Image.open(shot_path).convert("RGBA")
    frame_w = 780
    scale = frame_w / shot.width
    frame_h = int(shot.height * scale)
    if frame_h > 1440:
        frame_h = 1440
        scale = frame_h / shot.height
        frame_w = int(shot.width * scale)

    shot_resized = shot.resize((frame_w, frame_h), Image.Resampling.LANCZOS)
    mask = Image.new("L", (frame_w, frame_h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, frame_w, frame_h], radius=46, fill=255)

    fx = (W - frame_w) // 2
    fy = 385
    bezel = 16
    # Shadow
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        [fx - bezel, fy - bezel + 18, fx + frame_w + bezel, fy + frame_h + bezel + 18],
        radius=60,
        fill=(0, 0, 0, 175),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(28))
    bg.alpha_composite(shadow)

    d.rounded_rectangle(
        [fx - bezel, fy - bezel, fx + frame_w + bezel, fy + frame_h + bezel],
        radius=58,
        fill=(15, 23, 42, 255),
        outline=(71, 85, 105, 255),
        width=4,
    )
    bg.paste(shot_resized, (fx, fy), mask)

    out = os.path.join(OUT_DIR, out_name)
    bg.convert("RGB").save(out, "PNG")
    print("Saved", out)


if __name__ == "__main__":
    make_icon_512()
    make_feature_graphic()
    make_promo_screenshot(
        "phone_final_main.png",
        "promo_01_setup.png",
        "100% OFFLINE & PRIVATE",
        "Speak. Type. Anywhere.",
        "Zero cloud, zero ads, runs on your CPU",
        (56, 189, 248),
    )
    make_promo_screenshot(
        "phone_compact_pad.png",
        "promo_02_voice_pad.png",
        "COMPACT ACCESSIBLE PAD",
        "More Room to Read",
        "One-tap Undo, Delete, Send & Switch",
        (16, 185, 129),
    )
    make_promo_screenshot(
        "03_languages.png",
        "promo_03_languages.png",
        "TINYASR LANGUAGE PACKS",
        "English, Hindi & Tamil",
        "Download once or sideload offline",
        (250, 204, 21),
    )
    make_promo_screenshot(
        "04_settings.png",
        "promo_04_settings.png",
        "BUILT FOR ACCESSIBILITY",
        "Tuned for Every Hand",
        "High contrast, voice commands & scale",
        (96, 165, 250),
    )
