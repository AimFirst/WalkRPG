#!/usr/bin/env python3
"""
Generate 2-frame horizontal pixel-art PNG sprite strips (48x24, 2 frames of 24x24)
for every equipment item in Kinhearth's EquipmentCatalog.

Uses Pillow (PIL.Image) when available and falls back to a zero-dependency
pure-Python 32-bit RGBA PNG encoder so it runs cleanly in any Python 3
environment.

Each sprite strip:
  - Frame 0 (0..23, 0..23): Crisp static equipment icon with 1px dark outline
  - Frame 1 (24..47, 0..23): Subtle metallic/arcane glint highlight + sparkle

Outputs into composeApp/src/commonMain/composeResources/drawable/item_<id>.png.
"""

from __future__ import annotations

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
        """Scanline fill for a crisp pixel polygon."""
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
        """Add a 1px crisp dark pixel outline around all opaque pixels."""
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
    """Draw a tiny 3x3 pixel-art star sparkle."""
    c.put(x, y, core)
    c.put(x - 1, y, wing)
    c.put(x + 1, y, wing)
    c.put(x, y - 1, wing)
    c.put(x, y + 1, wing)


# ---------------------------------------------------------------------------
# Weapons (diagonal bottom-left grip -> top-right head/tip)
# ---------------------------------------------------------------------------


def build_oak_club() -> PixelCanvas:
    wood_dark = hex_rgba("#52311A")
    wood_mid = hex_rgba("#7D4E2A")
    wood_hi = hex_rgba("#AC7240")
    grip_dark = hex_rgba("#3D2516")
    grip_wrap = hex_rgba("#C88A46")
    iron_dark = hex_rgba("#4A5866")
    iron_mid = hex_rgba("#7B8E9E")
    iron_hi = hex_rgba("#D6E4F0")
    spark = hex_rgba("#FFF5D1")

    base = PixelCanvas(24, 24)
    # Tapered hardwood club body (bottom-left grip -> thick top-right head)
    base.polygon([(4, 18), (6, 20), (19, 8), (15, 4)], wood_dark)
    base.polygon([(5, 17), (6, 19), (18, 8), (15, 5)], wood_mid)
    # Warm top-left wood highlight bevel + grain knot
    base.line(7, 15, 16, 6, wood_hi)
    base.line(12, 8, 15, 5, wood_hi)
    base.put(13, 10, wood_dark)
    base.put(16, 8, wood_dark)
    # Leather-wrapped grip + pommel
    base.rect(3, 18, 2, 2, grip_dark)
    base.line(5, 17, 7, 19, grip_wrap)
    base.line(6, 16, 8, 18, grip_dark)
    base.line(7, 15, 9, 17, grip_wrap)
    # Iron reinforcement band & studs near head
    base.line(12, 7, 16, 11, iron_dark)
    base.line(13, 6, 17, 10, iron_mid)
    base.put(13, 7, iron_hi)
    base.put(15, 9, iron_hi)
    base.put(17, 5, wood_hi)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Warm metallic glint across iron band + upper wood bevel
    f1.line(13, 6, 16, 9, iron_hi)
    f1.line(11, 11, 15, 7, wood_hi)
    glint_cross(f1, 18, 5, spark, wood_hi)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_flint_dagger() -> PixelCanvas:
    flint_dark = hex_rgba("#46505C")
    flint_mid = hex_rgba("#6E7C8C")
    flint_hi = hex_rgba("#A8B8C8")
    flint_edge = hex_rgba("#E4EEF7")
    guard_dark = hex_rgba("#7A5228")
    guard_mid = hex_rgba("#B88446")
    grip_dark = hex_rgba("#4A2C18")
    grip_mid = hex_rgba("#754829")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Tapered chipped flint blade pointing top-right
    base.polygon([(8, 13), (11, 16), (20, 4)], flint_dark)
    base.polygon([(9, 13), (11, 15), (19, 5)], flint_mid)
    # Knapped ridge & sharp upper edge
    base.line(10, 12, 18, 5, flint_hi)
    base.line(18, 5, 20, 4, flint_edge)
    base.put(13, 11, flint_dark)
    base.put(15, 9, flint_dark)
    # Bronze crossguard
    base.line(6, 12, 12, 18, guard_dark)
    base.line(7, 12, 12, 17, guard_mid)
    base.put(9, 14, flint_edge)
    # Antler/wood grip + pommel
    base.line(5, 19, 8, 16, grip_dark)
    base.line(5, 18, 8, 15, grip_mid)
    base.rect(3, 18, 2, 2, guard_mid)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Specular glint along razor edge
    f1.line(12, 11, 19, 4, flint_edge)
    glint_cross(f1, 19, 4, spark, flint_hi)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_sunfire_blade() -> PixelCanvas:
    blade_edge = hex_rgba("#FFE58F")
    blade_gold = hex_rgba("#F6B73C")
    blade_amber = hex_rgba("#D96B27")
    blade_core = hex_rgba("#FFF9DB")
    guard_dark = hex_rgba("#8C4A19")
    guard_gold = hex_rgba("#FFD166")
    ruby_dark = hex_rgba("#9E1F28")
    ruby_hi = hex_rgba("#FF595E")
    grip = hex_rgba("#4A251B")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Broad golden-amber sun blade
    base.polygon([(8, 13), (11, 16), (21, 5), (20, 3), (18, 4)], blade_amber)
    base.polygon([(9, 13), (11, 15), (20, 5), (19, 4)], blade_gold)
    base.line(10, 12, 19, 4, blade_edge)
    base.line(11, 13, 18, 6, blade_core)
    # Ornate winged golden crossguard
    base.line(6, 11, 13, 18, guard_dark)
    base.line(7, 11, 13, 17, guard_gold)
    base.put(6, 10, guard_gold)
    base.put(13, 18, guard_gold)
    # Hilt & crimson sun-gem pommel
    base.line(5, 18, 8, 15, grip)
    base.line(6, 19, 9, 16, grip)
    base.rect(3, 18, 3, 3, ruby_dark)
    base.put(4, 19, ruby_hi)
    base.put(10, 14, ruby_hi)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Blazing solar sweep + ember sparkle near blade tip
    f1.line(12, 12, 20, 4, blade_core)
    f1.put(10, 14, blade_core)
    glint_cross(f1, 19, 4, spark, blade_edge)
    f1.put(15, 3, blade_edge)
    f1.add_outline()
    return compose_strip([f0, f1])


