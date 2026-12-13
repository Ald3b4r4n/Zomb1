"""Gera o ícone do Zomb1 em todos os formatos usados pelo app.

Uso: python art/generate_icon.py   (requer Pillow)

Desenho original: uma serra circular de aço com cubo verde tóxico, uma caveira
no centro com olhos acesos e sangue escorrendo, sobre fundo grafite com brilho
verde. É o mesmo emblema que a interface desenha (ui/Components.kt).

Saídas:
  art/zomb1-1024.png, art/zomb1.png (512), docs/icone.png
  app/src/main/res/mipmap-*/ic_launcher.png, ic_launcher_round.png, ic_launcher_foreground.png
  app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml, ic_launcher_round.xml
  app/src/main/res/drawable/zomb1_icon_bg.png, zomb1_icon_mono.png, icon_notification.png
"""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "art"
RES = ROOT / "app" / "src" / "main" / "res"
DOCS = ROOT / "docs"

TOXIC = (155, 225, 93)
TOXIC_LIGHT = (200, 245, 155)
TOXIC_DARK = (79, 138, 43)
BLOOD = (229, 56, 59)
BONE = (237, 233, 223)
INK = (12, 12, 15)
COAL = (24, 26, 31)
STEEL_LIGHT = (221, 227, 232)
STEEL = (125, 136, 146)
STEEL_DARK = (43, 48, 54)
SS = 4  # supersampling


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def radial(size, inner, outer, center=None, radius=None):
    w, h = size
    cx, cy = center or (w / 2, h / 2)
    r = radius or max(w, h) / 2
    img = Image.new("RGBA", size)
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = min(1.0, math.hypot(x - cx, y - cy) / r)
            px[x, y] = lerp(inner, outer, t)
    return img


def background(n: int) -> Image.Image:
    """Grafite com brilho verde no centro e vinheta."""
    small = 128
    bg = radial((small, small), (38, 52, 30, 255), (*INK, 255), radius=small * 0.72)
    return bg.resize((n, n), Image.BICUBIC)


def emblem(n: int, scale: float = 1.0, mono: bool = False) -> Image.Image:
    """Serra + caveira em RGBA transparente, ocupando [scale] do quadro."""
    N = n * SS
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = N / 2
    s = N * scale

    def col(rgb, a=255):
        return (255, 255, 255, a) if mono else (*rgb, a)

    # brilho verde
    if not mono:
        glow = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        gd = ImageDraw.Draw(glow)
        gd.ellipse([c - s * 0.5, c - s * 0.5, c + s * 0.5, c + s * 0.5], fill=(*TOXIC, 110))
        glow = glow.filter(ImageFilter.GaussianBlur(N * 0.05))
        img.alpha_composite(glow)

    # lâmina dentada
    teeth, outer, inner = 18, s * 0.46, s * 0.385
    pts = []
    for i in range(teeth):
        a0 = 2 * math.pi * i / teeth - math.pi / 2
        a1 = 2 * math.pi * (i + 0.62) / teeth - math.pi / 2
        a2 = 2 * math.pi * (i + 1) / teeth - math.pi / 2
        pts += [(c + inner * math.cos(a0), c + inner * math.sin(a0)),
                (c + outer * math.cos(a1), c + outer * math.sin(a1)),
                (c + inner * 1.02 * math.cos(a2), c + inner * 1.02 * math.sin(a2))]
    if mono:
        d.polygon(pts, fill=col(None))
    else:
        # aço com gradiente diagonal
        # aço escovado: gradiente diagonal contínuo com reflexos
        stops = [STEEL_LIGHT, STEEL, (205, 212, 218), (150, 160, 168), (94, 104, 112)]
        g = 256
        small = Image.new("RGBA", (g, g))
        spx = small.load()
        for y in range(g):
            for x in range(g):
                t = (x + y) / (2 * (g - 1)) * (len(stops) - 1)
                k = min(int(t), len(stops) - 2)
                spx[x, y] = (*lerp(stops[k], stops[k + 1], t - k), 255)
        steel = small.resize((N, N), Image.BICUBIC)
        mask = Image.new("L", (N, N), 0)
        ImageDraw.Draw(mask).polygon(pts, fill=255)
        img.paste(steel, (0, 0), mask)
        d.polygon(pts, outline=col(STEEL_DARK), width=max(1, int(s * 0.012)))
    # furos
    for i in range(6):
        a = 2 * math.pi * i / 6 + math.pi / 6
        x, y, r = c + s * 0.33 * math.cos(a), c + s * 0.33 * math.sin(a), s * 0.022
        d.ellipse([x - r, y - r, x + r, y + r], fill=(0, 0, 0, 0) if mono else col(STEEL_DARK))

    # cubo verde
    r = s * 0.27
    if mono:
        d.ellipse([c - r, c - r, c + r, c + r], fill=(0, 0, 0, 0))
    else:
        hub = radial((int(2 * r) + 2, int(2 * r) + 2), (*TOXIC_LIGHT, 255), (*TOXIC_DARK, 255), radius=r)
        m = Image.new("L", hub.size, 0)
        ImageDraw.Draw(m).ellipse([0, 0, hub.size[0] - 1, hub.size[1] - 1], fill=255)
        img.paste(hub, (int(c - r), int(c - r)), m)
        d.ellipse([c - r, c - r, c + r, c + r], outline=col((22, 36, 12)), width=max(1, int(s * 0.014)))

    # caveira
    skx, sky = c, c - s * 0.02
    bone = col(BONE)
    hole = (0, 0, 0, 0) if mono else col((16, 16, 16))
    r = s * 0.145
    d.ellipse([skx - r, sky - r, skx + r, sky + r], fill=bone)
    d.rounded_rectangle([skx - s * 0.09, sky + s * 0.05, skx + s * 0.09, sky + s * 0.17], radius=s * 0.03, fill=bone)
    for dx in (-0.055, 0.055):
        ex, ey, er = skx + s * dx, sky + s * 0.01, s * 0.042
        d.ellipse([ex - er, ey - er, ex + er, ey + er], fill=hole)
        if not mono:
            gr = s * 0.014
            d.ellipse([ex - gr, ey + s * 0.002 - gr, ex + gr, ey + s * 0.002 + gr], fill=col(TOXIC))
    d.polygon([(skx, sky + s * 0.05), (skx - s * 0.02, sky + s * 0.085), (skx + s * 0.02, sky + s * 0.085)], fill=hole)
    for i in range(-2, 3):
        x = skx + i * s * 0.03
        d.line([(x, sky + s * 0.115), (x, sky + s * 0.16)], fill=hole, width=max(1, int(s * 0.008)))

    # sangue
    if not mono:
        blood = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        bd = ImageDraw.Draw(blood)
        dark = (150, 18, 24, 255)
        # faixa de sangue sobre os dentes, do lado direito para baixo
        rr = s * 0.405
        bd.arc([c - rr, c - rr, c + rr, c + rr], start=-5, end=80, fill=dark, width=int(s * 0.05))
        bd.arc([c - rr, c - rr, c + rr, c + rr], start=5, end=60, fill=(*BLOOD, 255), width=int(s * 0.022))
        # escorridos: saem da faixa e descem, afinando, com gota na ponta
        for ang, ln in ((20, 0.16), (42, 0.22), (64, 0.12)):
            a = math.radians(ang)
            x, y = c + rr * math.cos(a), c + rr * math.sin(a)
            w0, w1 = s * 0.02, s * 0.007
            bd.polygon([(x - w0, y), (x + w0, y), (x + w1, y + s * ln), (x - w1, y + s * ln)], fill=dark)
            r_ = s * 0.018
            bd.ellipse([x - r_, y + s * ln - r_ * 0.3, x + r_, y + s * ln + r_ * 1.7], fill=dark)
        # respingos
        for ox, oy, r_ in ((0.43, 0.02, 0.012), (0.36, 0.30, 0.01), (0.25, 0.43, 0.009), (0.46, 0.14, 0.008)):
            x, y = c + s * ox, c + s * oy
            bd.ellipse([x - s * r_, y - s * r_, x + s * r_, y + s * r_], fill=dark)
        img.alpha_composite(blood)

    return img.resize((n, n), Image.LANCZOS)


