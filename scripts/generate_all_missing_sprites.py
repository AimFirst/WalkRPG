#!/usr/bin/env python3
"""
Full-catalog sprite audit and universal pixel-art sprite strip generator for Kinhearth.

Audits every HasSprite / SpriteSpec catalog in `composeApp/src/commonMain/kotlin`
and generates crisp, transparent-background horizontal PNG sprite strips in
`composeApp/src/commonMain/composeResources/drawable/` for every missing resourceKey:

  - All 14 Pet Species x 4 Stages (egg, adolescent, teen, adult) -> 56 strips (128x32)
  - All 5 Tribe Village Buildings x 3 Visual Tiers (outpost, guildhall, citadel) -> 15 strips (192x48)
  - All 4 Homestead Furnishings -> 4 strips (64x32)
  - All 12 Materials, Treats, Potions & Stamina Meals -> 12 strips (48x24)
  - All 2 Missing Resource Nodes -> 2 strips (64x32)
  - All 6 Missing Biome Monsters -> 6 strips (128x32)
  - All 7 Achievements + 10 Daily Challenges/Chest + 10 Onboarding Quests -> 27 strips (32x32)

Uses Pillow (PIL.Image) when available and falls back to a pure-Python 32-bit
RGBA PNG encoder so it runs cleanly in any Python 3 environment.
"""

from __future__ import annotations

import math
import re
import struct
import zlib
from pathlib import Path
from typing import Callable, Dict, List, Sequence, Set, Tuple

try:
    from PIL import Image as PilImage  # type: ignore

    HAS_PILLOW = True
except ImportError:
    PilImage = None
    HAS_PILLOW = False

RGBA = Tuple[int, int, int, int]
TRANSPARENT: RGBA = (0, 0, 0, 0)
OUTLINE: RGBA = (18, 23, 29, 255)  # #12171D


def hex_rgba(hex_str: str, alpha: int = 255) -> RGBA:
    s = hex_str.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), alpha)


def shade(c: RGBA, factor: float) -> RGBA:
    if c[3] == 0:
        return TRANSPARENT
    return (
        max(0, min(255, int(round(c[0] * factor)))),
        max(0, min(255, int(round(c[1] * factor)))),
        max(0, min(255, int(round(c[2] * factor)))),
        c[3],
    )


class PixelCanvas:
    """Lightweight 2D RGBA pixel buffer for crisp pixel-art sprite frames."""

    def __init__(self, width: int, height: int) -> None:
        self.width = width
        self.height = height
        self.data = bytearray(width * height * 4)

    def copy(self) -> "PixelCanvas":
        clone = PixelCanvas(self.width, self.height)
        clone.data[:] = self.data
        return clone

    def put(self, x: int, y: int, color: RGBA) -> None:
        if 0 <= x < self.width and 0 <= y < self.height and color[3] > 0:
            idx = (y * self.width + x) * 4
            self.data[idx] = color[0]
            self.data[idx + 1] = color[1]
            self.data[idx + 2] = color[2]
            self.data[idx + 3] = color[3]

    def clear(self, x: int, y: int) -> None:
        if 0 <= x < self.width and 0 <= y < self.height:
            idx = (y * self.width + x) * 4
            self.data[idx] = 0
            self.data[idx + 1] = 0
            self.data[idx + 2] = 0
            self.data[idx + 3] = 0

    def get(self, x: int, y: int) -> RGBA:
        if 0 <= x < self.width and 0 <= y < self.height:
            idx = (y * self.width + x) * 4
            return (
                self.data[idx],
                self.data[idx + 1],
                self.data[idx + 2],
                self.data[idx + 3],
            )
        return TRANSPARENT

    def rect(self, x: int, y: int, w: int, h: int, color: RGBA) -> None:
        for py in range(y, y + h):
            for px in range(x, x + w):
                if color[3] == 0:
                    self.clear(px, py)
                else:
                    self.put(px, py, color)

    def oval(self, cx: float, cy: float, rx: float, ry: float, color: RGBA) -> None:
        if rx <= 0 or ry <= 0:
            return
        x0 = int(cx - rx - 1)
        x1 = int(cx + rx + 1)
        y0 = int(cy - ry - 1)
        y1 = int(cy + ry + 1)
        for py in range(y0, y1 + 1):
            for px in range(x0, x1 + 1):
                nx = (px - cx) / rx
                ny = (py - cy) / ry
                if nx * nx + ny * ny <= 1.0:
                    if color[3] == 0:
                        self.clear(px, py)
                    else:
                        self.put(px, py, color)

    def line(self, x0: int, y0: int, x1: int, y1: int, color: RGBA) -> None:
        dx = abs(x1 - x0)
        dy = -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        x, y = x0, y0
        while True:
            self.put(x, y, color)
            if x == x1 and y == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x += sx
            if e2 <= dx:
                err += dx
                y += sy

    def polygon(self, points: Sequence[Tuple[int, int]], color: RGBA) -> None:
        if len(points) < 3:
            return
        min_y = max(0, min(p[1] for p in points))
        max_y = min(self.height - 1, max(p[1] for p in points))
        n = len(points)
        for y in range(min_y, max_y + 1):
            intersections: List[float] = []
            for i in range(n):
                x0, y0 = points[i]
                x1, y1 = points[(i + 1) % n]
                if y0 == y1:
                    continue
                if min(y0, y1) <= y < max(y0, y1):
                    intersections.append(x0 + (y - y0) * (x1 - x0) / (y1 - y0))
            intersections.sort()
            for i in range(0, len(intersections) - 1, 2):
                x_start = int(round(intersections[i]))
                x_end = int(round(intersections[i + 1]))
                for x in range(x_start, x_end + 1):
                    self.put(x, y, color)

    def add_outline(self, outline_color: RGBA = OUTLINE) -> None:
        to_outline: List[Tuple[int, int]] = []
        for y in range(self.height):
            for x in range(self.width):
                if self.get(x, y)[3] > 0:
                    continue
                for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if self.get(nx, ny)[3] > 0:
                        to_outline.append((x, y))
                        break
        for x, y in to_outline:
            self.put(x, y, outline_color)

    def blit(self, frame: "PixelCanvas", dst_x: int, dst_y: int) -> None:
        for y in range(frame.height):
            for x in range(frame.width):
                px = frame.get(x, y)
                if px[3] > 0:
                    self.put(dst_x + x, dst_y + y, px)


def compose_strip(frames: Sequence[PixelCanvas]) -> PixelCanvas:
    if not frames:
        raise ValueError("Strip must have at least one frame")
    fw, fh = frames[0].width, frames[0].height
    strip = PixelCanvas(fw * len(frames), fh)
    for idx, frame in enumerate(frames):
        if frame.width != fw or frame.height != fh:
            raise ValueError("All frames in a strip must share dimensions")
        strip.blit(frame, idx * fw, 0)
    return strip


def save_rgba_png(canvas: PixelCanvas, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    if HAS_PILLOW:
        im = PilImage.frombytes("RGBA", (canvas.width, canvas.height), bytes(canvas.data))
        im.save(path, format="PNG")
        return

    stride = canvas.width * 4
    raw_rows = bytearray()
    for y in range(canvas.height):
        raw_rows.append(0)
        start = y * stride
        raw_rows.extend(canvas.data[start : start + stride])

    compressed = zlib.compress(bytes(raw_rows), level=9)

    def chunk(tag: bytes, payload: bytes) -> bytes:
        crc = zlib.crc32(tag + payload) & 0xFFFFFFFF
        return struct.pack(">I", len(payload)) + tag + payload + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", canvas.width, canvas.height, 8, 6, 0, 0, 0)
    png_bytes = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", compressed)
        + chunk(b"IEND", b"")
    )
    path.write_bytes(png_bytes)


def glint_cross(c: PixelCanvas, x: int, y: int, core: RGBA, wing: RGBA) -> None:
    c.put(x, y, core)
    c.put(x - 1, y, wing)
    c.put(x + 1, y, wing)
    c.put(x, y - 1, wing)
    c.put(x, y + 1, wing)


# ===========================================================================
# 1. PETS (14 Species x 4 Stages = 56 strips, 128x32 = 4 frames of 32x32)
# ===========================================================================

PET_THEMES: Dict[str, Dict[str, RGBA]] = {
    "ember_newt": {
        "dark": hex_rgba("#A32818"),
        "mid": hex_rgba("#E85327"),
        "hi": hex_rgba("#FFA43B"),
        "belly": hex_rgba("#FFE299"),
        "accent": hex_rgba("#FFF5B8"),
        "eye": hex_rgba("#1A1F28"),
        "spark": hex_rgba("#FFD166"),
    },
    "bramble_pup": {
        "dark": hex_rgba("#2B5932"),
        "mid": hex_rgba("#4C964E"),
        "hi": hex_rgba("#7BD16A"),
        "belly": hex_rgba("#D4B483"),
        "accent": hex_rgba("#F26430"),
        "eye": hex_rgba("#1A1F28"),
        "spark": hex_rgba("#A8F07A"),
    },
    "pebble_tortoise": {
        "dark": hex_rgba("#3E4B57"),
        "mid": hex_rgba("#6A7D8C"),
        "hi": hex_rgba("#9FB3C2"),
        "belly": hex_rgba("#B58958"),
        "accent": hex_rgba("#52B788"),
        "eye": hex_rgba("#1A1F28"),
        "spark": hex_rgba("#8CF4FF"),
    },
    "rime_fox": {
        "dark": hex_rgba("#2C5D8A"),
        "mid": hex_rgba("#62A8DB"),
        "hi": hex_rgba("#BCE6FF"),
        "belly": hex_rgba("#F4FAFF"),
        "accent": hex_rgba("#78F0FF"),
        "eye": hex_rgba("#1A2639"),
        "spark": hex_rgba("#E0FAFF"),
    },
    "wisp_owl": {
        "dark": hex_rgba("#3B2D6E"),
        "mid": hex_rgba("#6B52B8"),
        "hi": hex_rgba("#A68BF2"),
        "belly": hex_rgba("#EAE2FF"),
        "accent": hex_rgba("#FFE57F"),
        "eye": hex_rgba("#FFF3B0"),
        "spark": hex_rgba("#D7C4FF"),
    },
    "magma_drake": {
        "dark": hex_rgba("#472622"),
        "mid": hex_rgba("#A8381E"),
        "hi": hex_rgba("#F26B29"),
        "belly": hex_rgba("#FFB73B"),
        "accent": hex_rgba("#FFF29C"),
        "eye": hex_rgba("#FFF7B8"),
        "spark": hex_rgba("#FF9E2C"),
    },
    "cinder_stag": {
        "dark": hex_rgba("#6E3219"),
        "mid": hex_rgba("#BA5A28"),
        "hi": hex_rgba("#E88E45"),
        "belly": hex_rgba("#F2D2A9"),
        "accent": hex_rgba("#FFBD4A"),
        "eye": hex_rgba("#1E1B18"),
        "spark": hex_rgba("#7AE07A"),
    },
    "steam_otter": {
        "dark": hex_rgba("#245266"),
        "mid": hex_rgba("#438AA3"),
        "hi": hex_rgba("#8AD2E3"),
        "belly": hex_rgba("#DCEFF5"),
        "accent": hex_rgba("#FF8C5A"),
        "eye": hex_rgba("#182530"),
        "spark": hex_rgba("#FFFFFF"),
    },
    "starfire_phoenix": {
        "dark": hex_rgba("#8F1D2C"),
        "mid": hex_rgba("#E84A27"),
        "hi": hex_rgba("#FFB732"),
        "belly": hex_rgba("#FFF1A8"),
        "accent": hex_rgba("#C77DFF"),
        "eye": hex_rgba("#FFFBE6"),
        "spark": hex_rgba("#FFE57F"),
    },
    "glacier_bear": {
        "dark": hex_rgba("#2B4861"),
        "mid": hex_rgba("#5A8DB0"),
        "hi": hex_rgba("#AEE3FA"),
        "belly": hex_rgba("#EBF9FF"),
        "accent": hex_rgba("#6BE8FF"),
        "eye": hex_rgba("#162330"),
        "spark": hex_rgba("#D9FAFF"),
    },
    "elderwood_treant": {
        "dark": hex_rgba("#4A2E1B"),
        "mid": hex_rgba("#754B2C"),
        "hi": hex_rgba("#469956"),
        "belly": hex_rgba("#7CE07C"),
        "accent": hex_rgba("#FFD166"),
        "eye": hex_rgba("#FFF099"),
        "spark": hex_rgba("#9EFF8A"),
    },
    "moonlight_moth": {
        "dark": hex_rgba("#2B3D6B"),
        "mid": hex_rgba("#4E6BB5"),
        "hi": hex_rgba("#89B8FF"),
        "belly": hex_rgba("#DCEBFF"),
        "accent": hex_rgba("#7EF5C0"),
        "eye": hex_rgba("#FFF7B2"),
        "spark": hex_rgba("#B8F7FF"),
    },
    "prism_leviathan": {
        "dark": hex_rgba("#2A4B7C"),
        "mid": hex_rgba("#4CA6C9"),
        "hi": hex_rgba("#9BF2EA"),
        "belly": hex_rgba("#E5FAFF"),
        "accent": hex_rgba("#E07BFF"),
        "eye": hex_rgba("#FFF59E"),
        "spark": hex_rgba("#FFB8F6"),
    },
    "sovereign_chimera": {
        "dark": hex_rgba("#61221B"),
        "mid": hex_rgba("#B84624"),
        "hi": hex_rgba("#F2A638"),
        "belly": hex_rgba("#FFE9A6"),
        "accent": hex_rgba("#52CC6E"),
        "eye": hex_rgba("#FFF9C4"),
        "spark": hex_rgba("#FFD166"),
    },
}


