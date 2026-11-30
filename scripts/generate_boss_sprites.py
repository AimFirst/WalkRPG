#!/usr/bin/env python3
"""
Generate 4-frame horizontal pixel-art PNG sprite strips (192x48, 4 frames of 48x48)
for all Weekly World Bosses in Kinhearth's WorldBossCatalog.

Uses Pillow (PIL.Image) when available and falls back to a zero-dependency
pure-Python 32-bit RGBA PNG encoder so it runs cleanly in any Python 3
environment.

Outputs into composeApp/src/commonMain/composeResources/drawable/:
  - boss_blightbark_treant.png (192x48, 4 frames)
  - boss_magma_wyrm.png (192x48, 4 frames)
  - boss_frostbound_leviathan.png (192x48, 4 frames)
  - boss_obsidian_colossus.png (192x48, 4 frames)
  - boss_astral_eclipse_owl.png (192x48, 4 frames)
"""

from __future__ import annotations

import struct
import zlib
from pathlib import Path
from typing import List, Sequence, Tuple

try:
    from PIL import Image as PilImage  # type: ignore

    HAS_PILLOW = True
except ImportError:
    PilImage = None
    HAS_PILLOW = False

RGBA = Tuple[int, int, int, int]
TRANSPARENT: RGBA = (0, 0, 0, 0)


def hex_rgba(hex_str: str, alpha: int = 255) -> RGBA:
    s = hex_str.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), alpha)


class PixelCanvas:
    """Lightweight 2D RGBA pixel buffer for crisp pixel-art sprite frames."""

    def __init__(self, width: int, height: int) -> None:
        self.width = width
        self.height = height
        self.data = bytearray(width * height * 4)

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
                    x_int = x0 + (y - y0) * (x1 - x0) / (y1 - y0)
                    intersections.append(x_int)
            intersections.sort()
            for j in range(0, len(intersections) - 1, 2):
                x_start = int(round(intersections[j]))
                x_end = int(round(intersections[j + 1]))
                for x in range(x_start, x_end + 1):
                    self.put(x, y, color)

    def add_outline(self, outline_color: RGBA) -> None:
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
    fw = frames[0].width
    fh = frames[0].height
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


OUTLINE = hex_rgba("#12171D")


# ---------------------------------------------------------------------------
# 1. Blightbark Treant (192x48 = 4 frames of 48x48, MOSS)
# ---------------------------------------------------------------------------

