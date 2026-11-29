#!/usr/bin/env python3
"""
Generate starter pixel-art horizontal PNG sprite strips for Kinhearth's
Adventure Strip (Hero idle/walk/act, Biome Resource Nodes, Monsters, and
the Blightbark Treant World Boss).

Uses Pillow (PIL.Image) when available and falls back to a zero-dependency
pure-Python 32-bit RGBA PNG encoder so it runs cleanly in any Python 3
environment.

Outputs into composeApp/src/commonMain/composeResources/drawable/:
  - hero_idle.png (128x32, 4 frames)
  - hero_walk.png (128x32, 4 frames)
  - hero_act.png (128x32, 4 frames)
  - node_oak_tree.png (64x32, 2 frames)
  - node_river_boulder.png (64x32, 2 frames)
  - node_sunberry_bush.png (64x32, 2 frames)
  - enemy_thorn_slime.png (128x32, 4 frames)
  - enemy_stone_golem.png (128x32, 4 frames)
  - enemy_bog_wisp.png (128x32, 4 frames)
  - boss_blightbark_treant.png (192x48, 4 frames)
"""

from __future__ import annotations

import struct
import zlib
from pathlib import Path
from typing import Dict, Iterable, List, Optional, Sequence, Tuple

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


# ---------------------------------------------------------------------------
# Palette & Shared Hero Builder (32x32, grounded at y = 30, facing right)
# ---------------------------------------------------------------------------

OUTLINE = hex_rgba("#12171D")

HERO_COLORS: Dict[str, RGBA] = {
    "cloak_dark": hex_rgba("#1E4E3B"),
    "cloak_mid": hex_rgba("#2E7354"),
    "cloak_light": hex_rgba("#4EA375"),
    "hood_shadow": hex_rgba("#142228"),
    "skin": hex_rgba("#F3C39A"),
    "skin_shade": hex_rgba("#CE946A"),
    "eye": hex_rgba("#1B2430"),
    "pack_dark": hex_rgba("#5C371E"),
    "pack_mid": hex_rgba("#87522E"),
    "pack_trim": hex_rgba("#C98A49"),
    "belt": hex_rgba("#4A2C18"),
    "amber": hex_rgba("#F6B73C"),
    "tunic": hex_rgba("#3B4D61"),
    "pants": hex_rgba("#293440"),
    "boot": hex_rgba("#5A3622"),
    "boot_hi": hex_rgba("#7E4D31"),
    "blade_hi": hex_rgba("#F3F7FA"),
    "blade_mid": hex_rgba("#AEBECA"),
    "hilt": hex_rgba("#C88435"),
    "spark_gold": hex_rgba("#FFE270"),
    "spark_white": hex_rgba("#FFFFFF"),
}