# ---------------------------------------------------------------------------
# Armor / Cloaks (draped fantasy vests, cloaks & cuirasses)
# ---------------------------------------------------------------------------


def build_barkskin_vest() -> PixelCanvas:
    bark_dark = hex_rgba("#4F301B")
    bark_mid = hex_rgba("#764A2B")
    bark_hi = hex_rgba("#9E6840")
    moss_dark = hex_rgba("#275E38")
    moss_hi = hex_rgba("#52B368")
    belt_dark = hex_rgba("#382012")
    brass = hex_rgba("#E0A943")
    brass_hi = hex_rgba("#FFF0A6")

    base = PixelCanvas(24, 24)
    # Broad bark pauldrons & tapered vest torso
    base.polygon([(4, 6), (8, 4), (16, 4), (20, 6), (18, 11), (17, 19), (7, 19), (6, 11)], bark_dark)
    base.polygon([(5, 7), (8, 5), (16, 5), (19, 7), (17, 11), (16, 18), (8, 18), (7, 11)], bark_mid)
    # Collar V-notch
    base.rect(10, 4, 4, 2, TRANSPARENT)
    base.put(11, 6, TRANSPARENT)
    base.put(12, 6, TRANSPARENT)
    # Heartwood bark ribs & highlights
    base.rect(5, 6, 3, 3, bark_hi)
    base.rect(16, 6, 3, 3, bark_hi)
    base.line(9, 7, 9, 14, bark_hi)
    base.line(14, 7, 14, 14, bark_dark)
    base.line(11, 8, 11, 14, bark_dark)
    # Moss collar sprig
    base.rect(8, 5, 2, 2, moss_dark)
    base.put(8, 5, moss_hi)
    base.rect(14, 5, 2, 2, moss_dark)
    base.put(15, 5, moss_hi)
    # Belt & brass buckle
    base.rect(7, 15, 10, 2, belt_dark)
    base.rect(10, 14, 4, 3, brass)
    base.put(11, 15, brass_hi)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    f1.rect(10, 14, 4, 3, brass_hi)
    f1.line(6, 6, 8, 6, bark_hi)
    glint_cross(f1, 12, 15, brass_hi, brass)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_packweaver_cloak() -> PixelCanvas:
    cloak_dark = hex_rgba("#1C4D39")
    cloak_mid = hex_rgba("#2D7554")
    cloak_hi = hex_rgba("#4CA676")
    leather_dark = hex_rgba("#59351E")
    leather_mid = hex_rgba("#87522E")
    leather_hi = hex_rgba("#B87646")
    amber = hex_rgba("#F6B73C")
    amber_hi = hex_rgba("#FFF1A8")

    base = PixelCanvas(24, 24)
    # Hooded silhouette draping into wide scalloped cloak hem
    base.polygon([(9, 3), (15, 3), (17, 7), (19, 18), (15, 20), (12, 19), (9, 20), (5, 18), (7, 7)], cloak_dark)
    base.polygon([(10, 4), (14, 4), (16, 8), (18, 17), (14, 19), (10, 19), (6, 17), (8, 8)], cloak_mid)
    # Hood rim & inner shadow
    base.rect(10, 4, 4, 3, cloak_hi)
    base.rect(11, 5, 2, 2, cloak_dark)
    # Draped cloak folds
    base.line(8, 9, 7, 17, cloak_hi)
    base.line(15, 9, 16, 17, cloak_dark)
    base.line(12, 10, 12, 18, cloak_hi)
    # Amber throat clasp
    base.rect(11, 7, 2, 2, amber)
    base.put(11, 7, amber_hi)
    # Diagonal cross-strap + twin harvest satchels
    base.line(8, 8, 16, 15, leather_dark)
    base.rect(6, 13, 4, 4, leather_dark)
    base.rect(7, 14, 2, 2, leather_mid)
    base.put(7, 14, leather_hi)
    base.rect(14, 13, 4, 4, leather_dark)
    base.rect(15, 14, 2, 2, leather_mid)
    base.put(15, 14, leather_hi)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    f1.rect(11, 7, 2, 2, amber_hi)
    f1.line(8, 10, 7, 15, cloak_hi)
    glint_cross(f1, 12, 7, amber_hi, amber)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_stoneguard_plate() -> PixelCanvas:
    steel_dark = hex_rgba("#3D4B59")
    steel_mid = hex_rgba("#677C8F")
    steel_hi = hex_rgba("#A3B8CC")
    steel_edge = hex_rgba("#E1EDF7")
    cyan_dark = hex_rgba("#238FA8")
    cyan_hi = hex_rgba("#8CF4FF")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Heavy stone & steel cuirass with broad pauldrons and faulds
    base.polygon([(3, 6), (8, 4), (16, 4), (21, 6), (19, 11), (17, 19), (7, 19), (5, 11)], steel_dark)
    base.polygon([(4, 7), (8, 5), (16, 5), (20, 7), (18, 11), (16, 18), (8, 18), (6, 11)], steel_mid)
    # Collar cutout
    base.rect(10, 4, 4, 2, TRANSPARENT)
    # Pauldron ridges
    base.rect(4, 6, 4, 3, steel_hi)
    base.rect(16, 6, 4, 3, steel_hi)
    base.put(5, 6, steel_edge)
    base.put(17, 6, steel_edge)
    # Chest bevel & articulated waist faulds
    base.line(8, 7, 15, 7, steel_hi)
    base.rect(8, 15, 8, 1, steel_dark)
    base.rect(8, 17, 8, 1, steel_dark)
    # Embedded cyan mineral core emblem
    base.rect(10, 9, 4, 4, cyan_dark)
    base.rect(11, 10, 2, 2, cyan_hi)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Diagonal steel sheen + pulsing mineral core
    f1.line(8, 8, 14, 14, steel_edge)
    f1.rect(10, 9, 4, 4, cyan_hi)
    glint_cross(f1, 12, 11, spark, cyan_hi)
    f1.add_outline()
    return compose_strip([f0, f1])