def build_boss_blightbark_treant() -> PixelCanvas:
    bark_shadow = hex_rgba("#2B1A12")
    bark_dark = hex_rgba("#4A2E1E")
    bark_mid = hex_rgba("#6E462C")
    bark_hi = hex_rgba("#966541")
    moss_dark = hex_rgba("#1D5236")
    moss_mid = hex_rgba("#30854E")
    moss_hi = hex_rgba("#5CBF70")
    blight_purple = hex_rgba("#9B4DCA")
    blight_hi = hex_rgba("#D18BFF")
    amber_glow = hex_rgba("#FF9E2C")
    amber_core = hex_rgba("#FFF2A6")

    frames: List[PixelCanvas] = []
    poses = [
        (0, 0, 0),
        (-1, -1, 1),
        (-1, 0, 2),
        (0, 1, 1),
    ]
    for idx, (body_dy, arm_dy, glow_phase) in enumerate(poses):
        c = PixelCanvas(48, 48)
        by = body_dy

        # Massive gnarled root base grounded at y=45
        c.rect(13, 37, 22, 8, bark_shadow)
        c.rect(10, 41, 28, 4, bark_dark)
        c.rect(15, 35, 18, 9, bark_dark)
        c.rect(17, 35, 14, 8, bark_mid)
        c.rect(12, 40, 5, 3, moss_dark)
        c.rect(31, 40, 5, 3, moss_dark)

        # Towering ancient trunk with bark grain highlights
        c.rect(15, 15 + by, 18, 22, bark_dark)
        c.rect(17, 16 + by, 14, 20, bark_mid)
        c.rect(19, 17 + by, 5, 18, bark_hi)
        c.rect(28, 18 + by, 2, 15, bark_shadow)

        # Crown of elderwood foliage & mossy overhangs
        c.oval(24.0, 11.5 + by, 14.0, 7.5, moss_dark)
        c.oval(14.5, 13.5 + by, 6.5, 5.0, moss_dark)
        c.oval(33.5, 13.5 + by, 6.5, 5.0, moss_dark)
        c.oval(24.0, 10.5 + by, 12.0, 6.0, moss_mid)
        c.oval(22.0, 8.5 + by, 7.5, 3.5, moss_hi)
        # Hanging moss tendrils
        c.rect(12, 17 + by, 2, 3, moss_mid)
        c.rect(34, 17 + by, 2, 3, moss_mid)

        # Antler-like deadwood horns
        c.line(15, 7 + by, 10, 2 + by, bark_mid)
        c.line(16, 7 + by, 11, 3 + by, bark_hi)
        c.line(32, 7 + by, 37, 2 + by, bark_mid)
        c.line(31, 7 + by, 36, 3 + by, bark_hi)

        # Twisted reaching arms with clawed tips
        c.rect(7, 20 + by + arm_dy, 8, 5, bark_dark)
        c.rect(8, 21 + by + arm_dy, 7, 3, bark_mid)
        c.rect(5, 23 + by + arm_dy, 5, 9, bark_dark)
        c.rect(6, 24 + by + arm_dy, 3, 7, bark_mid)
        c.put(5, 32 + by + arm_dy, bark_hi)
        c.put(8, 32 + by + arm_dy, bark_hi)

        c.rect(33, 20 + by - arm_dy, 8, 5, bark_dark)
        c.rect(33, 21 + by - arm_dy, 7, 3, bark_mid)
        c.rect(38, 23 + by - arm_dy, 5, 9, bark_dark)
        c.rect(39, 24 + by - arm_dy, 3, 7, bark_mid)
        c.put(39, 32 + by - arm_dy, bark_hi)
        c.put(42, 32 + by - arm_dy, bark_hi)

        # Corrupted blight-thorns
        for tx, ty in ((12, 16), (34, 16), (16, 31), (30, 31)):
            c.rect(tx, ty + by, 2, 2, blight_purple)
            if glow_phase >= 1:
                c.put(tx, ty + by, blight_hi)

        # Glowing amber eyes & pulsing heartwood core
        c.rect(19, 20 + by, 3, 2, amber_glow)
        c.rect(26, 20 + by, 3, 2, amber_glow)
        c.put(20 + (1 if glow_phase == 2 else 0), 20 + by, amber_core)
        c.put(27 + (1 if glow_phase == 2 else 0), 20 + by, amber_core)

        core_r = 2.7 if glow_phase == 2 else (2.3 if glow_phase == 1 else 2.0)
        c.oval(23.5, 28.5 + by, core_r + 1.1, core_r + 1.1, amber_glow)
        c.oval(23.5, 28.5 + by, core_r, core_r, amber_core)

        c.add_outline(OUTLINE)

        # Floating moss leaves & spore motes outside outline
        leaf_coords = [
            ((5, 13), (41, 14)),
            ((4, 15), (42, 12)),
            ((6, 17), (40, 10)),
            ((5, 19), (41, 16)),
        ][idx]
        lx, ly = leaf_coords[0]
        sx, sy = leaf_coords[1]
        c.rect(lx, ly, 2, 1, moss_hi)
        c.put(sx, sy, amber_core)
        c.put(sx - 1, sy + 1, blight_hi)

        frames.append(c)
    return compose_strip(frames)


# ---------------------------------------------------------------------------
# 2. Magma Wyrm (192x48 = 4 frames of 48x48, FLAME)
# ---------------------------------------------------------------------------