def draw_hero_base(
    c: PixelCanvas,
    body_dy: int = 0,
    pack_dy: int = 0,
    cloak_tail_dx: int = 0,
    left_leg_dx: int = 0,
    left_leg_dy: int = 0,
    right_leg_dx: int = 0,
    right_leg_dy: int = 0,
    front_arm_mode: str = "rest",
) -> None:
    """Draw the hooded trailblazer facing right, grounded with boots at y=30."""
    by = body_dy

    # Leather backpack behind torso
    px = 9
    py = 13 + by + pack_dy
    c.rect(px, py, 5, 8, HERO_COLORS["pack_dark"])
    c.rect(px + 1, py + 1, 3, 6, HERO_COLORS["pack_mid"])
    c.rect(px, py, 5, 2, HERO_COLORS["pack_trim"])
    # Rolled sleeping mat atop pack
    c.rect(px, py - 2, 5, 2, HERO_COLORS["cloak_light"])

    # Flowing cloak tail behind legs
    c.rect(10 + cloak_tail_dx, 19 + by, 4, 5, HERO_COLORS["cloak_dark"])
    c.rect(11 + cloak_tail_dx, 20 + by, 3, 4, HERO_COLORS["cloak_mid"])

    # Back leg (left)
    lx = 13 + left_leg_dx
    ly = 24 + left_leg_dy
    c.rect(lx, ly, 3, 4, HERO_COLORS["pants"])
    c.rect(lx, ly + 4, 4, 2, HERO_COLORS["boot"])
    c.put(lx + 1, ly + 4, HERO_COLORS["boot_hi"])

    # Front leg (right)
    rx = 16 + right_leg_dx
    ry = 24 + right_leg_dy
    c.rect(rx, ry, 3, 4, HERO_COLORS["pants"])
    c.rect(rx, ry + 4, 4, 2, HERO_COLORS["boot"])
    c.put(rx + 1, ry + 4, HERO_COLORS["boot_hi"])

    # Torso tunic & cloak mantle
    c.rect(13, 15 + by, 6, 9, HERO_COLORS["tunic"])
    c.rect(12, 14 + by, 7, 6, HERO_COLORS["cloak_mid"])
    c.rect(13, 14 + by, 5, 3, HERO_COLORS["cloak_light"])
    c.rect(13, 21 + by, 6, 2, HERO_COLORS["belt"])
    c.rect(16, 21 + by, 2, 2, HERO_COLORS["amber"])

    # Hooded head
    c.rect(12, 6 + by, 8, 8, HERO_COLORS["cloak_mid"])
    c.rect(13, 5 + by, 6, 2, HERO_COLORS["cloak_light"])
    c.put(11, 7 + by, HERO_COLORS["cloak_dark"])  # hood tip
    c.rect(14, 8 + by, 5, 5, HERO_COLORS["hood_shadow"])
    # Face peeking from hood
    c.rect(16, 9 + by, 4, 4, HERO_COLORS["skin"])
    c.put(16, 12 + by, HERO_COLORS["skin_shade"])
    c.put(18, 10 + by, HERO_COLORS["eye"])  # crisp eye
    # Amber scarf clasp
    c.rect(15, 14 + by, 3, 2, HERO_COLORS["amber"])

    # Front arm & optional tool/blade
    if front_arm_mode == "rest":
        c.rect(17, 16 + by, 2, 5, HERO_COLORS["cloak_mid"])
        c.rect(17, 21 + by, 2, 2, HERO_COLORS["skin"])
    elif front_arm_mode == "swing_back":
        c.rect(14, 15 + by, 2, 4, HERO_COLORS["cloak_mid"])
        c.rect(13, 19 + by, 2, 2, HERO_COLORS["skin"])
    elif front_arm_mode == "swing_fwd":
        c.rect(18, 15 + by, 4, 2, HERO_COLORS["cloak_light"])
        c.rect(21, 15 + by, 2, 2, HERO_COLORS["skin"])
    elif front_arm_mode == "windup":
        c.rect(15, 11 + by, 2, 4, HERO_COLORS["cloak_light"])
        c.rect(15, 9 + by, 2, 2, HERO_COLORS["skin"])
        # Raised blade behind head
        c.line(15, 8 + by, 10, 4 + by, HERO_COLORS["blade_hi"])
        c.line(15, 9 + by, 11, 5 + by, HERO_COLORS["blade_mid"])
        c.put(15, 9 + by, HERO_COLORS["hilt"])
    elif front_arm_mode == "slash":
        c.rect(18, 14 + by, 4, 2, HERO_COLORS["cloak_light"])
        c.rect(21, 14 + by, 2, 2, HERO_COLORS["skin"])
        # Forward trailblazer blade + arc
        c.rect(22, 13 + by, 2, 2, HERO_COLORS["hilt"])
        c.line(23, 13 + by, 28, 18 + by, HERO_COLORS["blade_hi"])
        c.line(23, 14 + by, 27, 18 + by, HERO_COLORS["blade_mid"])
        # Crescent slash smear
        c.line(24, 9 + by, 29, 14 + by, HERO_COLORS["spark_white"])
        c.line(25, 11 + by, 29, 17 + by, HERO_COLORS["spark_gold"])
    elif front_arm_mode == "impact":
        c.rect(19, 15 + by, 4, 2, HERO_COLORS["cloak_light"])
        c.rect(22, 15 + by, 2, 2, HERO_COLORS["skin"])
        c.rect(23, 15 + by, 2, 2, HERO_COLORS["hilt"])
        c.line(24, 15 + by, 29, 15 + by, HERO_COLORS["blade_hi"])
        # Impact spark burst
        for sx, sy in ((29, 12), (30, 15), (29, 18), (27, 11), (27, 19)):
            c.put(sx, sy + by, HERO_COLORS["spark_gold"])
        for sx, sy in ((28, 13), (29, 15), (28, 17)):
            c.put(sx, sy + by, HERO_COLORS["spark_white"])
    elif front_arm_mode == "follow":
        c.rect(18, 16 + by, 3, 2, HERO_COLORS["cloak_mid"])
        c.rect(20, 17 + by, 2, 2, HERO_COLORS["skin"])
        c.put(21, 18 + by, HERO_COLORS["hilt"])
        c.line(22, 18 + by, 26, 22 + by, HERO_COLORS["blade_mid"])
        c.put(27, 14 + by, HERO_COLORS["spark_gold"])