# ---------------------------------------------------------------------------
# Boots (side profile facing right)
# ---------------------------------------------------------------------------


def build_swiftleaf_boots() -> PixelCanvas:
    leather_dark = hex_rgba("#5A341C")
    leather_mid = hex_rgba("#87512E")
    leather_hi = hex_rgba("#B67546")
    sole = hex_rgba("#382012")
    leaf_dark = hex_rgba("#1E5C34")
    leaf_mid = hex_rgba("#389652")
    leaf_hi = hex_rgba("#7AE07A")
    spark = hex_rgba("#E8FFD9")

    base = PixelCanvas(24, 24)
    # Boot shaft + angled vamp & toe facing right
    base.polygon([(6, 6), (13, 6), (13, 14), (19, 16), (19, 19), (6, 19)], leather_dark)
    base.polygon([(7, 7), (12, 7), (12, 15), (18, 16), (18, 18), (7, 18)], leather_mid)
    # Turned leaf-green cuff + sweeping leaf plume
    base.rect(5, 5, 9, 4, leaf_dark)
    base.rect(6, 6, 7, 2, leaf_mid)
    base.polygon([(4, 6), (6, 4), (7, 7), (5, 9)], leaf_hi)
    base.put(3, 5, leaf_mid)
    # Toe highlight + sturdy sole
    base.rect(13, 16, 4, 1, leather_hi)
    base.rect(8, 10, 2, 4, leather_hi)
    base.rect(6, 18, 13, 2, sole)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    f1.rect(6, 6, 6, 2, leaf_hi)
    f1.rect(14, 16, 4, 1, leather_hi)
    glint_cross(f1, 5, 5, spark, leaf_hi)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_ironshod_greaves() -> PixelCanvas:
    steel_dark = hex_rgba("#384552")
    steel_mid = hex_rgba("#627687")
    steel_hi = hex_rgba("#9CB2C4")
    steel_edge = hex_rgba("#E1EEF7")
    bronze = hex_rgba("#C88D44")
    sole = hex_rgba("#232B33")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Armored greave & sabaton facing right
    base.polygon([(6, 5), (13, 5), (13, 14), (19, 16), (19, 19), (6, 19)], steel_dark)
    base.polygon([(7, 6), (12, 6), (12, 15), (18, 16), (18, 18), (7, 18)], steel_mid)
    # Articulated knee cop & shin ridge
    base.rect(10, 4, 4, 4, steel_hi)
    base.put(12, 5, steel_edge)
    base.line(10, 8, 10, 15, steel_hi)
    # Segmented sabaton toe plates
    base.line(14, 15, 14, 18, steel_dark)
    base.line(16, 16, 16, 18, steel_dark)
    base.rect(15, 16, 2, 1, steel_hi)
    # Bronze rivets & heavy sole
    base.put(7, 7, bronze)
    base.put(7, 13, bronze)
    base.rect(6, 18, 13, 2, sole)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Sharp metallic sheen across shin + knee
    f1.line(8, 8, 12, 12, steel_edge)
    f1.line(9, 13, 14, 17, steel_edge)
    glint_cross(f1, 13, 5, spark, steel_edge)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_windstrider_sandals() -> PixelCanvas:
    astral_dark = hex_rgba("#3E2866")
    astral_mid = hex_rgba("#6A46A8")
    astral_hi = hex_rgba("#9E77E0")
    gold = hex_rgba("#FFD166")
    gold_hi = hex_rgba("#FFF3B0")
    wing_mid = hex_rgba("#7BE0FF")
    wing_hi = hex_rgba("#EDFCFF")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Enchanted sandal-boot body facing right
    base.polygon([(7, 8), (13, 8), (13, 15), (19, 16), (19, 19), (7, 19)], astral_dark)
    base.polygon([(8, 9), (12, 9), (12, 16), (18, 17), (18, 18), (8, 18)], astral_mid)
    # Golden sole, toe strap & ankle band
    base.rect(7, 18, 12, 2, gold)
    base.rect(14, 16, 3, 2, gold)
    base.rect(8, 9, 5, 2, gold)
    base.put(10, 9, gold_hi)
    # Criss-cross astral lacing
    base.put(9, 12, astral_hi)
    base.put(11, 13, astral_hi)
    base.put(9, 14, astral_hi)
    # Flaring feathered ankle wing sweeping top-left
    base.polygon([(3, 4), (7, 5), (9, 10), (7, 12), (4, 9)], wing_mid)
    base.line(4, 5, 8, 9, wing_hi)
    base.line(4, 7, 7, 10, wing_hi)
    base.put(3, 4, wing_hi)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    f1.polygon([(3, 4), (7, 5), (8, 9), (4, 8)], wing_hi)
    f1.rect(9, 9, 3, 1, gold_hi)
    glint_cross(f1, 4, 4, spark, wing_hi)
    f1.add_outline()
    return compose_strip([f0, f1])


