"""Generates app/src/main/java/com/example/liftassistant/ui/theme/PaletteSchemes.kt.

Each palette is a set of colors from Figma's "color combinations" article
(https://www.figma.com/resource-library/color-combinations/). The palette colors anchor the
key roles the way the hand-made "Gilded Eve" scheme does (dark: darkest color for surfaces,
a mid-dark color for cards, the accent for primary, the lightest for text; light: a dark
palette color for primary and the accent for primary containers). Every other role is a tone
of a palette color's hue (Material HCT tonal palettes), so contrast follows Material's
guidance in both modes.

Run from the repository root:
    pip install materialyoucolor
    python tools/palettes/generate_palettes.py
"""
import os
from materialyoucolor.hct import Hct
from materialyoucolor.palettes.tonal_palette import TonalPalette

OUT = "app/src/main/java/com/example/liftassistant/ui/theme/PaletteSchemes.kt"


def argb(hex_str):
    return 0xFF000000 | int(hex_str.lstrip("#"), 16)


def hct(hex_str):
    return Hct.from_int(argb(hex_str))


def tone(hex_str, t, chroma=None, max_chroma=None):
    h = hct(hex_str)
    c = h.chroma if chroma is None else chroma
    if max_chroma is not None:
        c = min(c, max_chroma)
    return TonalPalette.from_hue_and_chroma(h.hue, c).tone(t)


def luminance(c):
    def ch(v):
        v /= 255
        return v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4
    r, g, b = (c >> 16) & 255, (c >> 8) & 255, c & 255
    return 0.2126 * ch(r) + 0.7152 * ch(g) + 0.0722 * ch(b)


def contrast(a, b):
    la, lb = sorted([luminance(a), luminance(b)], reverse=True)
    return (la + 0.05) / (lb + 0.05)


def on_color(c, hue_src):
    """Tone 10 of the hue or white, whichever reads better on c."""
    dark = tone(hue_src, 10)
    return dark if contrast(c, dark) >= contrast(c, 0xFFFFFFFF) else 0xFFFFFFFF


# name: (Kotlin prefix, swatches as Figma lists them, roles)
# roles: bg = darkest/neutral source, card = dark-mode card anchor, accent = dark primary,
# text = light anchor, light_primary = dark palette color used as light-mode primary,
# light_container = light-mode primary container, secondary / tertiary = hue sources.
PALETTES = [
    ("BlueEclipse", ["#272757", "#8686AC", "#505081", "#0F0E47"],
     dict(bg="#0F0E47", card="#272757", accent="#8686AC", text=None,
          light_primary="#272757", light_container="#8686AC", secondary="#505081", tertiary="#8686AC")),
    ("OceanTide", ["#00D1D1", "#4052D6", "#00ADAD", "#005C5C"],
     dict(bg="#005C5C", card=None, accent="#00D1D1", text=None,
          light_primary="#005C5C", light_container="#00D1D1", secondary="#00ADAD", tertiary="#4052D6")),
    ("EmeraldOdyssey", ["#00674F", "#73E6CB", "#3EBB9E", "#0A3C30"],
     dict(bg="#0A3C30", card="#0A3C30", accent="#3EBB9E", text=None,
          light_primary="#00674F", light_container="#73E6CB", secondary="#00674F", tertiary="#73E6CB")),
    ("LushForest", ["#2E6F40", "#CFFFDC", "#68BA7F", "#253D2C"],
     dict(bg="#253D2C", card="#253D2C", accent="#68BA7F", text="#CFFFDC",
          light_primary="#2E6F40", light_container="#68BA7F", secondary="#2E6F40", tertiary="#CFFFDC")),
    ("ChocolateTruffle", ["#713600", "#C05800", "#FDFBD4", "#38240D"],
     dict(bg="#38240D", card="#38240D", accent="#C05800", text="#FDFBD4",
          light_primary="#713600", light_container="#C05800", secondary="#713600", tertiary="#FDFBD4")),
    ("NeonNoir", ["#000000", "#2CFF05", "#BF00FF", "#2D2D2D"],
     dict(bg="#000000", card="#2D2D2D", accent="#2CFF05", text=None,
          light_primary=None, light_container="#2CFF05", secondary="#2D2D2D", tertiary="#BF00FF")),
]