def build_hero_idle() -> PixelCanvas:
    frames: List[PixelCanvas] = []
    # Gentle breathing + cloak sway across 4 frames
    configs = [
        (0, 0, 0),
        (1, 0, -1),
        (1, 1, -1),
        (0, 0, 0),
    ]
    for body_dy, pack_dy, cloak_dx in configs:
        c = PixelCanvas(32, 32)
        draw_hero_base(c, body_dy=body_dy, pack_dy=pack_dy, cloak_tail_dx=cloak_dx, front_arm_mode="rest")
        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


def build_hero_walk() -> PixelCanvas:
    frames: List[PixelCanvas] = []
    # 4-frame stride cycle: contact left, passing, contact right, passing
    configs = [
        # body_dy, pack_dy, cloak_dx, l_dx, l_dy, r_dx, r_dy, arm
        (0, 0, -1, -2, 0, 2, -1, "swing_back"),
        (-1, -1, -2, 0, 0, 1, -2, "rest"),
        (0, 0, -1, 2, -1, -2, 0, "swing_fwd"),
        (-1, -1, -2, 1, -2, 0, 0, "rest"),
    ]
    for bdy, pdy, cdx, ldx, ldy, rdx, rdy, arm in configs:
        c = PixelCanvas(32, 32)
        draw_hero_base(
            c,
            body_dy=bdy,
            pack_dy=pdy,
            cloak_tail_dx=cdx,
            left_leg_dx=ldx,
            left_leg_dy=ldy,
            right_leg_dx=rdx,
            right_leg_dy=rdy,
            front_arm_mode=arm,
        )
        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


def build_hero_act() -> PixelCanvas:
    frames: List[PixelCanvas] = []
    # 4-frame tool/blade swing: windup -> slash -> impact -> follow-through
    configs = [
        (-1, -1, -1, -1, 0, 1, 0, "windup"),
        (0, 0, -2, -1, 0, 2, 0, "slash"),
        (1, 0, -2, -1, 0, 3, 0, "impact"),
        (0, 0, -1, 0, 0, 2, 0, "follow"),
    ]
    for bdy, pdy, cdx, ldx, ldy, rdx, rdy, arm in configs:
        c = PixelCanvas(32, 32)
        draw_hero_base(
            c,
            body_dy=bdy,
            pack_dy=pdy,
            cloak_tail_dx=cdx,
            left_leg_dx=ldx,
            left_leg_dy=ldy,
            right_leg_dx=rdx,
            right_leg_dy=rdy,
            front_arm_mode=arm,
        )
        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


# ---------------------------------------------------------------------------
# Biome Resource Nodes (64x32 = 2 frames of 32x32: 0 = intact, 1 = harvested/wobble)
# ---------------------------------------------------------------------------