# ---------------------------------------------------------------------------
# Accessories / Relics
# ---------------------------------------------------------------------------


def build_beastcaller_bell() -> PixelCanvas:
    bronze_dark = hex_rgba("#7A4A1D")
    bronze_mid = hex_rgba("#C27E35")
    bronze_hi = hex_rgba("#F6C365")
    bronze_shine = hex_rgba("#FFF5B8")
    cord_dark = hex_rgba("#245C3B")
    cord_hi = hex_rgba("#4EA36A")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Emerald hanging cord loop at top
    base.oval(11.5, 5.5, 2.5, 2.2, cord_dark)
    base.oval(11.5, 5.5, 1.3, 1.1, TRANSPARENT)
    base.put(10, 4, cord_hi)
    # Bell dome & flared rim
    base.polygon([(9, 7), (14, 7), (16, 12), (18, 16), (5, 16), (7, 12)], bronze_dark)
    base.polygon([(10, 8), (13, 8), (15, 12), (17, 15), (6, 15), (8, 12)], bronze_mid)
    # Embossed band + gleaming left highlight
    base.rect(7, 12, 9, 1, bronze_dark)
    base.line(9, 9, 7, 14, bronze_hi)
    base.line(10, 8, 9, 11, bronze_hi)
    base.rect(6, 15, 11, 1, bronze_hi)
    # Golden clapper ball
    base.rect(10, 17, 3, 2, bronze_dark)
    base.put(11, 17, bronze_hi)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Chime sheen + sparkle on bell rim
    f1.line(9, 8, 8, 14, bronze_shine)
    f1.put(11, 17, bronze_shine)
    glint_cross(f1, 16, 14, spark, bronze_shine)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_wayfinder_lantern() -> PixelCanvas:
    iron_dark = hex_rgba("#303B45")
    iron_mid = hex_rgba("#586A78")
    brass = hex_rgba("#D49B3E")
    brass_hi = hex_rgba("#FFE58F")
    glass = hex_rgba("#2B5E52")
    glow_outer = hex_rgba("#4AD683")
    glow_mid = hex_rgba("#FFD166")
    glow_core = hex_rgba("#FFFDE0")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Top carrying ring
    base.oval(11.5, 4.5, 2.2, 1.8, iron_mid)
    base.oval(11.5, 4.5, 1.0, 0.8, TRANSPARENT)
    # Peaked lantern cap
    base.polygon([(7, 8), (16, 8), (14, 6), (9, 6)], iron_dark)
    base.rect(8, 7, 7, 1, brass)
    # Glass chamber + iron frame pillars
    base.rect(7, 8, 9, 9, iron_dark)
    base.rect(8, 9, 7, 7, glass)
    base.rect(7, 8, 1, 9, iron_mid)
    base.rect(15, 8, 1, 9, iron_mid)
    # Glowmoss beacon flame inside
    base.oval(11.5, 12.5, 2.5, 2.6, glow_outer)
    base.rect(10, 11, 3, 3, glow_mid)
    base.rect(11, 11, 1, 2, glow_core)
    # Sturdy base
    base.rect(6, 17, 11, 2, iron_dark)
    base.rect(7, 17, 9, 1, brass)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Intensified beacon flare + glass glint
    f1.oval(11.5, 12.5, 3.0, 3.0, glow_outer)
    f1.rect(10, 11, 3, 3, glow_core)
    f1.put(8, 9, brass_hi)
    glint_cross(f1, 14, 10, spark, glow_mid)
    f1.add_outline()
    return compose_strip([f0, f1])