def build_pet_egg(species: str) -> PixelCanvas:
    pal = PET_THEMES[species]
    frames: List[PixelCanvas] = []
    # 4-frame wobble + elemental sparkle
    wobbles = [(0, 0), (-1, 0), (0, -1), (1, 0)]
    for f_idx, (dx, dy) in enumerate(wobbles):
        c = PixelCanvas(32, 32)
        cx = 16.0 + dx
        cy = 18.0 + dy
        # Egg shell body
        c.oval(cx, cy + 1.0, 6.8, 8.2, pal["dark"])
        c.oval(cx, cy + 0.5, 5.8, 7.2, pal["mid"])
        c.oval(cx - 1.5, cy - 2.5, 2.8, 3.8, pal["hi"])
        c.put(int(cx - 2), int(cy - 4), pal["belly"])
        # Species-flavored shell pattern
        if species in ("glacier_bear", "pebble_tortoise", "magma_drake"):
            # Crystalline/stone facet band
            c.polygon([(int(cx - 4), int(cy)), (int(cx), int(cy - 3)), (int(cx + 4), int(cy)), (int(cx), int(cy + 3))], pal["accent"])
            c.put(int(cx), int(cy - 1), pal["belly"])
        elif species in ("wisp_owl", "moonlight_moth", "prism_leviathan", "starfire_phoenix"):
            # Celestial rune band
            c.rect(int(cx - 4), int(cy), 8, 2, pal["accent"])
            c.put(int(cx), int(cy - 2), pal["belly"])
            c.put(int(cx), int(cy + 3), pal["belly"])
        else:
            # Organic spots & stripe
            c.rect(int(cx - 3), int(cy - 1), 2, 2, pal["accent"])
            c.rect(int(cx + 2), int(cy + 1), 2, 2, pal["accent"])
            c.rect(int(cx - 1), int(cy + 3), 2, 2, pal["belly"])
        # Subtle nest tuft at bottom
        c.rect(int(cx - 5), 26, 10, 2, shade(pal["dark"], 0.8))
        # Orbiting sparkle
        sx = int(cx + (7 if f_idx % 2 == 0 else -7))
        sy = int(cy - 6 + (f_idx % 3))
        c.put(sx, sy, pal["spark"])
        if f_idx == 2:
            c.put(int(cx + 6), int(cy + 2), pal["accent"])
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def _draw_quadruped_pet(c: PixelCanvas, pal: Dict[str, RGBA], species: str, stage: str, f_idx: int) -> None:
    bob = -1 if f_idx in (1, 2) else 0
    step = 1 if f_idx == 1 else (-1 if f_idx == 3 else 0)
    scale = {"adolescent": 0, "teen": 1, "adult": 2}[stage]

    # Grounded legs at y=28
    leg_h = 4 + (1 if scale >= 2 else 0)
    c.rect(9 + step, 24 + bob // 2, 3, leg_h, pal["dark"])
    c.rect(13 - step, 24 + bob // 2, 3, leg_h, pal["dark"])
    c.rect(18 + step, 24 + bob // 2, 3, leg_h, pal["dark"])
    c.rect(21 - step, 24 + bob // 2, 3, leg_h, pal["dark"])

    # Tail
    tail_dy = -1 if f_idx % 2 == 1 else 0
    if species == "glacier_bear":
        c.rect(7, 19 + bob, 3, 3, pal["hi"])
    elif species == "rime_fox":
        c.oval(7.0, 17.5 + bob + tail_dy, 4.0, 2.8, pal["hi"])
        c.rect(4, 16 + bob + tail_dy, 3, 2, pal["belly"])
    elif species == "cinder_stag":
        c.rect(7, 17 + bob + tail_dy, 3, 3, pal["belly"])
    elif species == "steam_otter":
        c.polygon([(4, 21 + bob + tail_dy), (10, 20 + bob), (10, 23 + bob), (4, 23 + bob + tail_dy)], pal["dark"])
    elif species == "sovereign_chimera":
        c.line(8, 20 + bob, 4, 14 + bob + tail_dy, pal["accent"])
        c.rect(3, 12 + bob + tail_dy, 3, 3, pal["hi"])
    else:
        c.line(8, 21 + bob, 4, 17 + bob + tail_dy, pal["mid"])
        c.rect(3, 15 + bob + tail_dy, 3, 3, pal["accent"])

    # Torso
    bx, by, bw, bh = 9 - scale, 16 + bob - scale, 14 + scale * 2, 9 + scale
    c.oval(16.0, by + bh / 2.0, bw / 2.0 + 1, bh / 2.0 + 1, pal["dark"])
    c.oval(16.0, by + bh / 2.0, bw / 2.0, bh / 2.0, pal["mid"])
    c.oval(16.5, by + bh / 2.0 + 1.5, bw * 0.35, bh * 0.32, pal["belly"])

    # Species-specific body armor / shell / foliage
    if species == "pebble_tortoise":
        c.oval(15.0, by + 2.0, 6.8 + scale, 4.8 + scale, pal["dark"])
        c.oval(15.0, by + 1.5, 5.8 + scale, 4.0 + scale, pal["mid"])
        c.oval(14.0, by + 0.5, 3.2, 2.0, pal["hi"])
        if scale >= 1:
            c.rect(13, by - 2, 4, 2, pal["accent"])
    elif species == "glacier_bear":
        # Heavy frosted ice ridge & granite shoulder plates
        c.oval(15.5, by + 2.5, 7.2 + scale, 5.0 + scale, pal["mid"])
        c.oval(15.5, by + 1.5, 6.0 + scale, 3.5, pal["hi"])
        # Jagged back ice crystals (grow larger teen -> adult)
        c.polygon([(11, by + 1), (13, by - 3 - scale), (15, by + 1)], pal["accent"])
        c.polygon([(15, by + 1), (17, by - 4 - scale), (19, by + 1)], pal["belly"])
        if scale >= 1:
            # Granite/ice shoulder pauldron
            c.rect(18, by + 2, 4 + scale, 3, pal["dark"])
            c.rect(19, by + 2, 3, 2, pal["accent"])
    elif species == "bramble_pup":
        # Mossy leaf ruff
        c.rect(14, by - 1, 6, 3, pal["hi"])
        c.put(15, by - 2, pal["accent"])
        if scale >= 2:
            c.rect(10, by - 2, 4, 3, pal["accent"])
    elif species == "sovereign_chimera":
        # Wing crest + moss mane
        c.polygon([(12, by + 1), (9, by - 5 - scale), (16, by - 1)], pal["accent"])
        c.rect(17, by, 4, 4, pal["hi"])

    # Head (facing right)
    hx = 21 + (1 if scale >= 2 else 0)
    hy = 12 + bob - scale
    hr = 4.5 + scale * 0.7
    c.oval(hx, hy, hr + 0.8, hr, pal["dark"])
    c.oval(hx, hy, hr, hr - 0.6, pal["mid"])
    c.oval(hx - 0.5, hy - 1.2, hr * 0.6, hr * 0.5, pal["hi"])

    # Snout / Ears / Horns / Antlers
    if species == "glacier_bear":
        # Rounded bear ears + pale muzzle + frost crown on teen/adult
        c.rect(int(hx - 4), int(hy - hr - 1), 3, 3, pal["dark"])
        c.put(int(hx - 3), int(hy - hr), pal["hi"])
        c.rect(int(hx + 1), int(hy - hr - 1), 3, 3, pal["dark"])
        c.put(int(hx + 2), int(hy - hr), pal["hi"])
        c.rect(int(hx + 2), int(hy + 1), 4, 3, pal["belly"])
        c.put(int(hx + 5), int(hy + 1), pal["dark"])  # nose
        if scale >= 2:
            c.polygon([(int(hx - 2), int(hy - hr)), (int(hx), int(hy - hr - 4)), (int(hx + 2), int(hy - hr))], pal["accent"])
    elif species == "cinder_stag":
        # Glowing ember antlers
        c.line(int(hx - 1), int(hy - 4), int(hx - 4), int(hy - 9 - scale), pal["dark"])
        c.line(int(hx - 3), int(hy - 7), int(hx - 1), int(hy - 10 - scale), pal["accent"])
        c.line(int(hx + 1), int(hy - 4), int(hx + 4), int(hy - 9 - scale), pal["dark"])
        c.line(int(hx + 3), int(hy - 7), int(hx + 5), int(hy - 10 - scale), pal["accent"])
        c.rect(int(hx + 3), int(hy), 3, 2, pal["belly"])
    elif species in ("rime_fox", "bramble_pup"):
        # Pointed ears + muzzle
        c.polygon([(int(hx - 3), int(hy - 3)), (int(hx - 4), int(hy - 7 - scale)), (int(hx - 1), int(hy - 4))], pal["hi"])
        c.polygon([(int(hx + 1), int(hy - 3)), (int(hx + 2), int(hy - 7 - scale)), (int(hx + 4), int(hy - 3))], pal["hi"])
        c.rect(int(hx + 3), int(hy), 3, 2, pal["belly"])
    elif species == "ember_newt":
        # Flame crest frills
        c.polygon([(int(hx - 2), int(hy - 3)), (int(hx - 5 - scale), int(hy - 7)), (int(hx), int(hy - 5))], pal["accent"])
        c.polygon([(int(hx), int(hy - 4)), (int(hx - 2), int(hy - 8 - scale)), (int(hx + 2), int(hy - 4))], pal["hi"])
    elif species == "sovereign_chimera":
        # Twin golden horns + lion ruff
        c.rect(int(hx - 4), int(hy - 3), 3, 7, pal["hi"])
        c.line(int(hx - 1), int(hy - 4), int(hx - 3), int(hy - 9 - scale), pal["belly"])
        c.line(int(hx + 2), int(hy - 4), int(hx + 4), int(hy - 9 - scale), pal["belly"])
    elif species == "steam_otter":
        # Whiskers + round ears + mist puff
        c.rect(int(hx - 3), int(hy - 5), 2, 2, pal["hi"])
        c.rect(int(hx + 2), int(hy - 5), 2, 2, pal["hi"])
        c.rect(int(hx + 2), int(hy + 1), 3, 2, pal["belly"])

    # Eyes
    c.rect(int(hx + 1), int(hy - 1), 2, 2, pal["eye"])
    c.put(int(hx + 1), int(hy - 1), pal["spark"] if species in ("sovereign_chimera",) else hex_rgba("#FFFFFF"))

    # Stage aura / shimmer particle
    if scale >= 1:
        px = 6 + (f_idx * 6) % 18
        py = 6 + (f_idx * 3) % 6
        c.put(px, py, pal["spark"])
        if scale >= 2:
            c.put(27 - f_idx, 9 + (f_idx % 2), pal["accent"])


def _draw_avian_or_moth_pet(c: PixelCanvas, pal: Dict[str, RGBA], species: str, stage: str, f_idx: int) -> None:
    bob = -2 if f_idx in (1, 2) else 0
    wing_up = f_idx in (1, 2)
    scale = {"adolescent": 0, "teen": 1, "adult": 2}[stage]
    cx, cy = 16, 17 + bob

    if species == "moonlight_moth":
        # Broad luminous butterfly/moth wings
        wy = cy - (3 if wing_up else 0)
        ws = 6 + scale * 2
        c.oval(cx - 5 - scale, wy, ws, 5 + scale, pal["dark"])
        c.oval(cx - 5 - scale, wy, ws - 1, 4 + scale, pal["mid"])
        c.oval(cx + 5 + scale, wy, ws, 5 + scale, pal["dark"])
        c.oval(cx + 5 + scale, wy, ws - 1, 4 + scale, pal["mid"])
        c.oval(cx - 6 - scale, wy - 1, 2.5, 2.0, pal["accent"])
        c.oval(cx + 6 + scale, wy - 1, 2.5, 2.0, pal["accent"])
        # Fuzzy moth body & feathery antennae
        c.oval(cx, cy + 1, 3.0, 5.5 + scale * 0.5, pal["belly"])
        c.line(cx - 1, cy - 4, cx - 4, cy - 8 - scale, pal["accent"])
        c.line(cx + 1, cy - 4, cx + 4, cy - 8 - scale, pal["accent"])
        c.put(cx - 1, cy - 2, pal["eye"])
        c.put(cx + 1, cy - 2, pal["eye"])
    else:
        # Wisp Owl / Starfire Phoenix
        # Tail plumage
        if species == "starfire_phoenix":
            c.polygon([(cx - 3, cy + 5), (cx - 7, cy + 11 + scale), (cx, cy + 8), (cx + 4, cy + 11 + scale), (cx + 2, cy + 5)], pal["accent"])
        # Wings
        wy = cy - (4 if wing_up else 0)
        c.polygon([(cx - 4, cy), (cx - 11 - scale, wy - 2), (cx - 10 - scale, wy + 4), (cx - 3, cy + 4)], pal["dark"])
        c.polygon([(cx - 4, cy + 1), (cx - 10 - scale, wy - 1), (cx - 9 - scale, wy + 3), (cx - 4, cy + 3)], pal["hi"])
        c.polygon([(cx + 4, cy), (cx + 11 + scale, wy - 2), (cx + 10 + scale, wy + 4), (cx + 3, cy + 4)], pal["dark"])
        c.polygon([(cx + 4, cy + 1), (cx + 10 + scale, wy - 1), (cx + 9 + scale, wy + 3), (cx + 4, cy + 3)], pal["hi"])
        # Body & head
        c.oval(cx, cy + 1, 4.8 + scale * 0.6, 5.8 + scale * 0.6, pal["mid"])
        c.oval(cx, cy + 2, 3.0, 3.6, pal["belly"])
        c.oval(cx, cy - 4, 4.2 + scale * 0.5, 3.8 + scale * 0.4, pal["mid"])
        # Crest / ear tufts
        c.polygon([(cx - 3, cy - 7), (cx - 5, cy - 10 - scale), (cx - 1, cy - 7)], pal["accent"])
        c.polygon([(cx + 3, cy - 7), (cx + 5, cy - 10 - scale), (cx + 1, cy - 7)], pal["accent"])
        if species == "starfire_phoenix" and scale >= 1:
            c.polygon([(cx - 1, cy - 7), (cx, cy - 12 - scale), (cx + 2, cy - 7)], pal["belly"])
        # Eyes & beak
        c.rect(cx - 3, cy - 5, 2, 2, pal["eye"])
        c.rect(cx + 1, cy - 5, 2, 2, pal["eye"])
        c.rect(cx - 1, cy - 3, 2, 2, pal["accent"])
        # Feet
        c.rect(cx - 3, cy + 7, 2, 2, pal["accent"])
        c.rect(cx + 1, cy + 7, 2, 2, pal["accent"])

    if scale >= 1:
        c.put(5 + (f_idx * 5) % 22, 5 + (f_idx % 3), pal["spark"])


def _draw_drake_or_serpent_pet(c: PixelCanvas, pal: Dict[str, RGBA], species: str, stage: str, f_idx: int) -> None:
    bob = -1 if f_idx in (1, 2) else 0
    scale = {"adolescent": 0, "teen": 1, "adult": 2}[stage]

    if species == "prism_leviathan":
        # Sinuous floating aurora sea-serpent
        wave = 1 if f_idx % 2 == 1 else -1
        for i in range(6):
            sx = 7 + i * 3
            sy = 18 + int(round(math.sin(i * 0.9 + f_idx * 1.2) * 2.5))
            r = 2.6 + (1.0 if i in (2, 3) else 0.0) + scale * 0.4
            c.oval(sx, sy, r + 0.6, r + 0.6, pal["dark"])
            c.oval(sx, sy, r, r, pal["mid"] if i % 2 == 0 else pal["hi"])
        # Prismatic dorsal fins
        c.polygon([(12, 14 + wave), (14, 9 - scale), (17, 14 + wave)], pal["accent"])
        c.polygon([(17, 15 - wave), (19, 10 - scale), (21, 15 - wave)], pal["belly"])
        # Dragon-serpent head
        hx, hy = 23, 13 + bob
        c.oval(hx, hy, 4.5 + scale * 0.5, 3.8 + scale * 0.4, pal["dark"])
        c.oval(hx, hy, 3.8 + scale * 0.5, 3.2 + scale * 0.4, pal["hi"])
        c.line(hx - 1, hy - 3, hx - 4, hy - 7 - scale, pal["accent"])
        c.rect(hx + 1, hy - 1, 2, 2, pal["eye"])
        c.put(8, 10 + (f_idx % 3), pal["spark"])
        return

    if species == "elderwood_treant":
        # Sturdy woodland sapling-golem pet
        c.rect(11, 24, 3, 5, pal["dark"])
        c.rect(18, 24, 3, 5, pal["dark"])
        c.rect(10 - scale, 13 + bob - scale, 12 + scale * 2, 12 + scale, pal["dark"])
        c.rect(11 - scale, 14 + bob - scale, 10 + scale * 2, 10 + scale, pal["mid"])
        # Leafy crown
        c.oval(16.0, 10.0 + bob - scale, 7.5 + scale * 1.3, 4.5 + scale * 0.7, pal["hi"])
        c.oval(15.0, 8.5 + bob - scale, 4.5 + scale, 2.5, pal["belly"])
        # Branch arms
        arm_dy = 1 if f_idx in (1, 2) else 0
        c.rect(6 - scale, 16 + bob + arm_dy, 4, 5, pal["dark"])
        c.rect(22 + scale, 16 + bob - arm_dy, 4, 5, pal["dark"])
        # Glowing eyes & amber heart
        c.rect(13, 17 + bob, 2, 2, pal["eye"])
        c.rect(17, 17 + bob, 2, 2, pal["eye"])
        c.rect(15, 21 + bob, 2, 2, pal["accent"])
        return

    # Magma Drake
    wing_dy = -2 if f_idx in (1, 2) else 0
    c.polygon([(13, 15 + bob), (7, 8 + bob + wing_dy - scale), (12, 12 + bob), (15, 14 + bob)], pal["hi"])
    c.rect(10, 24, 3, 5, pal["dark"])
    c.rect(17, 24, 3, 5, pal["dark"])
    c.line(10, 22 + bob, 5, 19 + bob, pal["dark"])
    c.line(9, 22 + bob, 5, 20 + bob, pal["hi"])
    c.oval(15.0, 19.0 + bob, 6.2 + scale, 4.8 + scale * 0.6, pal["dark"])
    c.oval(15.0, 19.0 + bob, 5.2 + scale, 4.0 + scale * 0.6, pal["mid"])
    c.oval(16.0, 20.5 + bob, 3.2, 2.5, pal["belly"])
    # Dragon head & horns
    hx, hy = 21 + scale, 13 + bob - scale
    c.oval(hx, hy, 4.5 + scale * 0.5, 4.0 + scale * 0.4, pal["dark"])
    c.oval(hx, hy, 3.8 + scale * 0.5, 3.2 + scale * 0.4, pal["mid"])
    c.rect(int(hx + 2), int(hy), 3, 2, pal["hi"])
    c.line(int(hx - 1), int(hy - 3), int(hx - 4), int(hy - 7 - scale), pal["accent"])
    c.line(int(hx + 1), int(hy - 3), int(hx + 3), int(hy - 6 - scale), pal["accent"])
    c.rect(int(hx + 1), int(hy - 1), 2, 2, pal["eye"])
    if scale >= 1:
        c.put(26, 11 + (f_idx % 2), pal["spark"])


def build_pet_stage(species: str, stage: str) -> PixelCanvas:
    if stage == "egg":
        return build_pet_egg(species)
    pal = PET_THEMES[species]
    frames: List[PixelCanvas] = []
    for f_idx in range(4):
        c = PixelCanvas(32, 32)
        if species in ("wisp_owl", "starfire_phoenix", "moonlight_moth"):
            _draw_avian_or_moth_pet(c, pal, species, stage, f_idx)
        elif species in ("magma_drake", "prism_leviathan", "elderwood_treant"):
            _draw_drake_or_serpent_pet(c, pal, species, stage, f_idx)
        else:
            _draw_quadruped_pet(c, pal, species, stage, f_idx)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


# ===========================================================================
# 2. BUILDING TIERS (5 buildings x 3 tiers = 15 strips, 192x48 = 4 frames of 48x48)
# ===========================================================================

BUILDING_PALETTES: Dict[str, Dict[str, RGBA]] = {
    "blacksmith": {
        "roof_dark": hex_rgba("#592A1E"),
        "roof_mid": hex_rgba("#8C432B"),
        "roof_hi": hex_rgba("#BA643E"),
        "wall_dark": hex_rgba("#3D454F"),
        "wall_mid": hex_rgba("#637080"),
        "wall_hi": hex_rgba("#8C9CAE"),
        "accent": hex_rgba("#FF9E2C"),
        "glow": hex_rgba("#FFF29C"),
        "trim": hex_rgba("#D6A045"),
    },
    "alchemy_lab": {
        "roof_dark": hex_rgba("#392259"),
        "roof_mid": hex_rgba("#5E3891"),
        "roof_hi": hex_rgba("#8B5ED1"),
        "wall_dark": hex_rgba("#35404A"),
        "wall_mid": hex_rgba("#596B7A"),
        "wall_hi": hex_rgba("#8299AB"),
        "accent": hex_rgba("#4AE3B5"),
        "glow": hex_rgba("#C8FFF0"),
        "trim": hex_rgba("#E0A84B"),
    },
    "pet_sanctuary": {
        "roof_dark": hex_rgba("#1E5233"),
        "roof_mid": hex_rgba("#317D4D"),
        "roof_hi": hex_rgba("#58B372"),
        "wall_dark": hex_rgba("#5C3B24"),
        "wall_mid": hex_rgba("#8A5A38"),
        "wall_hi": hex_rgba("#B57C52"),
        "accent": hex_rgba("#FFD166"),
        "glow": hex_rgba("#FFF8CC"),
        "trim": hex_rgba("#7AE07A"),
    },
    "watchtower": {
        "roof_dark": hex_rgba("#23436B"),
        "roof_mid": hex_rgba("#35659E"),
        "roof_hi": hex_rgba("#5A93D4"),
        "wall_dark": hex_rgba("#3F4954"),
        "wall_mid": hex_rgba("#6A798A"),
        "wall_hi": hex_rgba("#99AABA"),
        "accent": hex_rgba("#FFD166"),
        "glow": hex_rgba("#FFF4BA"),
        "trim": hex_rgba("#E0B24C"),
    },
    "storehouse": {
        "roof_dark": hex_rgba("#693C1E"),
        "roof_mid": hex_rgba("#9C5B2E"),
        "roof_hi": hex_rgba("#C77D46"),
        "wall_dark": hex_rgba("#4F331E"),
        "wall_mid": hex_rgba("#7A5030"),
        "wall_hi": hex_rgba("#A36F46"),
        "accent": hex_rgba("#F26430"),
        "glow": hex_rgba("#FFE58F"),
        "trim": hex_rgba("#E3A842"),
    },
}


def build_building_tier(btype: str, tier: str) -> PixelCanvas:
    pal = BUILDING_PALETTES[btype]
    tier_idx = {"outpost": 0, "guildhall": 1, "citadel": 2}[tier]
    frames: List[PixelCanvas] = []
    for f_idx in range(4):
        c = PixelCanvas(48, 48)
        flicker = f_idx % 2 == 1
        flutter = 1 if f_idx in (1, 2) else 0

        # Stone foundation grounded at y=44
        base_w = 28 + tier_idx * 4
        bx = 24 - base_w // 2
        c.rect(bx - 1, 41, base_w + 2, 4, pal["wall_dark"])

        if btype == "watchtower":
            # Tall spire silhouette growing across tiers
            tw = 16 + tier_idx * 2
            tx = 24 - tw // 2
            top_y = 18 - tier_idx * 3
            c.rect(tx, top_y, tw, 42 - top_y, pal["wall_dark"])
            c.rect(tx + 1, top_y + 1, tw - 2, 40 - top_y, pal["wall_mid"])
            c.rect(tx + 2, top_y + 1, 4, 40 - top_y, pal["wall_hi"])
            # Battlement parapet
            c.rect(tx - 2, top_y - 3, tw + 4, 4, pal["wall_dark"])
            c.rect(tx - 1, top_y - 2, tw + 2, 2, pal["wall_hi"])
            # Conical spire roof
            c.polygon([(tx - 3, top_y - 3), (24, top_y - 12 - tier_idx * 2), (tx + tw + 3, top_y - 3)], pal["roof_dark"])
            c.polygon([(tx - 1, top_y - 3), (24, top_y - 10 - tier_idx * 2), (tx + tw + 1, top_y - 3)], pal["roof_mid"])
            # Beacon brazier at top
            c.rect(22, top_y - 1, 4, 3, pal["accent"])
            c.put(23 + (1 if flicker else 0), top_y - 1, pal["glow"])
            # Door & arched windows
            c.rect(21, 34, 6, 8, hex_rgba("#382114"))
            c.rect(22, 24, 4, 5, pal["accent"] if flicker else pal["glow"])
        else:
            # Main hall walls
            wall_h = 16 + tier_idx * 2
            wy = 41 - wall_h
            c.rect(bx, wy, base_w, wall_h, pal["wall_dark"])
            c.rect(bx + 1, wy + 1, base_w - 2, wall_h - 2, pal["wall_mid"])
            c.rect(bx + 2, wy + 1, 5, wall_h - 2, pal["wall_hi"])

            # Guildhall & Citadel side annex / buttresses
            if tier_idx >= 1:
                c.rect(bx - 3, wy + 4, 4, wall_h - 4, pal["wall_dark"])
                c.rect(bx + base_w - 1, wy + 4, 4, wall_h - 4, pal["wall_dark"])
                c.rect(bx - 2, wy + 5, 2, wall_h - 5, pal["wall_hi"])
                c.rect(bx + base_w, wy + 5, 2, wall_h - 5, pal["wall_mid"])

            # Pitched roof
            roof_h = 10 + tier_idx * 2
            c.polygon([(bx - 3, wy + 1), (24, wy - roof_h), (bx + base_w + 3, wy + 1)], pal["roof_dark"])
            c.polygon([(bx - 1, wy), (24, wy - roof_h + 2), (bx + base_w + 1, wy)], pal["roof_mid"])
            c.line(bx, wy, 24, wy - roof_h + 2, pal["roof_hi"])

            # Doorway & glowing windows
            c.rect(21, 33, 6, 9, hex_rgba("#362013"))
            c.rect(22, 34, 4, 8, hex_rgba("#5C3720"))
            win_col = pal["glow"] if flicker else pal["accent"]
            c.rect(bx + 4, wy + 5, 4, 4, win_col)
            c.rect(bx + base_w - 8, wy + 5, 4, 4, win_col)

        # Building-specific signature feature + animated frame detail
        if btype == "blacksmith":
            # Stone chimney + glowing forge hearth + anvil outside
            c.rect(31, 14 - tier_idx * 2, 5, 12, pal["wall_dark"])
            c.rect(32, 15 - tier_idx * 2, 3, 10, pal["wall_hi"])
            c.put(33 + flutter, 11 - tier_idx * 2, hex_rgba("#D0D8DE"))
            c.put(32, 9 - tier_idx * 2 - (f_idx % 2), hex_rgba("#EBF2F7"))
            # Glowing forge opening & anvil
            c.rect(12, 36, 6, 6, pal["accent"])
            c.rect(13, 37, 4, 4, pal["glow"] if flicker else pal["accent"])
            c.rect(8, 39, 5, 3, hex_rgba("#2B343D"))
            c.rect(7, 38, 6, 2, hex_rgba("#768799"))
        elif btype == "alchemy_lab":
            # Crystal dome / alembic chimney + bubbling cauldron
            c.oval(24, 14 - tier_idx * 2, 4 + tier_idx, 4 + tier_idx, pal["accent"])
            c.oval(23, 13 - tier_idx * 2, 2 + tier_idx // 2, 2, pal["glow"])
            # Floating arcane spark
            c.put(15 + f_idx * 5, 10 + (f_idx % 2), pal["glow"])
            c.rect(10, 38, 5, 4, hex_rgba("#283038"))
            c.rect(11, 37, 3, 2, pal["glow"] if flicker else pal["accent"])
        elif btype == "pet_sanctuary":
            # Cozy nest arch & golden sanctuary egg emblem
            c.oval(24, 24 - tier_idx, 3, 4, pal["accent"])
            c.put(23, 23 - tier_idx, pal["glow"])
            # Sanctuary grass & heart/sparkle
            c.rect(8, 39, 5, 3, pal["trim"])
            c.rect(35, 39, 5, 3, pal["trim"])
            c.put(24 + (1 if flicker else -1), 11 - tier_idx, pal["glow"])
        elif btype == "storehouse":
            # Stacked supply crates & sunberry barrel
            c.rect(8, 37, 5, 5, hex_rgba("#8C5A32"))
            c.rect(9, 38, 3, 3, hex_rgba("#C2834B"))
            c.rect(35, 37, 5, 5, hex_rgba("#7A4A28"))
            c.rect(36, 38, 3, 2, pal["accent"])
        elif btype == "watchtower":
            # Pennant banner on spire
            c.line(24, 6, 24, 2, pal["trim"])
            c.rect(25, 2 + flutter, 5 + tier_idx, 3, pal["accent"])

        # Guildhall / Citadel gilded trim & twin banners
        if tier_idx >= 1:
            c.rect(20, 31, 8, 2, pal["trim"])
        if tier_idx == 2:
            # Citadel golden roof crest + twin fluttering banners
            c.rect(22, 6, 4, 3, pal["trim"])
            c.put(23, 6, pal["glow"])
            c.rect(bx - 1, 20, 2, 9, pal["trim"])
            c.rect(bx - 4, 21 + flutter, 3, 5, pal["accent"])
            c.rect(bx + base_w - 1, 20, 2, 9, pal["trim"])
            c.rect(bx + base_w + 1, 21 + (1 - flutter), 3, 5, pal["accent"])

        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


# ===========================================================================
# 3. HOMESTEAD FURNISHINGS (4 strips, 64x32 = 2 frames of 32x32)
# ===========================================================================


def build_furniture_cozy_bed() -> PixelCanvas:
    wood_d = hex_rgba("#52311A")
    wood_m = hex_rgba("#87522E")
    wood_h = hex_rgba("#BA7B4A")
    quilt_d = hex_rgba("#A8382B")
    quilt_m = hex_rgba("#DE5B3E")
    quilt_h = hex_rgba("#FF9E5E")
    pillow = hex_rgba("#FFF3D6")
    gold = hex_rgba("#FFD166")

    frames: List[PixelCanvas] = []
    for f_idx in range(2):
        c = PixelCanvas(32, 32)
        # Headboard & footboard
        c.rect(5, 11, 4, 15, wood_d)
        c.rect(6, 12, 2, 13, wood_m)
        c.rect(23, 15, 4, 11, wood_d)
        c.rect(24, 16, 2, 9, wood_m)
        # Mattress & frame
        c.rect(8, 17, 16, 7, wood_m)
        c.rect(9, 15, 14, 6, pillow)
        # Quilted patchwork blanket
        c.rect(13, 15, 11, 7, quilt_d)
        c.rect(14, 16, 9, 5, quilt_m)
        c.rect(15, 16, 4, 2, quilt_h)
        c.rect(19, 19, 3, 2, gold)
        c.put(25, 14, gold)
        c.put(6, 10, wood_h)
        # Cozy sleep "Z" / hearth sparkle
        if f_idx == 1:
            c.put(11, 10, gold)
            c.put(12, 9, pillow)
            c.put(14, 8, gold)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def build_furniture_alchemist_shelf() -> PixelCanvas:
    wood_d = hex_rgba("#4A2D1A")
    wood_m = hex_rgba("#784B2C")
    wood_h = hex_rgba("#A66C43")
    cyan = hex_rgba("#4DE8C2")
    ruby = hex_rgba("#F25244")
    amber = hex_rgba("#FFD166")
    herb = hex_rgba("#5CBF70")
    white = hex_rgba("#FFFFFF")

    frames: List[PixelCanvas] = []
    for f_idx in range(2):
        c = PixelCanvas(32, 32)
        # Shelving bookcase frame
        c.rect(6, 6, 20, 21, wood_d)
        c.rect(7, 7, 18, 19, hex_rgba("#2B1C14"))
        c.rect(6, 6, 20, 2, wood_h)
        c.rect(6, 13, 20, 2, wood_m)
        c.rect(6, 20, 20, 2, wood_m)
        c.rect(6, 25, 20, 2, wood_m)
        # Top shelf vials
        c.rect(9, 9, 3, 4, cyan)
        c.rect(14, 8, 3, 5, ruby)
        c.rect(19, 9, 4, 4, amber)
        c.put(10, 10, white)
        c.put(15, 9, white)
        # Middle shelf herbs & mortar
        c.rect(9, 16, 4, 4, herb)
        c.rect(15, 17, 4, 3, wood_h)
        c.rect(20, 15, 3, 5, cyan)
        # Bottom shelf books
        c.rect(9, 22, 3, 3, ruby)
        c.rect(13, 22, 3, 3, amber)
        c.rect(17, 22, 4, 3, herb)
        if f_idx == 1:
            glint_cross(c, 21, 16, white, cyan)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def build_furniture_explorers_desk() -> PixelCanvas:
    wood_d = hex_rgba("#4F301B")
    wood_m = hex_rgba("#85522E")
    wood_h = hex_rgba("#B87948")
    parch_d = hex_rgba("#C9A86A")
    parch_h = hex_rgba("#FFF0C7")
    compass = hex_rgba("#FFD166")
    pin = hex_rgba("#E84A38")
    ink = hex_rgba("#3B7CD4")

    frames: List[PixelCanvas] = []
    for f_idx in range(2):
        c = PixelCanvas(32, 32)
        # Desk legs & drawers
        c.rect(6, 17, 20, 3, wood_h)
        c.rect(6, 20, 5, 7, wood_d)
        c.rect(7, 21, 3, 5, wood_m)
        c.rect(21, 20, 5, 7, wood_d)
        c.rect(22, 21, 3, 5, wood_m)
        c.rect(11, 19, 10, 3, wood_d)
        # Unrolled hex map scroll on desktop
        c.rect(9, 11, 12, 6, parch_d)
        c.rect(10, 12, 10, 4, parch_h)
        c.put(12, 13, pin)
        c.put(16, 14, hex_rgba("#4EA365"))
        # Brass compass & inkwell
        c.rect(22, 13, 4, 4, compass)
        c.put(23, 14, ink)
        c.rect(7, 13, 2, 4, wood_d)
        if f_idx == 1:
            c.put(24, 13, hex_rgba("#FFFFFF"))
            c.put(15, 9, compass)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def build_furniture_pet_cushion() -> PixelCanvas:
    plush_d = hex_rgba("#8F2E43")
    plush_m = hex_rgba("#CC4B66")
    plush_h = hex_rgba("#F2889D")
    trim = hex_rgba("#FFD166")
    paw = hex_rgba("#FFF1C7")

    frames: List[PixelCanvas] = []
    for f_idx in range(2):
        c = PixelCanvas(32, 32)
        dy = -1 if f_idx == 1 else 0
        # Plump fireside cushion
        c.oval(16.0, 21.0 + dy, 10.5, 5.5, plush_d)
        c.oval(16.0, 20.0 + dy, 9.5, 4.5, plush_m)
        c.oval(14.5, 18.5 + dy, 5.5, 2.2, plush_h)
        # Golden corner tassels
        c.rect(5, 21 + dy, 2, 3, trim)
        c.rect(25, 21 + dy, 2, 3, trim)
        # Embroidered paw motif
        c.rect(15, 20 + dy, 3, 2, paw)
        c.put(14, 18 + dy, paw)
        c.put(16, 18 + dy, paw)
        c.put(18, 18 + dy, paw)
        if f_idx == 1:
            c.put(22, 13, trim)
            c.put(10, 14, paw)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


# ===========================================================================
# 4. ITEMS & CONSUMABLES (12 missing strips, 48x24 = 2 frames of 24x24)
# ===========================================================================


def _make_item_strip(draw_fn: Callable[[PixelCanvas, int], None]) -> PixelCanvas:
    frames: List[PixelCanvas] = []
    for f_idx in range(2):
        c = PixelCanvas(24, 24)
        draw_fn(c, f_idx)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def draw_item_oak_wood(c: PixelCanvas, f_idx: int) -> None:
    bark_d = hex_rgba("#52311A")
    bark_m = hex_rgba("#7D4E2A")
    bark_h = hex_rgba("#A66C3E")
    ring_l = hex_rgba("#E8C48E")
    ring_m = hex_rgba("#C49456")
    leaf = hex_rgba("#54B865")
    # Stacked logs
    c.rect(4, 12, 13, 6, bark_d)
    c.rect(5, 13, 11, 4, bark_m)
    c.line(5, 13, 14, 13, bark_h)
    c.oval(17.0, 15.0, 2.5, 3.0, ring_m)
    c.oval(17.0, 15.0, 1.5, 2.0, ring_l)
    # Top log
    c.rect(6, 7, 11, 5, bark_d)
    c.rect(7, 8, 9, 3, bark_m)
    c.oval(17.0, 9.5, 2.0, 2.5, ring_l)
    c.rect(8, 5, 3, 2, leaf)
    if f_idx == 1:
        glint_cross(c, 18, 6, hex_rgba("#FFFFFF"), ring_l)


def draw_item_river_stone(c: PixelCanvas, f_idx: int) -> None:
    st_d = hex_rgba("#3D4B57")
    st_m = hex_rgba("#6A7D8C")
    st_h = hex_rgba("#A3B8C7")
    moss = hex_rgba("#4CA665")
    gem = hex_rgba("#6EE7FF")
    c.oval(12.0, 13.5, 7.5, 6.0, st_d)
    c.oval(11.5, 12.5, 6.5, 5.0, st_m)
    c.oval(10.0, 10.5, 3.8, 2.4, st_h)
    c.rect(7, 10, 4, 2, moss)
    c.rect(13, 13, 3, 2, gem)
    if f_idx == 1:
        glint_cross(c, 15, 12, hex_rgba("#FFFFFF"), gem)


def draw_item_sunberry(c: PixelCanvas, f_idx: int) -> None:
    leaf_d = hex_rgba("#1E5C34")
    leaf_h = hex_rgba("#52B868")
    b_d = hex_rgba("#C83E2B")
    b_m = hex_rgba("#F26830")
    b_h = hex_rgba("#FFD166")
    # Berry cluster on stem
    c.rect(10, 5, 4, 2, leaf_d)
    c.rect(8, 6, 3, 2, leaf_h)
    c.rect(13, 6, 3, 2, leaf_h)
    c.oval(9.5, 12.5, 3.5, 3.5, b_d)
    c.oval(9.0, 12.0, 2.5, 2.5, b_m)
    c.oval(14.5, 12.5, 3.5, 3.5, b_d)
    c.oval(14.0, 12.0, 2.5, 2.5, b_m)
    c.oval(12.0, 15.5, 3.5, 3.5, b_d)
    c.oval(11.5, 15.0, 2.5, 2.5, b_m)
    c.put(8, 10, b_h)
    c.put(13, 10, b_h)
    c.put(11, 14, b_h)
    if f_idx == 1:
        glint_cross(c, 15, 9, hex_rgba("#FFFFFF"), b_h)


def draw_item_scouting_points(c: PixelCanvas, f_idx: int) -> None:
    gold_d = hex_rgba("#9E6B1E")
    gold_m = hex_rgba("#E8AD3C")
    gold_h = hex_rgba("#FFF1A8")
    face = hex_rgba("#1D334A")
    needle_n = hex_rgba("#FF595E")
    needle_s = hex_rgba("#EBF5FF")
    # Brass trail compass
    c.oval(12.0, 12.5, 7.2, 7.2, gold_d)
    c.oval(12.0, 12.5, 6.0, 6.0, gold_m)
    c.oval(12.0, 12.5, 4.5, 4.5, face)
    c.rect(11, 4, 2, 2, gold_h)
    c.line(12, 12, 15, 9, needle_n)
    c.line(12, 12, 9, 15, needle_s)
    c.put(12, 12, gold_h)
    if f_idx == 1:
        glint_cross(c, 17, 7, hex_rgba("#FFFFFF"), gold_h)


def draw_item_sunberry_tart(c: PixelCanvas, f_idx: int) -> None:
    crust_d = hex_rgba("#8C5226")
    crust_h = hex_rgba("#E0A658")
    jam_m = hex_rgba("#F26430")
    jam_h = hex_rgba("#FFD166")
    c.polygon([(5, 13), (19, 13), (17, 18), (7, 18)], crust_d)
    c.rect(6, 12, 12, 3, crust_h)
    c.oval(12.0, 11.5, 5.2, 2.5, jam_m)
    c.rect(10, 10, 4, 2, jam_h)
    if f_idx == 1:
        glint_cross(c, 16, 9, hex_rgba("#FFFFFF"), jam_h)


def draw_item_amber_nectar_treat(c: PixelCanvas, f_idx: int) -> None:
    jar_d = hex_rgba("#99521B")
    amber_m = hex_rgba("#F59E2D")
    amber_h = hex_rgba("#FFF29C")
    c.polygon([(12, 5), (17, 11), (15, 18), (9, 18), (7, 11)], jar_d)
    c.polygon([(12, 6), (16, 11), (14, 17), (10, 17), (8, 11)], amber_m)
    c.rect(10, 9, 3, 4, amber_h)
    if f_idx == 1:
        glint_cross(c, 16, 8, hex_rgba("#FFFFFF"), amber_h)


def draw_item_ember_spice_biscuit(c: PixelCanvas, f_idx: int) -> None:
    cook_d = hex_rgba("#8A3D1B")
    cook_m = hex_rgba("#CF6A2E")
    spice = hex_rgba("#FFB73B")
    core = hex_rgba("#FFF2B2")
    c.oval(12.0, 12.5, 6.8, 5.5, cook_d)
    c.oval(12.0, 12.0, 5.8, 4.5, cook_m)
    c.put(9, 10, spice)
    c.put(14, 11, spice)
    c.put(11, 14, spice)
    c.rect(11, 11, 2, 2, core)
    if f_idx == 1:
        glint_cross(c, 16, 8, hex_rgba("#FFFFFF"), core)


def draw_item_frostmint_wafer(c: PixelCanvas, f_idx: int) -> None:
    wafer_d = hex_rgba("#2B6E8C")
    wafer_m = hex_rgba("#5AC4E8")
    cream = hex_rgba("#ECFCFF")
    mint = hex_rgba("#7EF5B8")
    c.polygon([(6, 14), (12, 7), (18, 10), (12, 17)], wafer_d)
    c.polygon([(7, 13), (12, 8), (17, 10), (12, 15)], wafer_m)
    c.line(8, 14, 17, 11, cream)
    c.rect(11, 6, 3, 2, mint)
    if f_idx == 1:
        glint_cross(c, 16, 7, hex_rgba("#FFFFFF"), cream)


def draw_item_starlight_honey_drop(c: PixelCanvas, f_idx: int) -> None:
    drop_d = hex_rgba("#5B3494")
    drop_m = hex_rgba("#9B68E8")
    gold = hex_rgba("#FFE270")
    white = hex_rgba("#FFFFFF")
    c.polygon([(12, 5), (17, 12), (16, 17), (12, 19), (8, 17), (7, 12)], drop_d)
    c.polygon([(12, 6), (16, 12), (14, 17), (10, 17), (8, 12)], drop_m)
    c.rect(11, 10, 2, 4, gold)
    c.put(10, 11, white)
    if f_idx == 1:
        glint_cross(c, 16, 8, white, gold)


def draw_item_healing_draught(c: PixelCanvas, f_idx: int) -> None:
    glass = hex_rgba("#B8DCE8")
    cork = hex_rgba("#9C6438")
    pot_d = hex_rgba("#A81D32")
    pot_m = hex_rgba("#F24455")
    pot_h = hex_rgba("#FFA8B0")
    c.rect(10, 4, 4, 2, cork)
    c.rect(9, 6, 6, 2, glass)
    c.oval(12.0, 14.0, 5.8, 5.2, glass)
    c.oval(12.0, 14.5, 4.8, 4.2, pot_d)
    c.oval(12.0, 14.0, 4.2, 3.4, pot_m)
    c.put(10, 12, pot_h)
    if f_idx == 1:
        glint_cross(c, 16, 10, hex_rgba("#FFFFFF"), pot_h)


def draw_item_greater_elixir(c: PixelCanvas, f_idx: int) -> None:
    glass = hex_rgba("#D6F2FF")
    gold = hex_rgba("#FFD166")
    elix_d = hex_rgba("#C75218")
    elix_m = hex_rgba("#FF9B26")
    elix_h = hex_rgba("#FFF3A6")
    c.rect(10, 4, 4, 2, gold)
    c.rect(9, 6, 6, 3, glass)
    c.polygon([(6, 13), (10, 9), (14, 9), (18, 13), (15, 19), (9, 19)], glass)
    c.polygon([(7, 13), (10, 10), (14, 10), (17, 13), (14, 18), (10, 18)], elix_d)
    c.rect(9, 12, 6, 5, elix_m)
    c.rect(10, 12, 2, 3, elix_h)
    if f_idx == 1:
        glint_cross(c, 16, 8, hex_rgba("#FFFFFF"), elix_h)


def draw_item_trailblazers_stew(c: PixelCanvas, f_idx: int) -> None:
    pot_d = hex_rgba("#323B45")
    pot_m = hex_rgba("#586878")
    stew_m = hex_rgba("#D46B2A")
    stew_h = hex_rgba("#FFD166")
    herb = hex_rgba("#5CBF70")
    steam = hex_rgba("#EBF5FF")
    # Cast-iron bowl + hearty broth
    c.oval(12.0, 15.0, 7.0, 4.5, pot_d)
    c.rect(6, 12, 12, 3, pot_m)
    c.oval(12.0, 12.0, 5.5, 2.2, stew_m)
    c.rect(10, 11, 2, 2, stew_h)
    c.put(14, 12, herb)
    # Steam wisps
    dy = -1 if f_idx == 1 else 0
    c.put(9, 7 + dy, steam)
    c.put(12, 6 + dy, steam)
    c.put(15, 7 + dy, steam)


# ===========================================================================
# 5. MISSING RESOURCE NODES (2 strips, 64x32 = 2 frames of 32x32)
# ===========================================================================


def build_node_crystal_vein() -> PixelCanvas:
    rock_d = hex_rgba("#2D3645")
    rock_m = hex_rgba("#4C5B70")
    crys_d = hex_rgba("#4F3B96")
    crys_m = hex_rgba("#7BE0FF")
    crys_h = hex_rgba("#EDFCFF")
    spark = hex_rgba("#FFD6FF")
    frames: List[PixelCanvas] = []
    for f_idx in (0, 1):
        c = PixelCanvas(32, 32)
        sx = 1 if f_idx == 1 else 0
        c.oval(16.0 + sx, 25.0, 10.0, 4.5, rock_d)
        c.oval(16.0 + sx, 24.0, 8.5, 3.5, rock_m)
        # Jagged crystal cluster
        c.polygon([(11 + sx, 23), (8 + sx, 13), (12 + sx, 10), (15 + sx, 22)], crys_d)
        c.polygon([(10 + sx, 22), (9 + sx, 14), (12 + sx, 11), (14 + sx, 22)], crys_m)
        c.polygon([(14 + sx, 23), (15 + sx, 7), (18 + sx, 6), (20 + sx, 23)], crys_d)
        c.polygon([(15 + sx, 22), (16 + sx, 8), (18 + sx, 8), (19 + sx, 22)], crys_m)
        c.line(16 + sx, 8, 16 + sx, 18, crys_h)
        c.polygon([(19 + sx, 24), (22 + sx, 14), (25 + sx, 16), (22 + sx, 24)], crys_m)
        if f_idx == 1:
            c.put(6, 12, crys_h)
            c.put(26, 13, spark)
            c.put(15, 4, crys_h)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def build_node_frost_herb() -> PixelCanvas:
    snow_d = hex_rgba("#527494")
    snow_h = hex_rgba("#DDF4FF")
    leaf_d = hex_rgba("#236B70")
    leaf_m = hex_rgba("#4CD4C8")
    bloom = hex_rgba("#A3F7FF")
    core = hex_rgba("#FFFFFF")
    frames: List[PixelCanvas] = []
    for f_idx in (0, 1):
        c = PixelCanvas(32, 32)
        sx = 1 if f_idx == 1 else 0
        # Snowy alpine crag base
        c.oval(16.0 + sx, 25.5, 8.5, 3.5, snow_d)
        c.oval(16.0 + sx, 24.5, 7.5, 2.5, snow_h)
        # Radiant frost-mint leaves & blossoms
        c.polygon([(15 + sx, 24), (9 + sx, 16), (12 + sx, 14), (16 + sx, 22)], leaf_d)
        c.polygon([(16 + sx, 24), (22 + sx, 16), (19 + sx, 14), (15 + sx, 22)], leaf_d)
        c.polygon([(14 + sx, 23), (15 + sx, 11), (17 + sx, 11), (18 + sx, 23)], leaf_m)
        c.oval(11.0 + sx, 14.0, 2.5, 2.5, bloom)
        c.oval(20.0 + sx, 14.0, 2.5, 2.5, bloom)
        c.oval(16.0 + sx, 10.5, 3.0, 3.0, bloom)
        c.put(16 + sx, 10, core)
        if f_idx == 1:
            c.put(8, 11, core)
            c.put(24, 12, bloom)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


# ===========================================================================
# 6. MISSING BIOME MONSTERS (6 strips, 128x32 = 4 frames of 32x32, facing left)
# ===========================================================================


def build_enemy_wolf_or_hound(wolf: bool) -> PixelCanvas:
    if wolf:
        dark = hex_rgba("#3D454F")
        mid = hex_rgba("#6A7787")
        hi = hex_rgba("#A2B1C2")
        belly = hex_rgba("#DCE4ED")
        eye = hex_rgba("#FFE570")
    else:
        dark = hex_rgba("#1E473D")
        mid = hex_rgba("#337563")
        hi = hex_rgba("#62B89A")
        belly = hex_rgba("#B8F2D6")
        eye = hex_rgba("#FF6B35")

    frames: List[PixelCanvas] = []
    for f_idx in range(4):
        c = PixelCanvas(32, 32)
        bob = -1 if f_idx in (1, 2) else 0
        stride = 2 if f_idx == 1 else (-1 if f_idx == 3 else 0)
        # Legs facing left
        c.rect(8 - stride, 23, 3, 6, dark)
        c.rect(12 + stride, 23, 3, 6, dark)
        c.rect(18 - stride, 23, 3, 6, dark)
        c.rect(22 + stride, 23, 3, 6, dark)
        # Tail
        c.line(23, 19 + bob, 28, 15 + bob - (f_idx % 2), mid)
        c.rect(27, 14 + bob, 2, 2, hi)
        # Body & ruff
        c.oval(17.0, 20.0 + bob, 7.0, 4.2, dark)
        c.oval(17.0, 19.5 + bob, 6.0, 3.4, mid)
        c.oval(17.0, 21.5 + bob, 4.0, 1.6, belly)
        # Head facing left
        c.oval(10.0, 14.5 + bob, 4.6, 3.8, dark)
        c.oval(10.0, 14.5 + bob, 3.8, 3.0, mid)
        c.rect(4, 14 + bob, 4, 3, mid)  # snout
        c.put(4, 14 + bob, dark)
        c.polygon([(9, 11 + bob), (10, 7 + bob), (12, 11 + bob)], hi)
        c.polygon([(12, 11 + bob), (14, 8 + bob), (15, 11 + bob)], dark)
        c.rect(8, 13 + bob, 2, 2, eye)
        if not wolf:
            # Marsh mist wisps
            c.put(15 + f_idx * 2, 12, belly)
            c.put(22, 12 + (f_idx % 2), eye)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def build_enemy_bramble_sprite() -> PixelCanvas:
    bark_d = hex_rgba("#4A2B18")
    bark_m = hex_rgba("#754829")
    leaf_d = hex_rgba("#1E5933")
    leaf_h = hex_rgba("#52BF6B")
    thorn = hex_rgba("#D94E34")
    eye = hex_rgba("#FFF275")
    frames: List[PixelCanvas] = []
    for f_idx in range(4):
        c = PixelCanvas(32, 32)
        dy = -2 if f_idx in (1, 2) else 0
        c.oval(16.0, 17.0 + dy, 6.0, 6.5, bark_d)
        c.oval(16.0, 17.0 + dy, 5.0, 5.5, bark_m)
        c.oval(16.0, 10.5 + dy, 7.0, 4.0, leaf_d)
        c.oval(15.0, 9.5 + dy, 5.0, 2.5, leaf_h)
        c.rect(8, 15 + dy, 3, 2, thorn)
        c.rect(21, 15 + dy, 3, 2, thorn)
        c.rect(12, 23 + dy, 2, 4, bark_d)
        c.rect(18, 23 + dy, 2, 4, bark_d)
        # Eyes facing left
        c.rect(12, 15 + dy, 2, 2, eye)
        c.rect(16, 15 + dy, 2, 2, eye)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def build_enemy_golem(prism: bool) -> PixelCanvas:
    if prism:
        d = hex_rgba("#382D66")
        m = hex_rgba("#6254AD")
        h = hex_rgba("#9E94F2")
        core = hex_rgba("#8CF4FF")
        core_hi = hex_rgba("#FFFFFF")
    else:
        d = hex_rgba("#424A52")
        m = hex_rgba("#73808C")
        h = hex_rgba("#A8B6C2")
        core = hex_rgba("#52B868")
        core_hi = hex_rgba("#FFF3B0")

    frames: List[PixelCanvas] = []
    for f_idx in range(4):
        c = PixelCanvas(32, 32)
        by = -1 if f_idx == 1 else 0
        arm_dy = 1 if f_idx == 2 else (-1 if f_idx == 1 else 0)
        c.rect(10, 23, 4, 6, d)
        c.rect(18, 23, 4, 6, d)
        c.rect(9, 12 + by, 14, 12, d)
        c.rect(10, 13 + by, 12, 10, m)
        c.rect(10, 12 + by, 10, 3, h)
        if prism:
            c.polygon([(12, 12 + by), (16, 6 + by), (20, 12 + by)], core)
            c.put(16, 8 + by, core_hi)
        else:
            c.rect(11, 11 + by, 6, 2, core)
        # Left forward fist
        c.rect(5, 15 + by + arm_dy, 4, 8, d)
        c.rect(6, 16 + by + arm_dy, 3, 6, m)
        c.rect(23, 15 + by - arm_dy, 4, 7, d)
        # Eyes + chest core facing left
        c.rect(11, 14 + by, 2, 2, core)
        c.rect(15, 14 + by, 2, 2, core)
        c.rect(13, 18 + by, 4, 3, core)
        c.rect(14, 19 + by, 2, 1, core_hi)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


def build_enemy_frostfang_stalker() -> PixelCanvas:
    ice_d = hex_rgba("#21476B")
    ice_m = hex_rgba("#4A8EC2")
    ice_h = hex_rgba("#9EE6FF")
    fang = hex_rgba("#FFFFFF")
    eye = hex_rgba("#76F7FF")
    frames: List[PixelCanvas] = []
    for f_idx in range(4):
        c = PixelCanvas(32, 32)
        bob = -1 if f_idx in (1, 2) else 0
        stride = 2 if f_idx == 1 else (-1 if f_idx == 3 else 0)
        c.rect(9 - stride, 23, 3, 6, ice_d)
        c.rect(19 + stride, 23, 3, 6, ice_d)
        c.oval(17.0, 19.0 + bob, 7.2, 4.8, ice_d)
        c.oval(17.0, 18.5 + bob, 6.2, 3.8, ice_m)
        # Jagged back ice spikes
        c.polygon([(14, 15 + bob), (16, 10 + bob), (18, 15 + bob)], ice_h)
        c.polygon([(18, 16 + bob), (20, 11 + bob), (22, 16 + bob)], ice_h)
        # Saber-tooth head facing left
        c.oval(9.5, 14.0 + bob, 4.8, 4.0, ice_d)
        c.oval(9.5, 14.0 + bob, 4.0, 3.2, ice_m)
        c.rect(4, 14 + bob, 4, 3, ice_h)
        c.rect(5, 17 + bob, 1, 3, fang)
        c.rect(7, 17 + bob, 1, 2, fang)
        c.rect(7, 13 + bob, 2, 2, eye)
        c.add_outline()
        frames.append(c)
    return compose_strip(frames)


# ===========================================================================
# 7. ACHIEVEMENTS & QUEST BADGES (27 strips, 32x32 = 1 frame of 32x32)
# ===========================================================================


def _make_badge(bg_dark: RGBA, bg_mid: RGBA, rim: RGBA, draw_icon: Callable[[PixelCanvas], None]) -> PixelCanvas:
    c = PixelCanvas(32, 32)
    # Octagonal / circular medallion backing
    c.oval(15.5, 15.5, 12.0, 12.0, rim)
    c.oval(15.5, 15.5, 10.5, 10.5, bg_dark)
    c.oval(15.5, 15.0, 9.0, 9.0, bg_mid)
    draw_icon(c)
    c.add_outline()
    return c


def build_achievement_sprites() -> Dict[str, PixelCanvas]:
    gold = hex_rgba("#FFD166")
    gold_hi = hex_rgba("#FFF5B8")
    emerald_d = hex_rgba("#1A4D36")
    emerald_m = hex_rgba("#2D7D54")
    crimson_d = hex_rgba("#5E1B24")
    crimson_m = hex_rgba("#9C323E")
    cobalt_d = hex_rgba("#1D3961")
    cobalt_m = hex_rgba("#3262A3")
    purple_d = hex_rgba("#3D2463")
    purple_m = hex_rgba("#6A42A8")
    white = hex_rgba("#FFFFFF")

    def icon_boot(c: PixelCanvas) -> None:
        c.polygon([(11, 9), (16, 9), (16, 17), (22, 18), (22, 21), (11, 21)], hex_rgba("#B87642"))
        c.rect(10, 9, 7, 3, hex_rgba("#52B868"))
        c.rect(11, 20, 11, 2, hex_rgba("#4A2C18"))

    def icon_egg(c: PixelCanvas) -> None:
        c.oval(15.5, 16.0, 5.2, 6.5, hex_rgba("#FFF0C7"))
        c.rect(13, 13, 2, 2, gold)
        c.rect(17, 17, 2, 2, hex_rgba("#52B868"))
        c.put(14, 11, white)

    def icon_anvil(c: PixelCanvas) -> None:
        c.rect(9, 13, 14, 4, hex_rgba("#C2D1DE"))
        c.rect(12, 17, 7, 4, hex_rgba("#6E7E8C"))
        c.rect(10, 20, 11, 2, hex_rgba("#46525E"))
        c.put(19, 10, gold_hi)

    def icon_swords(c: PixelCanvas) -> None:
        c.line(10, 21, 21, 10, hex_rgba("#EBF4FC"))
        c.line(21, 21, 10, 10, hex_rgba("#B8CAD9"))
        c.rect(14, 14, 3, 3, gold)

    def icon_map(c: PixelCanvas) -> None:
        c.rect(9, 10, 13, 11, hex_rgba("#FFF0C7"))
        c.line(13, 10, 13, 20, hex_rgba("#C9A86A"))
        c.line(18, 10, 18, 20, hex_rgba("#C9A86A"))
        c.rect(14, 13, 3, 3, hex_rgba("#E84A38"))

    def icon_dragon(c: PixelCanvas) -> None:
        c.polygon([(10, 20), (13, 10), (16, 13), (19, 9), (21, 20)], hex_rgba("#FF9E2C"))
        c.rect(13, 14, 2, 2, gold_hi)
        c.rect(17, 14, 2, 2, gold_hi)

    def icon_book(c: PixelCanvas) -> None:
        c.rect(9, 10, 13, 11, hex_rgba("#8C4A27"))
        c.rect(11, 11, 9, 9, hex_rgba("#FFF3D6"))
        c.rect(14, 13, 3, 4, hex_rgba("#9B68E8"))

    return {
        "achievement_trailblazer": _make_badge(emerald_d, emerald_m, gold, icon_boot),
        "achievement_beast_whisperer": _make_badge(emerald_d, emerald_m, gold, icon_egg),
        "achievement_master_artisan": _make_badge(crimson_d, crimson_m, gold, icon_anvil),
        "achievement_monster_hunter": _make_badge(crimson_d, crimson_m, gold, icon_swords),
        "achievement_cartographers": _make_badge(cobalt_d, cobalt_m, gold, icon_map),
        "achievement_titanslayers": _make_badge(purple_d, purple_m, gold, icon_dragon),
        "achievement_codex_scholars": _make_badge(purple_d, purple_m, gold, icon_book),
    }


def build_quest_sprites() -> Dict[str, PixelCanvas]:
    rim_daily = hex_rgba("#62C4FF")
    bg_d = hex_rgba("#1A354D")
    bg_m = hex_rgba("#2B5578")
    rim_onb = hex_rgba("#FFD166")
    obg_d = hex_rgba("#24422D")
    obg_m = hex_rgba("#386B46")
    gold = hex_rgba("#FFD166")
    white = hex_rgba("#FFFFFF")

    def icon_steps(c: PixelCanvas) -> None:
        c.rect(11, 10, 4, 6, gold)
        c.rect(17, 15, 4, 6, white)

    def icon_blade(c: PixelCanvas) -> None:
        c.line(10, 21, 21, 10, white)
        c.rect(11, 18, 4, 2, gold)

    def icon_tree(c: PixelCanvas) -> None:
        c.rect(14, 17, 3, 5, hex_rgba("#7A4A28"))
        c.oval(15.5, 13.0, 5.5, 5.0, hex_rgba("#5CBF70"))

    def icon_hammer(c: PixelCanvas) -> None:
        c.line(11, 21, 18, 14, hex_rgba("#B87948"))
        c.rect(15, 9, 7, 5, hex_rgba("#D6E4F0"))

    def icon_treat(c: PixelCanvas) -> None:
        c.oval(15.5, 15.5, 5.5, 4.5, hex_rgba("#F26B30"))
        c.rect(14, 13, 3, 2, gold)

    def icon_flask(c: PixelCanvas) -> None:
        c.rect(14, 9, 3, 3, hex_rgba("#D6F2FF"))
        c.oval(15.5, 16.5, 5.0, 4.5, hex_rgba("#4AE3B5"))

    def icon_crate(c: PixelCanvas) -> None:
        c.rect(10, 11, 11, 10, hex_rgba("#B87948"))
        c.line(10, 11, 20, 20, hex_rgba("#6E4222"))

    def icon_titan(c: PixelCanvas) -> None:
        c.polygon([(10, 20), (15, 9), (21, 20)], hex_rgba("#FF6B35"))
        c.rect(14, 14, 3, 3, gold)

    def icon_chest(c: PixelCanvas) -> None:
        c.rect(8, 12, 16, 10, hex_rgba("#8C5226"))
        c.rect(8, 12, 16, 3, gold)
        c.rect(15, 14, 2, 4, white)

    def icon_sparkle(c: PixelCanvas) -> None:
        c.polygon([(15, 8), (18, 14), (23, 15), (18, 17), (15, 23), (13, 17), (8, 15), (13, 14)], gold)
        c.rect(14, 14, 3, 3, white)

    def icon_egg(c: PixelCanvas) -> None:
        c.oval(15.5, 16.0, 4.8, 6.2, hex_rgba("#FFF2C2"))
        c.rect(13, 14, 5, 2, hex_rgba("#5CBF70"))

    def icon_compass(c: PixelCanvas) -> None:
        c.oval(15.5, 15.5, 6.0, 6.0, gold)
        c.oval(15.5, 15.5, 4.0, 4.0, hex_rgba("#1A354D"))
        c.line(15, 15, 18, 12, hex_rgba("#FF595E"))

    sprites: Dict[str, PixelCanvas] = {
        "quest_daily_walk_2000_steps": _make_badge(bg_d, bg_m, rim_daily, icon_steps),
        "quest_daily_defeat_6_monsters": _make_badge(bg_d, bg_m, rim_daily, icon_blade),
        "quest_daily_walk_3000_steps": _make_badge(bg_d, bg_m, rim_daily, icon_tree),
        "quest_daily_craft_1_item": _make_badge(bg_d, bg_m, rim_daily, icon_hammer),
        "quest_daily_feed_2_treats": _make_badge(bg_d, bg_m, rim_daily, icon_treat),
        "quest_daily_craft_2_items": _make_badge(bg_d, bg_m, rim_daily, icon_flask),
        "quest_daily_donate_30_materials": _make_badge(bg_d, bg_m, rim_daily, icon_crate),
        "quest_daily_deal_250_boss_damage": _make_badge(bg_d, bg_m, rim_daily, icon_titan),
        "quest_daily_donate_50_materials": _make_badge(bg_d, bg_m, rim_daily, icon_crate),
        "quest_daily_supply_chest": _make_badge(bg_d, bg_m, gold, icon_chest),
        "quest_onboarding_walk_whispering_woods": _make_badge(obg_d, obg_m, rim_onb, icon_steps),
        "quest_onboarding_equip_starter_pet": _make_badge(obg_d, obg_m, rim_onb, icon_egg),
        "quest_onboarding_hatch_egg": _make_badge(obg_d, obg_m, rim_onb, icon_sparkle),
        "quest_onboarding_craft_gear": _make_badge(obg_d, obg_m, rim_onb, icon_hammer),
        "quest_onboarding_donate_storehouse": _make_badge(obg_d, obg_m, rim_onb, icon_crate),
        "quest_onboarding_dispel_mist_hex": _make_badge(obg_d, obg_m, rim_onb, icon_compass),
        "quest_onboarding_send_expedition": _make_badge(obg_d, obg_m, rim_onb, icon_compass),
        "quest_onboarding_feed_favorite_treat": _make_badge(obg_d, obg_m, rim_onb, icon_treat),
        "quest_onboarding_damage_world_boss": _make_badge(obg_d, obg_m, rim_onb, icon_titan),
        "quest_onboarding_fuse_adult_pets": _make_badge(obg_d, obg_m, rim_onb, icon_sparkle),
    }
    return sprites


# ===========================================================================
# Catalog Audit Scanner & Main Generator
# ===========================================================================


def audit_expected_catalog_sprites(repo_root: Path) -> Dict[str, Tuple[int, int]]:
    """Parse Kotlin domain catalogs to verify every HasSprite resourceKey and dimensions."""
    catalog_dir = repo_root / "composeApp/src/commonMain/kotlin/com/kinhearth/domain/catalog"
    model_dir = repo_root / "composeApp/src/commonMain/kotlin/com/aimfirststudios/walkrpg/domain/model"

    expected: Dict[str, Tuple[int, int]] = {}

    # 1. Pets (14 species x 4 stages)
    pet_src = (catalog_dir / "PetSpeciesCatalog.kt").read_text(encoding="utf-8")
    species_keys = re.findall(r'speciesKey\s*=\s*"([a-z0-9_]+)"', pet_src)
    for sk in species_keys:
        for stage in ("egg", "adolescent", "teen", "adult"):
            expected[f"pet_{sk}_{stage}"] = (128, 32)

    # 2. Buildings (base + 3 visual tiers)
    bldg_src = (catalog_dir / "BuildingCatalog.kt").read_text(encoding="utf-8")
    bldg_keys = re.findall(r'dbKey\s*=\s*"([a-z0-9_]+)"', bldg_src)
    for bk in bldg_keys:
        expected[f"building_{bk}"] = (192, 48)
        for tier in ("outpost", "guildhall", "citadel"):
            expected[f"building_{bk}_{tier}"] = (192, 48)

    # 3. Homestead cabins & furniture
    home_src = (catalog_dir / "HomesteadCatalog.kt").read_text(encoding="utf-8")
    for tier in range(1, 6):
        expected[f"homestead_cabin_tier_{tier}"] = (96, 48)
    for fk in re.findall(r'dbKey\s*=\s*"([a-z0-9_]+)"', home_src):
        expected[f"homestead_furniture_{fk}"] = (64, 32)

    # 4. Items & Consumables & Equipment
    item_src = (model_dir / "ItemKey.kt").read_text(encoding="utf-8")
    for ik in re.findall(r'dbKey\s*=\s*"([a-z0-9_]+)"', item_src):
        expected[f"item_{ik}"] = (48, 24)
    cons_src = (catalog_dir / "ConsumableCatalog.kt").read_text(encoding="utf-8")
    for ck in re.findall(r'id\s*=\s*"([a-z0-9_]+)"', cons_src):
        expected[f"item_{ck}"] = (48, 24)
    equip_src = (catalog_dir / "EquipmentCatalog.kt").read_text(encoding="utf-8")
    for ek in re.findall(r'id\s*=\s*"([a-z0-9_]+)"', equip_src):
        expected[f"item_{ek}"] = (48, 24)

    # 5. Resource Nodes
    node_src = (catalog_dir / "ResourceNodeCatalog.kt").read_text(encoding="utf-8")
    for nk in re.findall(r'nodeKey\s*=\s*"([a-z0-9_]+)"', node_src):
        expected[nk] = (64, 32)

    # 6. Monsters & World Bosses
    mon_src = (catalog_dir / "MonsterCatalog.kt").read_text(encoding="utf-8")
    for mk in re.findall(r'monsterKey\s*=\s*"([a-z0-9_]+)"', mon_src):
        expected[f"enemy_{mk}"] = (128, 32)
    boss_src = (catalog_dir / "WorldBossCatalog.kt").read_text(encoding="utf-8")
    for wbk in re.findall(r'bossKey\s*=\s*"([a-z0-9_]+)"', boss_src):
        expected[f"boss_{wbk}"] = (192, 48)

    # 7. Achievements & Quests
    ach_src = (catalog_dir / "AchievementCatalog.kt").read_text(encoding="utf-8")
    for ak in re.findall(r'key\s*=\s*"([a-z0-9_]+)"', ach_src):
        expected[f"achievement_{ak}"] = (32, 32)

    daily_src = (catalog_dir / "DailyChallengeCatalog.kt").read_text(encoding="utf-8")
    for dk in re.findall(r'key\s*=\s*"([a-z0-9_]+)"', daily_src):
        expected[f"quest_daily_{dk}"] = (32, 32)
    expected["quest_daily_supply_chest"] = (32, 32)

    onb_src = (catalog_dir / "OnboardingCatalog.kt").read_text(encoding="utf-8")
    for ok in re.findall(r'key\s*=\s*"([a-z0-9_]+)"', onb_src):
        expected[f"quest_onboarding_{ok}"] = (32, 32)

    # 8. Village campfire & Hero sets
    expected["village_campfire"] = (128, 32)
    for hero_key in (
        "hero_idle", "hero_walk", "hero_act",
        "hero_boy_idle", "hero_boy_walk", "hero_boy_act",
        "hero_girl_idle", "hero_girl_walk", "hero_girl_act",
    ):
        expected[hero_key] = (128, 32)

    return expected


def build_all_missing_generators() -> Dict[str, PixelCanvas]:
    outputs: Dict[str, PixelCanvas] = {}

    # 1. Pets (56)
    for species in PET_THEMES:
        for stage in ("egg", "adolescent", "teen", "adult"):
            outputs[f"pet_{species}_{stage}"] = build_pet_stage(species, stage)

    # 2. Building tiers (15)
    for btype in BUILDING_PALETTES:
        for tier in ("outpost", "guildhall", "citadel"):
            outputs[f"building_{btype}_{tier}"] = build_building_tier(btype, tier)

    # 3. Homestead furniture (4)
    outputs["homestead_furniture_cozy_bed"] = build_furniture_cozy_bed()
    outputs["homestead_furniture_alchemist_shelf"] = build_furniture_alchemist_shelf()
    outputs["homestead_furniture_explorers_desk"] = build_furniture_explorers_desk()
    outputs["homestead_furniture_pet_cushion"] = build_furniture_pet_cushion()

    # 4. Items & consumables (12)
    item_builders: Dict[str, Callable[[PixelCanvas, int], None]] = {
        "item_oak_wood": draw_item_oak_wood,
        "item_river_stone": draw_item_river_stone,
        "item_sunberry": draw_item_sunberry,
        "item_scouting_points": draw_item_scouting_points,
        "item_sunberry_tart": draw_item_sunberry_tart,
        "item_amber_nectar_treat": draw_item_amber_nectar_treat,
        "item_ember_spice_biscuit": draw_item_ember_spice_biscuit,
        "item_frostmint_wafer": draw_item_frostmint_wafer,
        "item_starlight_honey_drop": draw_item_starlight_honey_drop,
        "item_healing_draught": draw_item_healing_draught,
        "item_greater_elixir": draw_item_greater_elixir,
        "item_trailblazers_stew": draw_item_trailblazers_stew,
    }
    for key, fn in item_builders.items():
        outputs[key] = _make_item_strip(fn)

    # 5. Missing resource nodes (2)
    outputs["node_crystal_vein"] = build_node_crystal_vein()
    outputs["node_frost_herb"] = build_node_frost_herb()

    # 6. Missing enemies (6)
    outputs["enemy_timber_wolf"] = build_enemy_wolf_or_hound(wolf=True)
    outputs["enemy_bogfang_hound"] = build_enemy_wolf_or_hound(wolf=False)
    outputs["enemy_bramble_sprite"] = build_enemy_bramble_sprite()
    outputs["enemy_pebble_golem"] = build_enemy_golem(prism=False)
    outputs["enemy_prism_golem"] = build_enemy_golem(prism=True)
    outputs["enemy_frostfang_stalker"] = build_enemy_frostfang_stalker()

    # 7. Achievements & Quests (27)
    outputs.update(build_achievement_sprites())
    outputs.update(build_quest_sprites())

    return outputs


def generate_and_verify(repo_root: Path) -> None:
    drawable_dir = repo_root / "composeApp/src/commonMain/composeResources/drawable"
    expected = audit_expected_catalog_sprites(repo_root)
    existing_before: Set[str] = {p.stem for p in drawable_dir.glob("*.png")}
    generated = build_all_missing_generators()

    missing_before = sorted(set(expected.keys()) - existing_before)
    print(f"[audit] Expected catalog sprites: {len(expected)}")
    print(f"[audit] Existing PNGs before run: {len(existing_before)}")
    print(f"[audit] Missing catalog sprites:  {len(missing_before)}")

    uncovered = sorted(set(missing_before) - set(generated.keys()))
    if uncovered:
        raise RuntimeError(f"Generator is missing builders for: {uncovered}")

    for key in sorted(generated.keys()):
        canvas = generated[key]
        if key in expected:
            exp_w, exp_h = expected[key]
            if (canvas.width, canvas.height) != (exp_w, exp_h):
                raise RuntimeError(
                    f"Dimension mismatch for {key}: got {canvas.width}x{canvas.height}, expected {exp_w}x{exp_h}"
                )
        target = drawable_dir / f"{key}.png"
        save_rgba_png(canvas, target)
        print(f"[gen] {target.relative_to(repo_root)} ({canvas.width}x{canvas.height})")

    # Post-generation verification of all expected PNGs
    existing_after: Set[str] = {p.stem for p in drawable_dir.glob("*.png")}
    still_missing = sorted(set(expected.keys()) - existing_after)
    if still_missing:
        raise RuntimeError(f"Still missing PNGs after generation: {still_missing}")

    if HAS_PILLOW:
        for key, (exp_w, exp_h) in sorted(expected.items()):
            path = drawable_dir / f"{key}.png"
            with PilImage.open(path) as im:
                if im.size != (exp_w, exp_h) or im.mode != "RGBA":
                    raise RuntimeError(
                        f"Verified PNG mismatch for {key}: size={im.size}, mode={im.mode}, expected=({exp_w}, {exp_h}) RGBA"
                    )

    print(f"[ok] All {len(expected)} catalog sprites verified in {drawable_dir.relative_to(repo_root)} (total PNGs on disk: {len(existing_after)}).")


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    generate_and_verify(root)