def legacy(n: int, round_: bool) -> Image.Image:
    """Ícone completo (fundo + emblema) para launchers sem ícone adaptativo."""
    base = background(n)
    base.alpha_composite(emblem(n, 0.86))
    mask = Image.new("L", (n * SS, n * SS), 0)
    md = ImageDraw.Draw(mask)
    if round_:
        md.ellipse([0, 0, n * SS - 1, n * SS - 1], fill=255)
    else:
        md.rounded_rectangle([0, 0, n * SS - 1, n * SS - 1], radius=n * SS * 0.22, fill=255)
    mask = mask.resize((n, n), Image.LANCZOS)
    out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    out.paste(base, (0, 0), mask)
    return out


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}


def main():
    ART.mkdir(exist_ok=True)
    DOCS.mkdir(exist_ok=True)
    full = legacy(1024, False)
    full.save(ART / "zomb1-1024.png")
    full.resize((512, 512), Image.LANCZOS).save(ART / "zomb1.png")
    full.resize((512, 512), Image.LANCZOS).save(DOCS / "icone.png")

    for name, k in DENSITIES.items():
        d = RES / f"mipmap-{name}"
        d.mkdir(parents=True, exist_ok=True)
        legacy(int(48 * k), False).save(d / "ic_launcher.png")
        legacy(int(48 * k), True).save(d / "ic_launcher_round.png")
        # camada da frente do ícone adaptativo: 108dp, área segura de 66dp no centro
        emblem(int(108 * k), 0.58).save(d / "ic_launcher_foreground.png")

    dr = RES / "drawable"
    dr.mkdir(parents=True, exist_ok=True)
    background(432).save(dr / "zomb1_icon_bg.png")
    emblem(432, 0.58, mono=True).save(dr / "zomb1_icon_mono.png")
    emblem(96, 0.98, mono=True).save(dr / "icon_notification.png")

    any_dir = RES / "mipmap-anydpi-v26"
    any_dir.mkdir(parents=True, exist_ok=True)
    xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/zomb1_icon_bg"/>
    <foreground android:drawable="@mipmap/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/zomb1_icon_mono"/>
</adaptive-icon>
"""
    (any_dir / "ic_launcher.xml").write_text(xml, encoding="utf-8")
    (any_dir / "ic_launcher_round.xml").write_text(xml, encoding="utf-8")
    print("Ícones gerados.")


if __name__ == "__main__":
    main()
