#!/usr/bin/env python3
"""Store assets for the Notes app: launcher-style icon and feed banner."""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

FONT_BOLD = "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf"
FONT_REG = "/usr/share/fonts/dejavu/DejaVuSans.ttf"

INK = (18, 14, 29)
TEXT = (245, 242, 255)
MUTED = (201, 192, 230)
VIOLET = (139, 92, 246)
DEEP = (91, 33, 182)
CHIP_BORDER = (94, 74, 158)
WHITE = (255, 255, 255)


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def diagonal_gradient(size, start, end):
    w, h = size
    img = Image.new("RGB", (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (x / max(1, w - 1) * 0.45 + y / max(1, h - 1) * 0.55)
            px[x, y] = lerp(start, end, t)
    return img


def rounded_mask(size, radius):
    mask = Image.new("L", size, 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return mask


def make_icon(scale=2, rounded=True):
    s = 512 * scale
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    radius = int(s * 0.225) if rounded else 0

    bg = diagonal_gradient((s, s), (155, 112, 255), (78, 28, 160)).convert("RGBA")
    img.paste(bg, (0, 0), rounded_mask((s, s), radius) if rounded else None)

    # soft highlight in the top-left corner
    glow = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((-s * 0.25, -s * 0.3, s * 0.75, s * 0.7), fill=(255, 255, 255, 58))
    glow = glow.filter(ImageFilter.GaussianBlur(s * 0.09))
    if rounded:
        glow = Image.composite(glow, Image.new("RGBA", (s, s), (0, 0, 0, 0)),
                               rounded_mask((s, s), radius))
    img = Image.alpha_composite(img, glow)

    # note shadow
    shadow = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle((s * 0.265, s * 0.205, s * 0.735, s * 0.795),
                         radius=int(s * 0.052), fill=(20, 8, 45, 120))
    shadow = shadow.filter(ImageFilter.GaussianBlur(s * 0.025))
    img = Image.alpha_composite(img, shadow)

    draw = ImageDraw.Draw(img)
    # note sheet
    draw.rounded_rectangle((s * 0.265, s * 0.185, s * 0.735, s * 0.775),
                           radius=int(s * 0.052), fill=WHITE)

    # text lines
    line_color = (216, 209, 240, 255)
    lx = s * 0.345
    for i, width in enumerate((0.31, 0.25, 0.19)):
        y = s * (0.305 + i * 0.068)
        draw.rounded_rectangle((lx, y, lx + s * width, y + s * 0.026),
                               radius=int(s * 0.013), fill=line_color)

    # picture block with mountains and sun
    px1, py1, px2, py2 = s * 0.345, s * 0.535, s * 0.655, s * 0.705
    block = diagonal_gradient((int(px2 - px1), int(py2 - py1)), (139, 92, 246), (91, 33, 182)).convert("RGBA")
    block = block.resize((int(px2 - px1), int(py2 - py1)))
    bm = Image.new("L", block.size, 0)
    ImageDraw.Draw(bm).rounded_rectangle((0, 0, block.size[0] - 1, block.size[1] - 1),
                                         radius=int(s * 0.03), fill=255)
    img.paste(block, (int(px1), int(py1)), bm)

    d2 = ImageDraw.Draw(img)
    d2.polygon([(s * 0.385, s * 0.675), (s * 0.455, s * 0.585),
                (s * 0.510, s * 0.645), (s * 0.550, s * 0.605),
                (s * 0.615, s * 0.675)], fill=WHITE)
    d2.ellipse((s * 0.575, s * 0.565, s * 0.607, s * 0.597), fill=WHITE)

    # subtle inner border
    if rounded:
        d2.rounded_rectangle((1, 1, s - 2, s - 2), radius=radius,
                             outline=(255, 255, 255, 38), width=max(1, s // 340))

    return img.resize((512, 512), Image.LANCZOS)


def fit_font(draw, text, path, max_size, max_width):
    size = max_size
    while size > 8:
        font = ImageFont.truetype(path, size)
        if draw.textlength(text, font=font) <= max_width:
            return font
        size -= 2
    return ImageFont.truetype(path, 8)


def make_banner(w, h):
    ss = 2
    W, H = w * ss, h * ss
    img = Image.new("RGBA", (W, H), INK + (255,))

    # background glows
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((W * 0.58, -H * 0.55, W * 1.25, H * 0.75), fill=(124, 58, 237, 150))
    gd.ellipse((-W * 0.25, H * 0.25, W * 0.42, H * 1.35), fill=(37, 99, 235, 95))
    glow = glow.filter(ImageFilter.GaussianBlur(W * 0.10))
    img = Image.alpha_composite(img, glow)

    # faint grid
    grid = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gr = ImageDraw.Draw(grid)
    step = max(24, W // 32)
    for x in range(0, W, step):
        gr.line((x, 0, x, H), fill=(255, 255, 255, 9), width=1)
    for y in range(0, H, step):
        gr.line((0, y, W, y), fill=(255, 255, 255, 9), width=1)
    img = Image.alpha_composite(img, grid)

    icon = make_icon(ss)
    icon_size = int(H * 0.56)
    icon = icon.resize((icon_size, icon_size), Image.LANCZOS)

    # icon glow and placement on the right
    icx = int(W * 0.795)
    icy = int(H * 0.50)
    halo = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    hd = ImageDraw.Draw(halo)
    hd.ellipse((icx - icon_size * 0.78, icy - icon_size * 0.78,
                icx + icon_size * 0.78, icy + icon_size * 0.78),
               fill=(139, 92, 246, 90))
    halo = halo.filter(ImageFilter.GaussianBlur(W * 0.04))
    img = Image.alpha_composite(img, halo)

    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle((icx - icon_size // 2 + W * 0.012, icy - icon_size // 2 + H * 0.035,
                          icx + icon_size // 2 + W * 0.012, icy + icon_size // 2 + H * 0.035),
                         radius=int(icon_size * 0.225), fill=(8, 4, 20, 150))
    shadow = shadow.filter(ImageFilter.GaussianBlur(W * 0.018))
    img = Image.alpha_composite(img, shadow)

    icon = icon.rotate(-6, resample=Image.BICUBIC, expand=True)
    img.alpha_composite(icon, (icx - icon.width // 2, icy - icon.height // 2))

    draw = ImageDraw.Draw(img)
    left = int(W * 0.075)
    max_text = int(W * 0.52)

    label_font = fit_font(draw, "ANDROID · MATERIAL 3", FONT_BOLD, int(H * 0.045), max_text)
    label = "ANDROID  ·  MATERIAL 3"
    draw.text((left, H * 0.19), label, font=label_font, fill=(167, 139, 250, 255))

    title_font = fit_font(draw, "Заметки", FONT_BOLD, int(H * 0.20), max_text)
    draw.text((left, H * 0.27), "Заметки", font=title_font, fill=TEXT)

    tagline = "Лёгкие заметки с Material 3"
    tag_font = fit_font(draw, tagline, FONT_REG, int(H * 0.068), max_text)
    draw.text((left, H * 0.53), tagline, font=tag_font, fill=MUTED)

    # chips
    chips = ("Папки", "Корзина", "Рисование", "Свой акцент")
    chip_font = fit_font(draw, "Рисование", FONT_REG, int(H * 0.044), int(W * 0.12))
    pad_x, pad_y = int(H * 0.024), int(H * 0.015)
    gap = int(H * 0.016)
    x = left
    y = H * 0.68
    for text in chips:
        tw = draw.textlength(text, font=chip_font)
        w_chip = int(tw + pad_x * 2)
        h_chip = int(chip_font.size + pad_y * 2)
        if x + w_chip > W * 0.66:
            break
        draw.rounded_rectangle((x, y, x + w_chip, y + h_chip),
                               radius=h_chip // 2, outline=CHIP_BORDER,
                               width=max(1, int(H * 0.003)))
        draw.text((x + pad_x, y + pad_y - chip_font.size * 0.06), text,
                  font=chip_font, fill=(216, 208, 240, 255))
        x += w_chip + gap

    # accent line under the label
    draw.rounded_rectangle((left, H * 0.245, left + W * 0.055, H * 0.245 + H * 0.008),
                           radius=int(H * 0.004), fill=(139, 92, 246, 255))

    return img.resize((w, h), Image.LANCZOS).convert("RGB")


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else "store"
    os.makedirs(out, exist_ok=True)
    make_icon().save(os.path.join(out, "icon-512.png"))
    make_icon(rounded=False).save(os.path.join(out, "icon-512-square.png"))
    make_banner(1024, 500).save(os.path.join(out, "banner-1024x500.png"))
    make_banner(1280, 720).save(os.path.join(out, "banner-1280x720.png"))
    print("saved to", out)


if __name__ == "__main__":
    main()
