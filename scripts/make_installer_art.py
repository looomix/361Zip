#!/usr/bin/env python3
"""Generate modern Inno Setup wizard bitmaps without binary assets.

Outputs Windows BMP files accepted by Inno Setup 6. The visual language matches
the app: emerald/mint gradient, thin geometric lines and the 361Zip logo mark.
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


def font(size: int, bold: bool = False):
    candidates = [
        "C:/Windows/Fonts/msyhbd.ttc" if bold else "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/segoeui.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    ]
    for path in candidates:
        try:
            return ImageFont.truetype(path, size)
        except Exception:
            pass
    return ImageFont.load_default()


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def vertical_gradient(size, top, bottom):
    w, h = size
    img = Image.new("RGB", size, top)
    px = img.load()
    for y in range(h):
        color = lerp(top, bottom, y / max(1, h - 1))
        for x in range(w):
            px[x, y] = color
    return img


def draw_brand_mark(draw: ImageDraw.ImageDraw, cx: int, cy: int, r: int):
    # Rounded archive tile with a simple zipper/line motif.
    draw.rounded_rectangle((cx-r, cy-r, cx+r, cy+r), radius=int(r*0.28), fill=(255, 255, 255, 42))
    draw.rounded_rectangle((cx-int(r*0.72), cy-int(r*0.72), cx+int(r*0.72), cy+int(r*0.72)),
                          radius=int(r*0.20), fill=(255, 255, 255))
    green = (13, 148, 96)
    mint = (110, 231, 165)
    draw.rounded_rectangle((cx-int(r*0.34), cy-int(r*0.42), cx+int(r*0.34), cy+int(r*0.42)),
                          radius=int(r*0.10), fill=green)
    for i, y in enumerate(range(cy-int(r*0.25), cy+int(r*0.28), int(r*0.18))):
        x0 = cx - int(r*0.12) if i % 2 == 0 else cx - int(r*0.02)
        draw.rounded_rectangle((x0, y, x0+int(r*0.24), y+int(r*0.08)), radius=3, fill=mint)


def make_large(out: Path):
    w, h = 328, 628  # 2x for crisp high-DPI; Inno scales it.
    img = vertical_gradient((w, h), (10, 108, 76), (4, 38, 27)).convert("RGBA")
    overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)

    # Thin flowing lines.
    for i, alpha in enumerate((26, 18, 12)):
        offset = i * 46
        d.line([(-40, 150+offset), (110, 70+offset), (230, 150+offset), (380, 72+offset)],
               fill=(150, 245, 195, alpha), width=3)
    d.ellipse((190, -90, 410, 130), fill=(90, 230, 165, 34))
    d.ellipse((-120, 430, 130, 680), fill=(60, 200, 145, 28))
    img = Image.alpha_composite(img, overlay)
    d = ImageDraw.Draw(img)

    draw_brand_mark(d, w//2, 210, 58)
    title_f = font(44, True)
    sub_f = font(22)
    small_f = font(17)
    d.text((w//2, 310), "361Zip", anchor="mm", font=title_f, fill=(255, 255, 255))
    d.text((w//2, 354), "极速 · 安全 · 纯净", anchor="mm", font=sub_f, fill=(214, 250, 232))
    d.line((74, 392, w-74, 392), fill=(255, 255, 255, 55), width=2)
    d.text((w//2, 430), "开源本地压缩工具", anchor="mm", font=small_f, fill=(184, 236, 211))
    d.text((w//2, 459), "无广告 · 无账号 · 无追踪", anchor="mm", font=small_f, fill=(184, 236, 211))
    img.convert("RGB").save(out, format="BMP")


def make_small(out: Path):
    size = 110
    img = vertical_gradient((size, size), (52, 211, 153), (8, 130, 88)).convert("RGB")
    d = ImageDraw.Draw(img)
    draw_brand_mark(d, size//2, size//2, 34)
    img.save(out, format="BMP")


def main():
    out_dir = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parents[1] / "installer" / "assets"
    out_dir.mkdir(parents=True, exist_ok=True)
    make_large(out_dir / "wizard-large.bmp")
    make_small(out_dir / "wizard-small.bmp")
    print(f"Installer artwork generated in {out_dir}")


if __name__ == "__main__":
    main()