def dark_scheme(r):
    bg_h = hct(r["bg"])
    neutral_chroma = min(bg_h.chroma, 20)
    if bg_h.tone <= 10:
        bg_tone, background = bg_h.tone, argb(r["bg"])
    else:
        bg_tone = 6
        background = tone(r["bg"], 6, max_chroma=20)

    def n(t, c=neutral_chroma):
        return tone(r["bg"], max(0, t), chroma=c)

    card = r["card"]
    highest = argb(card) if card and 14 <= hct(card).tone <= 26 and argb(card) != background \
        else n(bg_tone + 12)
    highest_tone = Hct.from_int(highest).tone
    acc = hct(r["accent"])
    primary = argb(r["accent"]) if acc.tone >= 60 else tone(r["accent"], 75)
    text = argb(r["text"]) if r["text"] and hct(r["text"]).tone >= 88 else n(93, min(neutral_chroma, 10))
    on_primary = tone(r["accent"], 10)
    s, t = r["secondary"], r["tertiary"]
    return dict(
        primary=primary, onPrimary=on_primary,
        primaryContainer=primary, onPrimaryContainer=on_primary,
        inversePrimary=tone(r["accent"], 40),
        secondary=tone(s, 80, max_chroma=40), onSecondary=tone(s, 20, max_chroma=40),
        secondaryContainer=tone(s, 30, max_chroma=40), onSecondaryContainer=tone(s, 90, max_chroma=40),
        tertiary=tone(t, 80), onTertiary=tone(t, 20),
        tertiaryContainer=tone(t, 30), onTertiaryContainer=tone(t, 90),
        background=background, onBackground=text,
        surface=background, onSurface=text,
        surfaceVariant=highest, onSurfaceVariant=n(80, min(neutral_chroma, 8)),
        surfaceTint=primary,
        inverseSurface=text, inverseOnSurface=highest,
        error=0xFFFFB4AB, onError=0xFF690005, errorContainer=0xFF93000A, onErrorContainer=0xFFFFDAD6,
        outline=n(50, min(neutral_chroma, 10)), outlineVariant=n(bg_tone + 20, min(neutral_chroma, 12)),
        scrim=0xFF000000,
        surfaceBright=n(highest_tone + 6),
        surfaceDim=background,
        surfaceContainerLowest=n(bg_tone - 3),
        surfaceContainerLow=n(bg_tone + 2),
        surfaceContainer=n(bg_tone + 4),
        surfaceContainerHigh=n(bg_tone + 7),
        surfaceContainerHighest=highest,
    )


def light_scheme(r):
    # Light surfaces take the hue of the palette's light color when it has one (cream for
    # Chocolate truffle, like Gilded Eve), otherwise of its dark color.
    src = r["text"] or r["bg"]
    src_chroma = hct(src).chroma

    def n(t, c):
        return tone(src, t, chroma=min(src_chroma, c))

    ink = tone(r["bg"], 10, max_chroma=24)
    lp = r["light_primary"]
    primary = argb(lp) if lp and contrast(argb(lp), n(99, 4)) >= 4.5 else tone(r["accent"], 40)
    container = argb(r["light_container"])
    s, t = r["secondary"], r["tertiary"]
    return dict(
        primary=primary, onPrimary=0xFFFFFFFF,
        primaryContainer=container, onPrimaryContainer=on_color(container, r["light_container"]),
        inversePrimary=tone(r["accent"], 80),
        secondary=tone(s, 40, max_chroma=40), onSecondary=0xFFFFFFFF,
        secondaryContainer=tone(s, 90, max_chroma=40), onSecondaryContainer=tone(s, 10, max_chroma=40),
        tertiary=tone(t, 40), onTertiary=0xFFFFFFFF,
        tertiaryContainer=tone(t, 90), onTertiaryContainer=tone(t, 10),
        background=n(99, 4), onBackground=ink,
        surface=n(99, 4), onSurface=ink,
        surfaceVariant=n(90, 14), onSurfaceVariant=tone(r["bg"], 30, max_chroma=10),
        surfaceTint=primary,
        inverseSurface=tone(r["bg"], 20, max_chroma=24), inverseOnSurface=n(95, 10),
        error=0xFFBA1A1A, onError=0xFFFFFFFF, errorContainer=0xFFFFDAD6, onErrorContainer=0xFF410002,
        outline=tone(r["bg"], 50, max_chroma=10), outlineVariant=n(82, 12),
        scrim=0xFF000000,
        surfaceBright=n(99, 4),
        surfaceDim=n(87, 12),
        surfaceContainerLowest=0xFFFFFFFF,
        surfaceContainerLow=n(97, 8),
        surfaceContainer=n(95, 10),
        surfaceContainerHigh=n(93, 12),
        surfaceContainerHighest=n(90, 14),
    )


def kt(c):
    return "Color(0x%08X)" % (c & 0xFFFFFFFF)


def check(name, mode, s):
    pairs = [("primary", "onPrimary"), ("primaryContainer", "onPrimaryContainer"),
             ("surface", "onSurface"), ("surfaceContainerHighest", "onSurface"),
             ("surface", "primary"), ("surfaceContainerHighest", "onSurfaceVariant"),
             ("secondaryContainer", "onSecondaryContainer"), ("tertiaryContainer", "onTertiaryContainer"),
             ("surface", "onSurfaceVariant")]
    for a, b in pairs:
        cr = contrast(s[a], s[b])
        if cr < 4.5:
            print(f"  low contrast {name} {mode}: {a}/{b} = {cr:.2f}")


def main():
    lines = [
        "package com.example.liftassistant.ui.theme",
        "",
        "import androidx.compose.material3.darkColorScheme",
        "import androidx.compose.material3.lightColorScheme",
        "import androidx.compose.ui.graphics.Color",
        "",
        "// Generated by tools/palettes/generate_palettes.py. Edit the script, not this file.",
        "",
    ]
    for name, swatches, roles in PALETTES:
        lines.append("internal val %sSwatches = listOf(%s)" % (name, ", ".join(kt(argb(c)) for c in swatches)))
        lines.append("")
        for mode, fn, builder in (("Dark", dark_scheme, "darkColorScheme"), ("Light", light_scheme, "lightColorScheme")):
            s = fn(roles)
            check(name, mode, s)
            lines.append("internal val %s%sColors = %s(" % (name, mode, builder))
            lines += ["    %s = %s," % (k, kt(v)) for k, v in s.items()]
            lines.append(")")
            lines.append("")
    with open(OUT, "w") as f:
        f.write("\n".join(lines))
    print("wrote", OUT)


if __name__ == "__main__":
    main()