def build_boss_magma_wyrm() -> PixelCanvas:
    scale_shadow = hex_rgba("#381115")
    scale_dark = hex_rgba("#6E1B1E")
    scale_mid = hex_rgba("#B53124")
    scale_hi = hex_rgba("#E35E32")
    belly_dark = hex_rgba("#B0671B")
    belly_gold = hex_rgba("#F2A93B")
    horn_dark = hex_rgba("#2B2129")
    horn_hi = hex_rgba("#69535E")
    lava_red = hex_rgba("#FF4D1C")
    lava_gold = hex_rgba("#FFB732")
    lava_core = hex_rgba("#FFF5B8")

    frames: List[PixelCanvas] = []
    # (head_dy, head_dx, coil_dx, glow_phase)
    poses = [
        (0, 0, 0, 0),
        (-1, -1, 1, 1),
        (-2, 0, 0, 2),
        (-1, 1, -1, 1),
    ]
    for idx, (hdy, hdx, cdx, glow_phase) in enumerate(poses):
        c = PixelCanvas(48, 48)
        bright = lava_core if glow_phase == 2 else (lava_gold if glow_phase == 1 else lava_red)

        # Grounded serpentine tail & lower coils (y=32..45)
        c.oval(24.0 + cdx, 38.5, 15.5, 6.5, scale_shadow)
        c.oval(24.0 + cdx, 37.5, 14.5, 5.5, scale_dark)
        c.oval(23.5 + cdx, 36.0, 12.5, 4.0, scale_mid)
        # Spiked tail tip curving right
        c.polygon([(36 + cdx, 36), (43, 30 - hdy), (41, 38)], scale_dark)
        c.line(38 + cdx, 35, 42, 31 - hdy, scale_hi)
        c.put(43, 30 - hdy, bright)

        # Golden belly scales along lower coil
        for bx in range(13, 33, 3):
            c.rect(bx + cdx, 39, 2, 3, belly_dark)
            c.rect(bx + cdx, 39, 2, 2, belly_gold)

        # Mid-body rising S-curve & dorsal flame spines
        c.oval(28.0 + cdx, 28.5, 8.5, 7.5, scale_dark)
        c.oval(27.5 + cdx, 28.0, 7.0, 6.0, scale_mid)
        c.oval(25.5 + cdx, 26.5, 4.0, 3.5, scale_hi)

        # Dorsal molten ridge spikes along spine
        for sp_x, sp_y in ((33 + cdx, 23), (35 + cdx, 27), (35 + cdx, 31)):
            c.polygon([(sp_x, sp_y), (sp_x + 4, sp_y - 2), (sp_x + 1, sp_y + 3)], scale_dark)
            c.put(sp_x + 2, sp_y - 1, bright)

        # Glowing lava chest fissures between scales
        c.line(22 + cdx, 27, 26 + cdx, 31, lava_red)
        c.line(23 + cdx, 27, 26 + cdx, 30, bright)
        c.rect(18 + cdx, 34, 4, 2, lava_red)
        c.rect(19 + cdx, 34, 2, 1, bright)

        # Powerful arched neck & horned wyrm head (facing left-center)
        hx = 18 + hdx
        hy = 15 + hdy
        c.oval(hx + 4, hy + 7, 6.5, 6.5, scale_dark)
        c.oval(hx + 3, hy + 6, 5.0, 5.5, scale_mid)
        c.rect(hx + 1, hy + 6, 3, 7, belly_gold)

        # Swept obsidian-crimson horns
        c.polygon([(hx + 2, hy - 2), (hx + 9, hy - 9), (hx + 6, hy + 1)], horn_dark)
        c.line(hx + 4, hy - 3, hx + 8, hy - 8, horn_hi)
        c.polygon([(hx - 2, hy - 1), (hx + 3, hy - 7), (hx + 1, hy + 1)], horn_dark)

        # Wyrm head & snout
        c.oval(hx, hy + 1, 8.0, 5.5, scale_dark)
        c.oval(hx, hy, 7.0, 4.5, scale_mid)
        c.rect(hx - 9, hy - 1, 8, 4, scale_mid)
        c.rect(hx - 9, hy - 1, 6, 2, scale_hi)
        # Open fiery lower jaw
        c.rect(hx - 8, hy + 4, 7, 2, scale_dark)
        c.rect(hx - 7, hy + 2, 5, 2, bright)
        c.put(hx - 8, hy + 2, lava_core)

        # Glowing molten eye & brow ridge
        c.rect(hx - 3, hy - 1, 3, 2, lava_gold)
        c.put(hx - 2, hy - 1, lava_core)
        c.rect(hx - 4, hy - 3, 5, 1, scale_hi)

        # Molten chest core orb pulsing at base of neck
        c.oval(21 + hdx, 24 + hdy, 2.5, 2.5, lava_red)
        c.oval(21 + hdx, 24 + hdy, 1.5, 1.5, bright)

        c.add_outline(OUTLINE)

        # Rising floating embers (unoutlined bright sparks)
        ember_positions = [
            ((8, 12), (38, 17), (14, 6)),
            ((7, 10), (39, 14), (15, 4)),
            ((9, 8), (37, 11), (13, 3)),
            ((8, 11), (38, 15), (14, 5)),
        ][idx]
        for ex, ey in ember_positions:
            c.put(ex, ey, lava_gold)
            c.put(ex, ey - 1, lava_core if glow_phase >= 1 else lava_red)

        frames.append(c)
    return compose_strip(frames)