def build_node_oak_tree() -> PixelCanvas:
    bark_dark = hex_rgba("#52321E")
    bark_mid = hex_rgba("#764A2C")
    bark_hi = hex_rgba("#99643D")
    leaf_dark = hex_rgba("#1E5631")
    leaf_mid = hex_rgba("#2E8547")
    leaf_hi = hex_rgba("#54B865")
    leaf_tip = hex_rgba("#8AE07E")
    chip = hex_rgba("#E0B27B")

    frames: List[PixelCanvas] = []
    for frame_idx in (0, 1):
        c = PixelCanvas(32, 32)
        tilt = 1 if frame_idx == 1 else 0

        # Roots & trunk grounded at y=30
        c.rect(13, 18, 6, 12, bark_dark)
        c.rect(14, 18, 4, 12, bark_mid)
        c.rect(15, 19, 2, 10, bark_hi)
        c.rect(11, 28, 10, 2, bark_dark)
        c.rect(12, 28, 8, 2, bark_mid)

        if frame_idx == 1:
            # Wood-chop notch in trunk
            c.rect(13, 22, 3, 3, TRANSPARENT)
            c.put(16, 22, chip)
            c.put(16, 23, chip)

        # Layered lush oak canopy
        c.oval(15.5 + tilt, 13.0, 9.5, 7.0, leaf_dark)
        c.oval(11.0 + tilt, 14.5, 5.5, 4.5, leaf_dark)
        c.oval(20.5 + tilt, 14.5, 5.5, 4.5, leaf_dark)
        c.oval(15.5 + tilt, 11.5, 8.5, 6.0, leaf_mid)
        c.oval(11.5 + tilt, 13.5, 4.5, 3.5, leaf_mid)
        c.oval(19.5 + tilt, 13.5, 4.5, 3.5, leaf_mid)
        c.oval(14.5 + tilt, 9.5, 5.5, 3.5, leaf_hi)
        c.oval(13.5 + tilt, 8.5, 3.0, 1.8, leaf_tip)

        if frame_idx == 1:
            # Falling leaves & wood chips on wobble/harvest frame
            c.put(7, 19, leaf_hi)
            c.put(8, 22, leaf_mid)
            c.put(24, 20, leaf_hi)
            c.put(10, 24, chip)
            c.put(9, 26, chip)

        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


def build_node_river_boulder() -> PixelCanvas:
    stone_dark = hex_rgba("#3D4B56")
    stone_mid = hex_rgba("#627684")
    stone_hi = hex_rgba("#8DA3B2")
    moss_dark = hex_rgba("#2B6A42")
    moss_hi = hex_rgba("#4EA365")
    ore_gold = hex_rgba("#76E4F7")
    ore_shine = hex_rgba("#E0FAFF")

    frames: List[PixelCanvas] = []
    for frame_idx in (0, 1):
        c = PixelCanvas(32, 32)
        shift_x = 1 if frame_idx == 1 else 0

        # Main boulder mass grounded at y=30
        c.oval(16.0 + shift_x, 22.5, 10.5, 7.5, stone_dark)
        c.oval(15.5 + shift_x, 21.5, 9.5, 6.5, stone_mid)
        c.oval(13.5 + shift_x, 19.0, 6.0, 3.5, stone_hi)

        # Moss patches
        c.oval(12.0 + shift_x, 17.5, 4.0, 2.0, moss_dark)
        c.oval(12.0 + shift_x, 17.0, 3.0, 1.3, moss_hi)
        c.rect(19 + shift_x, 22, 4, 2, moss_dark)

        # Sparkling mineral seam
        c.rect(17 + shift_x, 20, 3, 2, ore_gold)
        c.put(18 + shift_x, 20, ore_shine)
        c.rect(11 + shift_x, 23, 2, 2, ore_gold)

        if frame_idx == 1:
            # Fracture line + flying pebble shards
            c.line(15 + shift_x, 17, 17 + shift_x, 25, OUTLINE)
            c.rect(6, 21, 2, 2, stone_hi)
            c.rect(25, 19, 2, 2, ore_gold)
            c.put(26, 23, stone_mid)

        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


