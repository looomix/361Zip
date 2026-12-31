#!/usr/bin/env python3
"""Generate 361Zip brand icons (PNG + ICO) using Pillow.

Design: rounded squircle with a fresh emerald green gradient, a bold white "361"
wordmark and a golden-tipped zipper running underneath, echoing classic
archive tools while staying clean and modern.
"""
import os
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

SIZE = 1024
SS = 2
W = SIZE * SS


def px(v: float) -> int:
    return int(round(v * SS))


def find_font() -> str:
    candidates = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
        "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf",
        "/usr/share/fonts/truetype/freefont/FreeSansBold.ttf",
        "C:/Windows/Fonts/arialbd.ttf",
        "C:/Windows/Fonts/segoeuib.ttf",
        "C:/Windows/Fonts/impact.ttf",
        "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
        "/Library/Fonts/Arial Bold.ttf",
    ]
    for path in candidates:
        if os.path.exists(path):
            return path
    raise SystemExit("No bold sans-serif font found for icon generation")


def gradient_image(size: int, top_left, top_right, bottom_left, bottom_right) -> Image.Image:
    small = 96
    g = Image.new("RGB", (small, small))
    pix = g.load()
    for y in range(small):
        ty = y / (small - 1)
        left = tuple(int(top_left[i] * (1 - ty) + bottom_left[i] * ty) for i in range(3))
        right = tuple(int(top_right[i] * (1 - ty) + bottom_right[i] * ty) for i in range(3))
        for x in range(small):
            tx = x / (small - 1)
            pix[x, y] = tuple(int(left[i] * (1 - tx) + right[i] * tx) for i in range(3))
    return g.resize((size, size), Image.Resampling.BICUBIC)


def rounded_mask(size: int, radius: int, inset: int = 0) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle((inset, inset, size - 1 - inset, size - 1 - inset), radius=radius, fill=255)
    return mask