# ---------------------------------------------------------------------------
# 3. Frostbound Leviathan (192x48 = 4 frames of 48x48, FROST)
# ---------------------------------------------------------------------------

def build_boss_frostbound_leviathan() -> PixelCanvas:
    abyss_dark = hex_rgba("#122B4A")
    sea_dark = hex_rgba("#1E4E79")
    sea_mid = hex_rgba("#327EB3")
    sea_hi = hex_rgba("#64B5E6")
    belly_ice = hex_rgba("#BFE9FA")
    belly_shade = hex_rgba("#7CB7D9")
    crystal_dark = hex_rgba("#2F96C9")
    crystal_mid = hex_rgba("#6EE2FF")
    crystal_core = hex_rgba("#F0FDFF")

    frames: List[PixelCanvas] = []
    # (head_dy, fin_dy, crest_dx, glow_phase)
    poses = [
        (0, 0, 0, 0),
        (-1, -1, 1, 1),
        (-1, 1, 0, 2),
        (0, 0, -1, 1),
    ]
    for idx, (hdy, fdy, cdx, glow_phase) in enumerate(poses):
        c = PixelCanvas(48, 48)
        ice_glow = crystal_core if glow_phase == 2 else crystal_mid

        # Frosted wave base & coiled Leviathan lower body (y=34..45)
        c.oval(24.0, 39.5, 17.0, 5.5, abyss_dark)
        c.oval(24.0, 38.0, 15.5, 5.0, sea_dark)
        c.oval(23.0, 36.5, 12.5, 3.5, sea_mid)
        # Ice-plated ventral ridges
        for vx in range(12, 34, 4):
            c.rect(vx, 39, 3, 3, belly_shade)
            c.rect(vx, 39, 3, 2, belly_ice)

        # Sweeping crystalline tail fin on right
        c.polygon([(35, 36), (43, 27 + fdy), (41, 35), (44, 38), (37, 40)], sea_dark)
        c.line(37, 36, 42, 28 + fdy, crystal_mid)
        c.line(38, 37, 43, 37, sea_hi)

        # Arched dorsal body & jagged glacier crest spines
        c.oval(26.5 + cdx, 26.5, 9.5, 8.5, abyss_dark)
        c.oval(26.0 + cdx, 26.0, 8.0, 7.5, sea_dark)
        c.oval(24.5 + cdx, 25.0, 5.5, 5.5, sea_mid)
        c.oval(22.0 + cdx, 23.0, 3.0, 3.0, sea_hi)

        # Jagged dorsal ice-crystal spines
        for sp_x, sp_y in ((30 + cdx, 17), (33 + cdx, 22), (34 + cdx, 28)):
            c.polygon([(sp_x, sp_y), (sp_x + 6, sp_y - 3), (sp_x + 2, sp_y + 3)], crystal_dark)
            c.line(sp_x + 1, sp_y, sp_x + 5, sp_y - 2, ice_glow)

        # Glowing glacial heart crystal on chest
        c.polygon([(20 + cdx, 23), (23 + cdx, 26), (20 + cdx, 30), (17 + cdx, 26)], crystal_dark)
        c.rect(19 + cdx, 25, 2, 3, ice_glow)

        # Leviathan head, swept frost horns, and icy beard/fin
        hx = 17
        hy = 15 + hdy
        c.oval(hx + 4, hy + 6, 6.0, 6.0, sea_dark)
        c.oval(hx + 3, hy + 5, 4.5, 5.0, sea_mid)
        c.rect(hx + 1, hy + 5, 3, 6, belly_ice)

        # Crown of twin swept glacial horns
        c.polygon([(hx + 1, hy - 2), (hx + 10, hy - 10), (hx + 6, hy + 1)], crystal_dark)
        c.line(hx + 2, hy - 2, hx + 9, hy - 9, ice_glow)
        c.polygon([(hx - 3, hy - 1), (hx + 4, hy - 8), (hx + 1, hy)], sea_mid)
        c.line(hx - 2, hy - 1, hx + 3, hy - 7, crystal_mid)

        # Head & armored icy snout
        c.oval(hx, hy + 1, 7.5, 5.0, abyss_dark)
        c.oval(hx, hy, 6.5, 4.2, sea_mid)
        c.rect(hx - 9, hy - 2, 8, 4, sea_mid)
        c.rect(hx - 9, hy - 2, 6, 2, sea_hi)
        # Jagged frost jaw & icicle fangs
        c.rect(hx - 8, hy + 3, 7, 2, sea_dark)
        c.put(hx - 7, hy + 2, crystal_core)
        c.put(hx - 4, hy + 2, crystal_core)

        # Cheek ice-fin
        c.polygon([(hx + 3, hy + 1), (hx + 9, hy + 4), (hx + 4, hy + 5)], crystal_dark)
        c.put(hx + 7, hy + 4, crystal_mid)

        # Piercing glowing cyan eye
        c.rect(hx - 3, hy - 1, 3, 2, crystal_mid)
        c.put(hx - 2, hy - 1, crystal_core)

        c.add_outline(OUTLINE)

        # Floating frost shards & mist motes
        shard_coords = [
            ((6, 13), (38, 12), (9, 25)),
            ((5, 11), (39, 14), (8, 23)),
            ((7, 10), (40, 11), (10, 22)),
            ((6, 12), (38, 13), (9, 24)),
        ][idx]
        for fx, fy in shard_coords:
            c.put(fx, fy, crystal_mid)
            c.put(fx, fy - 1, crystal_core)

        frames.append(c)
    return compose_strip(frames)