def build_node_sunberry_bush() -> PixelCanvas:
    bush_dark = hex_rgba("#1A4E33")
    bush_mid = hex_rgba("#2C7B48")
    bush_hi = hex_rgba("#4FA964")
    berry_dark = hex_rgba("#C83E2B")
    berry_mid = hex_rgba("#F26430")
    berry_hi = hex_rgba("#FFD166")
    stem = hex_rgba("#52321E")

    frames: List[PixelCanvas] = []
    for frame_idx in (0, 1):
        c = PixelCanvas(32, 32)
        shift_x = 1 if frame_idx == 1 else 0

        # Base stems grounded at y=30
        c.rect(14 + shift_x, 26, 4, 4, stem)

        # Bush foliage lobes
        c.oval(16.0 + shift_x, 21.5, 10.0, 7.0, bush_dark)
        c.oval(11.0 + shift_x, 22.5, 5.5, 4.5, bush_dark)
        c.oval(21.0 + shift_x, 22.5, 5.5, 4.5, bush_dark)
        c.oval(16.0 + shift_x, 20.0, 9.0, 5.8, bush_mid)
        c.oval(11.5 + shift_x, 21.5, 4.5, 3.5, bush_mid)
        c.oval(20.5 + shift_x, 21.5, 4.5, 3.5, bush_mid)
        c.oval(14.5 + shift_x, 17.5, 5.5, 3.0, bush_hi)

        berries = (
            [(10, 21), (15, 18), (20, 20), (13, 24), (18, 25)]
            if frame_idx == 0
            else [(11, 22), (20, 21)]
        )
        for bx, by in berries:
            c.rect(bx + shift_x, by, 2, 2, berry_dark)
            c.put(bx + shift_x, by, berry_mid)
            c.put(bx + shift_x + 1, by, berry_hi)

        if frame_idx == 1:
            # Harvested sparkle & rustled leaves
            c.put(7, 17, bush_hi)
            c.put(24, 16, berry_hi)
            c.put(25, 19, bush_hi)

        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


# ---------------------------------------------------------------------------
# Biome Monsters (128x32 = 4 frames of 32x32, facing left toward hero)
# ---------------------------------------------------------------------------

def build_enemy_thorn_slime() -> PixelCanvas:
    ooze_dark = hex_rgba("#1E5935")
    ooze_mid = hex_rgba("#329655")
    ooze_hi = hex_rgba("#62D477")
    thorn = hex_rgba("#9C6F3A")
    eye = hex_rgba("#FFF275")
    pupil = hex_rgba("#1C2229")

    frames: List[PixelCanvas] = []
    # Squash -> hop up -> peak stretch -> land squash
    poses = [
        (23.5, 9.5, 6.0, 0),
        (20.0, 8.0, 7.5, -3),
        (17.5, 7.5, 8.5, -5),
        (24.0, 10.5, 5.5, 0),
    ]
    for cy, rx, ry, dy in poses:
        c = PixelCanvas(32, 32)
        c.oval(16.0, cy, rx, ry, ooze_dark)
        c.oval(16.0, cy - 0.8, rx - 1.2, ry - 1.0, ooze_mid)
        c.oval(14.0, cy - ry * 0.45, rx * 0.45, ry * 0.3, ooze_hi)

        # Briar thorns along crest
        crest_y = int(cy - ry)
        for tx in (12, 16, 20):
            c.rect(tx, crest_y - 2, 2, 2, thorn)
            c.put(tx, crest_y - 3, thorn)

        # Expressive eyes facing left
        ey = int(cy - 1)
        c.rect(11, ey, 2, 2, eye)
        c.put(11, ey + 1, pupil)
        c.rect(15, ey, 2, 2, eye)
        c.put(15, ey + 1, pupil)

        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