def build_hearthstone_charm() -> PixelCanvas:
    gold_dark = hex_rgba("#8F5E1E")
    gold_mid = hex_rgba("#E0A83E")
    gold_hi = hex_rgba("#FFF0A6")
    stone_dark = hex_rgba("#2B313B")
    stone_mid = hex_rgba("#465161")
    stone_hi = hex_rgba("#6E7D91")
    ember_outer = hex_rgba("#E85D2A")
    ember_mid = hex_rgba("#FFA73B")
    ember_core = hex_rgba("#FFF5B8")
    spark = hex_rgba("#FFFFFF")

    base = PixelCanvas(24, 24)
    # Golden neck chain arch
    base.line(8, 4, 10, 7, gold_mid)
    base.line(15, 4, 13, 7, gold_mid)
    base.line(9, 3, 14, 3, gold_dark)
    base.put(10, 3, gold_hi)
    base.put(13, 3, gold_hi)
    base.rect(11, 6, 2, 2, gold_hi)
    # Carved basalt diamond rune stone
    base.polygon([(11, 7), (12, 7), (18, 13), (12, 19), (11, 19), (5, 13)], stone_dark)
    base.polygon([(11, 8), (12, 8), (16, 13), (12, 18), (11, 18), (7, 13)], stone_mid)
    base.line(8, 12, 11, 9, stone_hi)
    # Gold bezel prongs at cardinal points
    base.rect(10, 7, 3, 1, gold_mid)
    base.rect(10, 18, 3, 1, gold_mid)
    base.rect(5, 12, 1, 3, gold_mid)
    base.rect(17, 12, 1, 3, gold_mid)
    # Glowing carved ember hearth rune
    base.oval(11.5, 13.0, 2.2, 2.5, ember_outer)
    base.rect(11, 11, 2, 4, ember_mid)
    base.rect(10, 13, 4, 1, ember_mid)
    base.rect(11, 12, 2, 2, ember_core)

    f0 = base.copy()
    f0.add_outline()

    f1 = base.copy()
    # Pulsing ember rune + bezel glint
    f1.oval(11.5, 13.0, 2.8, 3.0, ember_mid)
    f1.rect(11, 12, 2, 2, ember_core)
    f1.put(11, 7, gold_hi)
    glint_cross(f1, 16, 11, spark, gold_hi)
    f1.add_outline()
    return compose_strip([f0, f1])