# ---------------------------------------------------------------------------
# 4. Obsidian Colossus (192x48 = 4 frames of 48x48, STONE)
# ---------------------------------------------------------------------------

def build_boss_obsidian_colossus() -> PixelCanvas:
    basalt_void = hex_rgba("#1A1B26")
    basalt_dark = hex_rgba("#2D3042")
    basalt_mid = hex_rgba("#4A5068")
    basalt_hi = hex_rgba("#76819E")
    plate_edge = hex_rgba("#9EABC4")
    rune_amber = hex_rgba("#F59E0B")
    rune_bright = hex_rgba("#FDE68A")
    rune_deep = hex_rgba("#C2410C")

    frames: List[PixelCanvas] = []
    # (body_dy, left_fist_dy, right_fist_dy, glow_phase)
    poses = [
        (0, 0, 0, 0),
        (-1, -1, 1, 1),
        (-1, 0, 0, 2),
        (0, 1, -1, 1),
    ]
    for idx, (by, ldy, rdy, glow_phase) in enumerate(poses):
        c = PixelCanvas(48, 48)
        rune_main = rune_bright if glow_phase == 2 else rune_amber

        # Heavy monolith legs grounded at y=45
        c.rect(14, 34, 7, 11, basalt_void)
        c.rect(15, 35, 5, 9, basalt_dark)
        c.rect(16, 35, 3, 4, basalt_mid)
        c.rect(27, 34, 7, 11, basalt_void)
        c.rect(28, 35, 5, 9, basalt_dark)
        c.rect(29, 35, 3, 4, basalt_mid)
        # Knee bevel highlights
        c.rect(15, 35, 5, 1, basalt_hi)
        c.rect(28, 35, 5, 1, basalt_hi)

        # Hulking armored torso & jagged shoulder pauldrons
        c.polygon([(11, 15 + by), (37, 15 + by), (33, 35 + by), (15, 35 + by)], basalt_void)
        c.polygon([(12, 16 + by), (36, 16 + by), (32, 34 + by), (16, 34 + by)], basalt_dark)
        c.rect(15, 17 + by, 18, 13, basalt_mid)
        c.rect(16, 16 + by, 16, 2, basalt_hi)

        # Jagged obsidian shoulder monolith spikes
        c.polygon([(8, 19 + by), (11, 9 + by), (17, 14 + by), (16, 21 + by)], basalt_dark)
        c.line(11, 9 + by, 16, 14 + by, plate_edge)
        c.line(9, 17 + by, 11, 10 + by, basalt_hi)

        c.polygon([(40, 19 + by), (37, 9 + by), (31, 14 + by), (32, 21 + by)], basalt_dark)
        c.line(37, 9 + by, 32, 14 + by, plate_edge)
        c.line(39, 17 + by, 37, 10 + by, basalt_hi)

        # Monolith crown head & glowing visor slit
        c.polygon([(18, 7 + by), (30, 7 + by), (32, 16 + by), (16, 16 + by)], basalt_dark)
        c.rect(18, 8 + by, 12, 7, basalt_mid)
        c.rect(19, 7 + by, 10, 2, plate_edge)
        # Crown horn ridge
        c.rect(22, 4 + by, 4, 4, basalt_mid)
        c.rect(23, 4 + by, 2, 2, plate_edge)
        # Fierce visor slit & glowing eyes
        c.rect(19, 11 + by, 10, 3, basalt_void)
        c.rect(20, 12 + by, 3, 2, rune_amber)
        c.rect(25, 12 + by, 3, 2, rune_amber)
        c.put(21, 12 + by, rune_bright)
        c.put(26, 12 + by, rune_bright)

        # Carved pulsing chest rune core & fissures
        c.rect(21, 20 + by, 6, 7, basalt_void)
        c.rect(22, 21 + by, 4, 5, rune_deep)
        c.rect(23, 22 + by, 2, 3, rune_main)
        c.line(17, 23 + by, 21, 23 + by, rune_main)
        c.line(27, 23 + by, 31, 23 + by, rune_main)
        c.put(13, 15 + by, rune_main)
        c.put(34, 15 + by, rune_main)

        # Heavy floating basalt gauntlets
        c.rect(5, 21 + by + ldy, 7, 13, basalt_void)
        c.rect(6, 22 + by + ldy, 5, 11, basalt_dark)
        c.rect(6, 22 + by + ldy, 4, 4, basalt_mid)
        c.rect(6, 22 + by + ldy, 4, 1, basalt_hi)
        c.rect(7, 28 + by + ldy, 2, 2, rune_main)

        c.rect(36, 21 + by + rdy, 7, 13, basalt_void)
        c.rect(37, 22 + by + rdy, 5, 11, basalt_dark)
        c.rect(38, 22 + by + rdy, 4, 4, basalt_mid)
        c.rect(38, 22 + by + rdy, 4, 1, basalt_hi)
        c.rect(39, 28 + by + rdy, 2, 2, rune_main)

        c.add_outline(OUTLINE)

        # Levitating obsidian shards & golden rune sparks
        shard_y_a = 6 + (idx % 2)
        shard_y_b = 7 + ((idx + 1) % 2)
        c.rect(5, shard_y_a, 2, 3, basalt_hi)
        c.put(5, shard_y_a, plate_edge)
        c.rect(41, shard_y_b, 2, 3, basalt_hi)
        c.put(42, shard_y_b, rune_main)

        frames.append(c)
    return compose_strip(frames)