def build_enemy_stone_golem() -> PixelCanvas:
    rock_dark = hex_rgba("#3E4A54")
    rock_mid = hex_rgba("#677987")
    rock_hi = hex_rgba("#99AEBD")
    moss = hex_rgba("#4CA665")
    rune_amber = hex_rgba("#FF9F1C")
    rune_core = hex_rgba("#FFF3B0")

    frames: List[PixelCanvas] = []
    # Stomp & arm slam cycle
    poses = [
        (0, 0, 0),
        (-1, -1, 1),
        (0, 1, 2),
        (0, 0, 1),
    ]
    for body_dy, left_arm_dy, fist_dx in poses:
        c = PixelCanvas(32, 32)
        by = body_dy

        # Heavy legs grounded at y=30
        c.rect(10, 23, 4, 7, rock_dark)
        c.rect(11, 23, 3, 6, rock_mid)
        c.rect(18, 23, 4, 7, rock_dark)
        c.rect(18, 23, 3, 6, rock_mid)

        # Torso block
        c.rect(9, 11 + by, 14, 13, rock_dark)
        c.rect(10, 12 + by, 12, 11, rock_mid)
        c.rect(10, 11 + by, 11, 3, rock_hi)
        # Mossy shoulder cap
        c.rect(10, 10 + by, 6, 2, moss)
        c.rect(18, 11 + by, 4, 2, moss)

        # Glowing chest rune & visor eyes (facing left)
        c.rect(13, 17 + by, 4, 4, rune_amber)
        c.rect(14, 18 + by, 2, 2, rune_core)
        c.rect(11, 13 + by, 2, 2, rune_amber)
        c.rect(15, 13 + by, 2, 2, rune_amber)
        c.put(11, 13 + by, rune_core)
        c.put(15, 13 + by, rune_core)

        # Left forward crushing fist
        c.rect(5 - fist_dx, 15 + by + left_arm_dy, 4, 9, rock_dark)
        c.rect(6 - fist_dx, 15 + by + left_arm_dy, 3, 8, rock_mid)
        c.rect(6 - fist_dx, 15 + by + left_arm_dy, 3, 2, rock_hi)

        # Right back arm
        c.rect(22, 14 + by - left_arm_dy, 4, 8, rock_dark)
        c.rect(23, 14 + by - left_arm_dy, 2, 7, rock_mid)

        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


def build_enemy_bog_wisp() -> PixelCanvas:
    cloak_dark = hex_rgba("#1A434A")
    cloak_mid = hex_rgba("#2B6E75")
    cloak_hi = hex_rgba("#4CA9A8")
    flame_outer = hex_rgba("#FF6B35")
    flame_mid = hex_rgba("#FFBE3D")
    flame_core = hex_rgba("#FFF9C4")
    eye = hex_rgba("#131D24")

    frames: List[PixelCanvas] = []
    offsets = [(0, 0), (-1, -2), (0, -3), (1, -1)]
    for idx, (dx, dy) in enumerate(offsets):
        c = PixelCanvas(32, 32)
        cx = 16 + dx
        cy = 16 + dy

        # Swirling ghostly cloak & tattered hem
        c.oval(cx, cy - 2, 7.5, 6.5, cloak_dark)
        c.oval(cx, cy - 2, 6.5, 5.5, cloak_mid)
        c.oval(cx - 1.5, cy - 4.5, 3.5, 2.5, cloak_hi)
        # Tattered tendrils hovering above ground (y=24..28)
        for tx, h in ((-5, 6), (-2, 8), (1, 7), (4, 5)):
            t_dy = 1 if (idx + tx) % 2 == 0 else 0
            c.rect(cx + tx, cy + 3, 2, h + t_dy, cloak_dark)
            c.rect(cx + tx, cy + 3, 1, h - 1 + t_dy, cloak_mid)

        # Glowing marsh-lantern flame core inside hood
        c.oval(cx - 1, cy - 1, 4.0, 3.8, flame_outer)
        c.oval(cx - 1, cy - 1, 2.8, 2.6, flame_mid)
        c.oval(cx - 1, cy - 1, 1.5, 1.5, flame_core)
        # Eyes facing left
        c.put(cx - 3, cy - 1, eye)
        c.put(cx, cy - 1, eye)

        # Orbiting marsh spirit motes
        mote_a_y = cy - 9 + (idx % 2)
        mote_b_y = cy + 3 - (idx % 3)
        c.rect(cx + 8, mote_a_y, 2, 2, flame_mid)
        c.put(cx - 9, mote_b_y, flame_core)

        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