def build_icon() -> Image.Image:
    # Base gradient: fresh mint green to deep emerald.
    base = gradient_image(
        W,
        (72, 219, 148), (24, 184, 120),
        (12, 152, 101), (5, 92, 68)
    ).convert("RGBA")

    # Soft glossy highlight at the top-left and a subtle vignette at bottom.
    gloss = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gloss)
    gd.ellipse((-px(320), -px(560), px(860), px(320)), fill=(255, 255, 255, 46))
    gd.ellipse((px(120), px(760), px(1180), px(1320)), fill=(0, 48, 32, 42))
    gloss = gloss.filter(ImageFilter.GaussianBlur(px(26)))
    base = Image.alpha_composite(base, gloss)

    # Diagonal light ribbon for a polished feel.
    ribbon = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    rd = ImageDraw.Draw(ribbon)
    rd.polygon(
        [(px(560), 0), (px(780), 0), (px(300), W), (px(80), W)],
        fill=(255, 255, 255, 16),
    )
    ribbon = ribbon.filter(ImageFilter.GaussianBlur(px(4)))
    base = Image.alpha_composite(base, ribbon)

    # Inner border ring.
    ring = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    rg = ImageDraw.Draw(ring)
    rg.rounded_rectangle(
        (px(10), px(10), W - px(10), W - px(10)),
        radius=px(232), outline=(255, 255, 255, 70), width=px(8),
    )
    base = Image.alpha_composite(base, ring)

    # "361" wordmark.
    font_path = find_font()
    font = ImageFont.truetype(font_path, px(392))
    text_layer = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    td = ImageDraw.Draw(text_layer)
    gap = -px(8)
    widths = [td.textlength(ch, font=font) for ch in "361"]
    total = sum(widths) + gap * 2
    cx = (W - total) / 2
    centers = []
    for ch, w in zip("361", widths):
        centers.append((cx + w / 2, ch))
        cx += w + gap

    # Drop shadow first, then crisp white text.
    shadow = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    for x, ch in centers:
        sd.text((x, px(410) + px(18)), ch, font=font, fill=(2, 56, 38, 120), anchor="mm")
    shadow = shadow.filter(ImageFilter.GaussianBlur(px(10)))
    text_layer = Image.alpha_composite(text_layer, shadow)
    td = ImageDraw.Draw(text_layer)
    for x, ch in centers:
        td.text((x, px(410)), ch, font=font, fill=(255, 255, 255, 255), anchor="mm")
    base = Image.alpha_composite(base, text_layer)

    # Zipper band under the wordmark.
    zy = 748
    band_h = 112
    x1, x2 = 168, 856
    # Band shadow + recessed groove.
    shadow2 = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    s2d = ImageDraw.Draw(shadow2)
    s2d.rounded_rectangle(
        (px(x1), px(zy - band_h / 2 + 12), px(x2), px(zy + band_h / 2 + 12)),
        radius=px(band_h / 2), fill=(2, 48, 32, 95),
    )
    shadow2 = shadow2.filter(ImageFilter.GaussianBlur(px(14)))
    base = Image.alpha_composite(base, shadow2)

    zip_layer = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    zd = ImageDraw.Draw(zip_layer)
    zd.rounded_rectangle(
        (px(x1), px(zy - band_h / 2), px(x2), px(zy + band_h / 2)),
        radius=px(band_h / 2), fill=(4, 68, 46, 152),
    )
    # Subtle inner top highlight on the groove.
    zd.rounded_rectangle(
        (px(x1 + 10), px(zy - band_h / 2 + 8), px(x2 - 10), px(zy - band_h / 2 + 26)),
        radius=px(10), fill=(255, 255, 255, 28),
    )

    # Zipper teeth.
    n_teeth = 13
    left = x1 + 48
    right = x2 - 48
    step = (right - left) / (n_teeth - 1)
    for i in range(n_teeth):
        cx = left + i * step
        tw, th = 34, 64
        fill = (255, 255, 255, 245) if i % 2 == 0 else (224, 252, 236, 240)
        zd.rounded_rectangle(
            (px(cx - tw / 2), px(zy - th / 2), px(cx + tw / 2), px(zy + th / 2)),
            radius=px(11), fill=fill,
        )

    # Golden zipper pull at the right side.
    pull_x1, pull_x2 = 706, 812
    pull_y1, pull_y2 = 660, 902
    pull_shadow = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    psd = ImageDraw.Draw(pull_shadow)
    psd.rounded_rectangle(
        (px(pull_x1 + 6), px(pull_y1 + 16), px(pull_x2 + 6), px(pull_y2 + 16)),
        radius=px(46), fill=(2, 48, 32, 120),
    )
    pull_shadow = pull_shadow.filter(ImageFilter.GaussianBlur(px(12)))
    zip_layer = Image.alpha_composite(zip_layer, pull_shadow)
    zd = ImageDraw.Draw(zip_layer)
    zd.rounded_rectangle(
        (px(pull_x1), px(pull_y1), px(pull_x2), px(pull_y2)),
        radius=px(46), fill=(255, 190, 46, 255),
    )
    # Glossy top on pull.
    zd.rounded_rectangle(
        (px(pull_x1 + 10), px(pull_y1 + 8), px(pull_x2 - 10), px(pull_y1 + 64)),
        radius=px(28), fill=(255, 228, 138, 210),
    )
    # Slot and ring hole.
    zd.rounded_rectangle(
        (px(pull_x1 + 28), px(pull_y1 + 26), px(pull_x2 - 28), px(pull_y2 - 26)),
        radius=px(24), fill=(255, 249, 230, 255),
    )
    zd.rounded_rectangle(
        (px(pull_x1 + 36), px(pull_y1 + 48), px(pull_x2 - 36), px(pull_y1 + 112)),
        radius=px(18), fill=(255, 190, 46, 255),
    )
    hole_cx = (pull_x1 + pull_x2) / 2
    zd.ellipse(
        (px(hole_cx - 23), px(pull_y2 - 106), px(hole_cx + 23), px(pull_y2 - 60)),
        fill=(255, 255, 255, 255),
    )
    base = Image.alpha_composite(base, zip_layer)

    # Apply squircle mask and downsample.
    mask = rounded_mask(W, px(238), inset=px(2))
    result = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    result.paste(base, (0, 0), mask)
    return result.resize((SIZE, SIZE), Image.Resampling.LANCZOS)


def main() -> None:
    out_dir = sys.argv[1] if len(sys.argv) > 1 else "build/icons"
    os.makedirs(out_dir, exist_ok=True)
    icon = build_icon()
    icon.save(os.path.join(out_dir, "icon-1024.png"))
    icon.resize((512, 512), Image.Resampling.LANCZOS).save(os.path.join(out_dir, "icon.png"))
    icon.resize((256, 256), Image.Resampling.LANCZOS).save(os.path.join(out_dir, "icon-256.png"))
    ico_sizes = [(256, 256), (128, 128), (64, 64), (48, 48), (32, 32), (24, 24), (16, 16)]
    icon.save(os.path.join(out_dir, "icon.ico"), format="ICO", sizes=ico_sizes)
    print("Icons generated in", out_dir)


if __name__ == "__main__":
    main()