# ---------------------------------------------------------------------------
# 5. Astral Eclipse Owl (192x48 = 4 frames of 48x48, ASTRAL)
# ---------------------------------------------------------------------------

def build_boss_astral_eclipse_owl() -> PixelCanvas:
    astral_void = hex_rgba("#1C1338")
    astral_dark = hex_rgba("#322163")
    astral_mid = hex_rgba("#593AA1")
    astral_hi = hex_rgba("#8A6BE0")
    feather_lavender = hex_rgba("#C4B5FD")
    eclipse_dark = hex_rgba("#B45309")
    eclipse_gold = hex_rgba("#FBBF24")
    star_white = hex_rgba("#FEFCE8")
    cyan_star = hex_rgba("#67E8F9")

    frames: List[PixelCanvas] = []
    # (hover_dy, wing_tip_dy, glow_phase)
    poses = [
        (0, 0, 0),
        (-1, -3, 1),
        (-2, -4, 2),
        (-1, -1, 1),
    ]
    for idx, (hdy, wdy, glow_phase) in enumerate(poses):
        c = PixelCanvas(48, 48)
        by = hdy
        star_glow = star_white if glow_phase == 2 else eclipse_gold

        # Crescent Eclipse Halo behind head
        c.oval(24.0, 12.5 + by, 10.5, 10.5, eclipse_dark)
        c.oval(24.0, 12.0 + by, 9.5, 9.5, eclipse_gold)
        if glow_phase >= 1:
            c.oval(24.0, 11.5 + by, 8.5, 8.5, star_white)
        c.oval(24.0, 13.5 + by, 7.5, 7.5, astral_void)

        # Sweeping left & right astral wings (star-speckled)
        c.polygon(
            [(18, 20 + by), (4, 15 + by + wdy), (6, 26 + by + wdy), (15, 31 + by)],
            astral_dark,
        )
        c.polygon(
            [(17, 21 + by), (7, 17 + by + wdy), (8, 25 + by + wdy), (15, 29 + by)],
            astral_mid,
        )
        c.line(6, 17 + by + wdy, 16, 21 + by, astral_hi)

        c.polygon(
            [(30, 20 + by), (44, 15 + by + wdy), (42, 26 + by + wdy), (33, 31 + by)],
            astral_dark,
        )
        c.polygon(
            [(31, 21 + by), (41, 17 + by + wdy), (40, 25 + by + wdy), (33, 29 + by)],
            astral_mid,
        )
        c.line(42, 17 + by + wdy, 32, 21 + by, astral_hi)

        # Starlight speckles on wings
        for sx, sy in ((8, 20 + wdy), (11, 24 + wdy), (39, 20 + wdy), (36, 24 + wdy)):
            c.put(sx, sy + by, feather_lavender if glow_phase == 0 else star_white)
        c.put(10, 19 + by + wdy, cyan_star)
        c.put(37, 19 + by + wdy, cyan_star)

        # Tail plumage
        c.polygon([(20, 34 + by), (28, 34 + by), (26, 43 + by), (22, 43 + by)], astral_dark)
        c.rect(22, 35 + by, 4, 6, astral_mid)
        c.put(23, 41 + by, eclipse_gold)
        c.put(24, 41 + by, eclipse_gold)

        # Owl torso & feathered chest mantle
        c.oval(24.0, 26.5 + by, 7.5, 9.5, astral_void)
        c.oval(24.0, 26.0 + by, 6.5, 8.5, astral_dark)
        c.oval(24.0, 25.0 + by, 5.0, 6.5, astral_mid)
        c.oval(24.0, 23.0 + by, 3.5, 4.0, astral_hi)

        # Golden talons hovering above ground
        c.rect(19, 36 + by, 2, 3, eclipse_dark)
        c.put(18, 38 + by, eclipse_gold)
        c.put(20, 39 + by, eclipse_gold)
        c.rect(27, 36 + by, 2, 3, eclipse_dark)
        c.put(27, 39 + by, eclipse_gold)
        c.put(29, 38 + by, eclipse_gold)

        # Constellation chest core
        c.oval(24.0, 26.5 + by, 2.3, 2.3, eclipse_gold)
        c.oval(24.0, 26.5 + by, 1.3, 1.3, star_glow)

        # Owl head & horned ear-tufts
        c.oval(24.0, 14.5 + by, 6.5, 5.5, astral_dark)
        c.oval(24.0, 14.5 + by, 5.5, 4.5, astral_mid)
        # Facial disc
        c.oval(21.5, 14.5 + by, 2.5, 2.5, astral_hi)
        c.oval(26.5, 14.5 + by, 2.5, 2.5, astral_hi)
        # Ear tufts
        c.polygon([(18, 11 + by), (14, 6 + by), (21, 10 + by)], astral_mid)
        c.line(15, 7 + by, 19, 10 + by, feather_lavender)
        c.polygon([(30, 11 + by), (34, 6 + by), (27, 10 + by)], astral_mid)
        c.line(33, 7 + by, 29, 10 + by, feather_lavender)

        # Luminous golden-violet eyes & golden beak
        c.rect(20, 14 + by, 2, 2, eclipse_gold)
        c.put(21, 14 + by, star_white)
        c.rect(26, 14 + by, 2, 2, eclipse_gold)
        c.put(26, 14 + by, star_white)
        c.polygon([(23, 15 + by), (25, 15 + by), (24, 18 + by)], eclipse_gold)

        c.add_outline(OUTLINE)

        # Twinkling starlight dust motes
        motes = [
            ((5, 9), (42, 10), (14, 41), (34, 40)),
            ((6, 7), (41, 12), (13, 39), (35, 38)),
            ((4, 11), (43, 8), (15, 42), (33, 41)),
            ((5, 8), (42, 11), (14, 40), (34, 39)),
        ][idx]
        for m_i, (mx, my) in enumerate(motes):
            c.put(mx, my, star_white if (m_i + idx) % 2 == 0 else cyan_star)

        frames.append(c)
    return compose_strip(frames)


def generate_all(repo_root: Path) -> None:
    drawable_dir = repo_root / "composeApp/src/commonMain/composeResources/drawable"
    outputs: List[Tuple[str, PixelCanvas]] = [
        ("boss_blightbark_treant.png", build_boss_blightbark_treant()),
        ("boss_magma_wyrm.png", build_boss_magma_wyrm()),
        ("boss_frostbound_leviathan.png", build_boss_frostbound_leviathan()),
        ("boss_obsidian_colossus.png", build_boss_obsidian_colossus()),
        ("boss_astral_eclipse_owl.png", build_boss_astral_eclipse_owl()),
    ]
    for filename, canvas in outputs:
        target = drawable_dir / filename
        save_rgba_png(canvas, target)
        print(f"[gen] {target.relative_to(repo_root)} ({canvas.width}x{canvas.height})")


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    generate_all(root)