# ---------------------------------------------------------------------------
# Weekly World Boss: Blightbark Treant (192x48 = 4 frames of 48x48)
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
    amber_glow = hex_rgba("#FF9E2C")
    amber_core = hex_rgba("#FFF2A6")

    frames: List[PixelCanvas] = []
    # Looming breath & branch sway cycle
    poses = [
        (0, 0, 0),
        (-1, -1, 1),
        (-1, 0, 2),
        (0, 1, 1),
    ]
    for body_dy, arm_dy, glow_phase in poses:
        c = PixelCanvas(48, 48)
        by = body_dy

        # Massive gnarled root base grounded at y=45
        c.rect(14, 37, 20, 8, bark_shadow)
        c.rect(12, 41, 24, 4, bark_dark)
        c.rect(16, 35, 16, 9, bark_dark)
        c.rect(18, 35, 12, 8, bark_mid)

        # Towering ancient trunk
        c.rect(15, 15 + by, 18, 22, bark_dark)
        c.rect(17, 16 + by, 14, 20, bark_mid)
        c.rect(19, 17 + by, 5, 18, bark_hi)

        # Crown of elderwood foliage & blight thorns
        c.oval(24.0, 11.5 + by, 14.0, 7.5, moss_dark)
        c.oval(14.5, 13.5 + by, 6.5, 5.0, moss_dark)
        c.oval(33.5, 13.5 + by, 6.5, 5.0, moss_dark)
        c.oval(24.0, 10.5 + by, 12.0, 6.0, moss_mid)
        c.oval(22.0, 8.5 + by, 7.5, 3.5, moss_hi)
        # Antler-like deadwood horns
        c.line(15, 7 + by, 11, 2 + by, bark_mid)
        c.line(16, 7 + by, 12, 3 + by, bark_hi)
        c.line(32, 7 + by, 36, 2 + by, bark_mid)
        c.line(31, 7 + by, 35, 3 + by, bark_hi)

        # Twisted reaching arms
        c.rect(7, 20 + by + arm_dy, 8, 5, bark_dark)
        c.rect(8, 21 + by + arm_dy, 7, 3, bark_mid)
        c.rect(5, 23 + by + arm_dy, 5, 8, bark_dark)
        c.rect(6, 24 + by + arm_dy, 3, 6, bark_mid)

        c.rect(33, 20 + by - arm_dy, 8, 5, bark_dark)
        c.rect(33, 21 + by - arm_dy, 7, 3, bark_mid)
        c.rect(38, 23 + by - arm_dy, 5, 8, bark_dark)
        c.rect(39, 24 + by - arm_dy, 3, 6, bark_mid)

        # Corrupted blight-thorns
        for tx, ty in ((12, 16), (35, 16), (16, 31), (31, 31)):
            c.rect(tx, ty + by, 2, 2, blight_purple)

        # Glowing amber eyes & pulsing heartwood core
        c.rect(19, 20 + by, 3, 2, amber_glow)
        c.rect(26, 20 + by, 3, 2, amber_glow)
        c.put(20, 20 + by, amber_core)
        c.put(27, 20 + by, amber_core)

        core_r = 2.6 if glow_phase == 2 else 2.1
        c.oval(23.5, 28.5 + by, core_r + 1.0, core_r + 1.0, amber_glow)
        c.oval(23.5, 28.5 + by, core_r, core_r, amber_core)

        c.add_outline(OUTLINE)
        frames.append(c)
    return compose_strip(frames)


def generate_all(repo_root: Path) -> None:
    drawable_dir = repo_root / "composeApp/src/commonMain/composeResources/drawable"
    outputs: List[Tuple[str, PixelCanvas]] = [
        ("hero_idle.png", build_hero_idle()),
        ("hero_walk.png", build_hero_walk()),
        ("hero_act.png", build_hero_act()),
        ("node_oak_tree.png", build_node_oak_tree()),
        ("node_river_boulder.png", build_node_river_boulder()),
        ("node_sunberry_bush.png", build_node_sunberry_bush()),
        ("enemy_thorn_slime.png", build_enemy_thorn_slime()),
        ("enemy_stone_golem.png", build_enemy_stone_golem()),
        ("enemy_bog_wisp.png", build_enemy_bog_wisp()),
        ("boss_blightbark_treant.png", build_boss_blightbark_treant()),
    ]
    for filename, canvas in outputs:
        target = drawable_dir / filename
        save_rgba_png(canvas, target)
        print(f"[gen] {target.relative_to(repo_root)} ({canvas.width}x{canvas.height})")


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    generate_all(root)