BUILDERS: Dict[str, Callable[[], PixelCanvas]] = {
    "item_oak_club": build_oak_club,
    "item_flint_dagger": build_flint_dagger,
    "item_sunfire_blade": build_sunfire_blade,
    "item_swiftleaf_boots": build_swiftleaf_boots,
    "item_ironshod_greaves": build_ironshod_greaves,
    "item_windstrider_sandals": build_windstrider_sandals,
    "item_barkskin_vest": build_barkskin_vest,
    "item_packweaver_cloak": build_packweaver_cloak,
    "item_stoneguard_plate": build_stoneguard_plate,
    "item_beastcaller_bell": build_beastcaller_bell,
    "item_wayfinder_lantern": build_wayfinder_lantern,
    "item_hearthstone_charm": build_hearthstone_charm,
}


def parse_catalog_resource_keys(catalog_path: Path) -> Set[str]:
    content = catalog_path.read_text(encoding="utf-8")
    ids = re.findall(r'id\s*=\s*"([a-z0-9_]+)"', content)
    return {f"item_{item_id}" for item_id in ids}


def generate_all(repo_root: Path) -> None:
    catalog_path = repo_root / "composeApp/src/commonMain/kotlin/com/kinhearth/domain/catalog/EquipmentCatalog.kt"
    expected_keys = parse_catalog_resource_keys(catalog_path)
    builder_keys = set(BUILDERS.keys())

    missing = sorted(expected_keys - builder_keys)
    extra = sorted(builder_keys - expected_keys)
    if missing or extra:
        raise RuntimeError(
            f"Equipment sprite key mismatch! missing={missing}, extra={extra}"
        )

    drawable_dir = repo_root / "composeApp/src/commonMain/composeResources/drawable"
    for resource_key in sorted(BUILDERS.keys()):
        canvas = BUILDERS[resource_key]()
        if canvas.width != 48 or canvas.height != 24:
            raise RuntimeError(
                f"Expected 48x24 strip for {resource_key}, got {canvas.width}x{canvas.height}"
            )
        target = drawable_dir / f"{resource_key}.png"
        save_rgba_png(canvas, target)
        print(f"[gen] {target.relative_to(repo_root)} ({canvas.width}x{canvas.height})")


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    generate_all(root)
