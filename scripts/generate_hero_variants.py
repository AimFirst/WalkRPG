#!/usr/bin/env python3
"""
Generate boy and girl hero pixel-art horizontal PNG sprite strips for Kinhearth.

Outputs crisp, transparent-background 128x32 px (4 frames x 32x32) horizontal
sprite strips into composeApp/src/commonMain/composeResources/drawable/:
  - hero_boy_idle.png, hero_boy_walk.png, hero_boy_act.png
  - hero_girl_idle.png, hero_girl_walk.png, hero_girl_act.png

Uses Pillow (PIL.Image) when available and falls back to a zero-dependency
pure-Python 32-bit RGBA PNG encoder so it runs cleanly in any Python 3
environment.
"""

from __future__ import annotations

import struct
import zlib
from pathlib import Path
from typing import Dict, List, Sequence, Tuple

try:
    from PIL import Image as PilImage  # type: ignore

    HAS_PILLOW = True
except ImportError:
    PilImage = None
    HAS_PILLOW = False

RGBA = Tuple[int, int, int, int]
TRANSPARENT: RGBA = (0, 0, 0, 0)
OUTLINE: RGBA = (18, 23, 29, 255)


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


SHARED_COLORS: Dict[str, RGBA] = {
    "skin": hex_rgba("#F4C49B"),
    "skin_shade": hex_rgba("#CE9368"),
    "eye": hex_rgba("#1A2330"),
    "pack_dark": hex_rgba("#59351C"),
    "pack_mid": hex_rgba("#87522E"),
    "pack_trim": hex_rgba("#C98A49"),
    "belt": hex_rgba("#4A2C18"),
    "amber": hex_rgba("#F6B73C"),
    "boot": hex_rgba("#5A3622"),
    "boot_hi": hex_rgba("#825033"),
    "blade_hi": hex_rgba("#F3F7FA"),
    "blade_mid": hex_rgba("#AEBECA"),
    "hilt": hex_rgba("#C88435"),
    "spark_gold": hex_rgba("#FFE270"),
    "spark_white": hex_rgba("#FFFFFF"),
}

BOY_COLORS: Dict[str, RGBA] = {
    **SHARED_COLORS,
    "hair_dark": hex_rgba("#4A2C1D"),
    "hair_mid": hex_rgba("#6E442D"),
    "hair_hi": hex_rgba("#946042"),
    "band": hex_rgba("#3B82F6"),
    "cloak_dark": hex_rgba("#1E4E3B"),
    "cloak_mid": hex_rgba("#2E7354"),
    "cloak_light": hex_rgba("#4EA375"),
    "tunic": hex_rgba("#3B5570"),
    "tunic_hi": hex_rgba("#507294"),
    "pants": hex_rgba("#2A3644"),
}

GIRL_COLORS: Dict[str, RGBA] = {
    **SHARED_COLORS,
    "hair_dark": hex_rgba("#6E281C"),
    "hair_mid": hex_rgba("#9E3D2A"),
    "hair_hi": hex_rgba("#C85C41"),
    "band": hex_rgba("#F59E0B"),
    "cloak_dark": hex_rgba("#1F5447"),
    "cloak_mid": hex_rgba("#317B67"),
    "cloak_light": hex_rgba("#56AD90"),
    "tunic": hex_rgba("#355E6B"),
    "tunic_hi": hex_rgba("#4B8191"),
    "skirt": hex_rgba("#2B4854"),
    "pants": hex_rgba("#27323F"),
}


def draw_arm_and_weapon(
    c: PixelCanvas,
    colors: Dict[str, RGBA],
    by: int,
    front_arm_mode: str,
) -> None:
    sleeve = colors["cloak_mid"]
    sleeve_hi = colors["cloak_light"]
    skin = colors["skin"]
    if front_arm_mode == "rest":
        c.rect(17, 16 + by, 2, 5, sleeve)
        c.rect(17, 21 + by, 2, 2, skin)
    elif front_arm_mode == "swing_back":
        c.rect(14, 15 + by, 2, 4, sleeve)
        c.rect(13, 19 + by, 2, 2, skin)
    elif front_arm_mode == "swing_fwd":
        c.rect(18, 15 + by, 4, 2, sleeve_hi)
        c.rect(21, 15 + by, 2, 2, skin)
    elif front_arm_mode == "windup":
        c.rect(15, 11 + by, 2, 4, sleeve_hi)
        c.rect(15, 9 + by, 2, 2, skin)
        c.line(15, 8 + by, 10, 4 + by, colors["blade_hi"])
        c.line(15, 9 + by, 11, 5 + by, colors["blade_mid"])
        c.put(15, 9 + by, colors["hilt"])
    elif front_arm_mode == "slash":
        c.rect(18, 14 + by, 4, 2, sleeve_hi)
        c.rect(21, 14 + by, 2, 2, skin)
        c.rect(22, 13 + by, 2, 2, colors["hilt"])
        c.line(23, 13 + by, 28, 18 + by, colors["blade_hi"])
        c.line(23, 14 + by, 27, 18 + by, colors["blade_mid"])
        c.line(24, 9 + by, 29, 14 + by, colors["spark_white"])
        c.line(25, 11 + by, 29, 17 + by, colors["spark_gold"])
    elif front_arm_mode == "impact":
        c.rect(19, 15 + by, 4, 2, sleeve_hi)
        c.rect(22, 15 + by, 2, 2, skin)
        c.rect(23, 15 + by, 2, 2, colors["hilt"])
        c.line(24, 15 + by, 29, 15 + by, colors["blade_hi"])
        for sx, sy in ((29, 12), (30, 15), (29, 18), (27, 11), (27, 19)):
            c.put(sx, sy + by, colors["spark_gold"])
        for sx, sy in ((28, 13), (29, 15), (28, 17)):
            c.put(sx, sy + by, colors["spark_white"])
    elif front_arm_mode == "follow":
        c.rect(18, 16 + by, 3, 2, sleeve)
        c.rect(20, 17 + by, 2, 2, skin)
        c.put(21, 18 + by, colors["hilt"])
        c.line(22, 18 + by, 26, 22 + by, colors["blade_mid"])
        c.put(27, 14 + by, colors["spark_gold"])


def draw_boy_frame(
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
    """Draw the boy trailblazer facing right, grounded with boots at y=30."""
    by = body_dy
    col = BOY_COLORS

    # Leather backpack + rolled mat
    px, py = 9, 14 + by + pack_dy
    c.rect(px, py, 5, 8, col["pack_dark"])
    c.rect(px + 1, py + 1, 3, 6, col["pack_mid"])
    c.rect(px, py, 5, 2, col["pack_trim"])
    c.rect(px, py - 2, 5, 2, col["cloak_light"])

    # Cloak tail behind legs
    c.rect(10 + cloak_tail_dx, 19 + by, 4, 5, col["cloak_dark"])
    c.rect(11 + cloak_tail_dx, 20 + by, 3, 4, col["cloak_mid"])

    # Back leg (left)
    lx, ly = 13 + left_leg_dx, 24 + left_leg_dy
    c.rect(lx, ly, 3, 4, col["pants"])
    c.rect(lx, ly + 4, 4, 2, col["boot"])
    c.put(lx + 1, ly + 4, col["boot_hi"])

    # Front leg (right)
    rx, ry = 16 + right_leg_dx, 24 + right_leg_dy
    c.rect(rx, ry, 3, 4, col["pants"])
    c.rect(rx, ry + 4, 4, 2, col["boot"])
    c.put(rx + 1, ry + 4, col["boot_hi"])

    # Sturdy tunic & ranger shoulder mantle
    c.rect(13, 15 + by, 6, 9, col["tunic"])
    c.rect(15, 16 + by, 3, 4, col["tunic_hi"])
    c.rect(12, 14 + by, 7, 4, col["cloak_mid"])
    c.rect(13, 14 + by, 5, 2, col["cloak_light"])
    c.rect(13, 21 + by, 6, 2, col["belt"])
    c.rect(16, 21 + by, 2, 2, col["amber"])

    # Scarf collar
    c.rect(14, 14 + by, 5, 2, col["band"])

    # Head & tousled hair
    c.rect(13, 7 + by, 7, 7, col["skin"])
    c.rect(13, 12 + by, 5, 2, col["skin_shade"])
    c.put(18, 10 + by, col["eye"])
    # Hair cap + tuft
    c.rect(12, 6 + by, 8, 3, col["hair_mid"])
    c.rect(13, 5 + by, 6, 2, col["hair_hi"])
    c.rect(12, 8 + by, 3, 4, col["hair_dark"])
    c.put(19, 7 + by, col["hair_hi"])
    c.put(20, 8 + by, col["hair_mid"])
    # Explorer headband
    c.rect(13, 8 + by, 7, 1, col["band"])

    draw_arm_and_weapon(c, col, by, front_arm_mode)


def draw_girl_frame(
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
    """Draw the girl trailblazer facing right, grounded with boots at y=30."""
    by = body_dy
    col = GIRL_COLORS

    # Explorer satchel & rolled bedroll
    px, py = 9, 14 + by + pack_dy
    c.rect(px, py, 4, 7, col["pack_dark"])
    c.rect(px + 1, py + 1, 2, 5, col["pack_mid"])
    c.rect(px, py, 4, 2, col["pack_trim"])
    c.rect(px, py - 2, 4, 2, col["cloak_light"])

    # Flowing cloak tail behind torso
    c.rect(10 + cloak_tail_dx, 18 + by, 4, 5, col["cloak_dark"])
    c.rect(11 + cloak_tail_dx, 19 + by, 3, 4, col["cloak_mid"])

    # Back leg (left)
    lx, ly = 13 + left_leg_dx, 24 + left_leg_dy
    c.rect(lx, ly, 3, 4, col["pants"])
    c.rect(lx, ly + 4, 4, 2, col["boot"])
    c.put(lx + 1, ly + 4, col["boot_hi"])

    # Front leg (right)
    rx, ry = 16 + right_leg_dx, 24 + right_leg_dy
    c.rect(rx, ry, 3, 4, col["pants"])
    c.rect(rx, ry + 4, 4, 2, col["boot"])
    c.put(rx + 1, ry + 4, col["boot_hi"])

    # Layered flared ranger tunic & capelet
    c.rect(13, 15 + by, 6, 6, col["tunic"])
    c.rect(15, 16 + by, 3, 4, col["tunic_hi"])
    c.rect(12, 20 + by, 8, 4, col["skirt"])
    c.rect(13, 20 + by, 6, 2, col["tunic"])
    c.rect(12, 14 + by, 7, 4, col["cloak_mid"])
    c.rect(13, 14 + by, 5, 2, col["cloak_light"])
    c.rect(13, 19 + by, 6, 2, col["belt"])
    c.rect(16, 19 + by, 2, 2, col["amber"])

    # Ribbon scarf clasp
    c.rect(15, 14 + by, 4, 2, col["band"])

    # Swaying ponytail behind head
    pt_dx = cloak_tail_dx
    c.rect(9 + pt_dx, 8 + by, 3, 5, col["hair_dark"])
    c.rect(10 + pt_dx, 9 + by, 2, 4, col["hair_mid"])
    c.put(10 + pt_dx, 12 + by, col["hair_hi"])
    c.put(12, 8 + by, col["band"])

    # Face & auburn bangs
    c.rect(13, 7 + by, 7, 7, col["skin"])
    c.rect(13, 12 + by, 5, 2, col["skin_shade"])
    c.put(18, 10 + by, col["eye"])
    c.rect(13, 5 + by, 6, 2, col["hair_hi"])
    c.rect(12, 6 + by, 8, 2, col["hair_mid"])
    c.rect(12, 8 + by, 3, 4, col["hair_dark"])
    c.put(19, 8 + by, col["hair_hi"])
    c.rect(13, 7 + by, 7, 1, col["band"])

    draw_arm_and_weapon(c, col, by, front_arm_mode)


IDLE_CONFIGS = [
    (0, 0, 0),
    (1, 0, -1),
    (1, 1, -1),
    (0, 0, 0),
]

WALK_CONFIGS = [
    (0, 0, -1, -2, 0, 2, -1, "swing_back"),
    (-1, -1, -2, 0, 0, 1, -2, "rest"),
    (0, 0, -1, 2, -1, -2, 0, "swing_fwd"),
    (-1, -1, -2, 1, -2, 0, 0, "rest"),
]

ACT_CONFIGS = [
    (-1, -1, -1, -1, 0, 1, 0, "windup"),
    (0, 0, -2, -1, 0, 2, 0, "slash"),
    (1, 0, -2, -1, 0, 3, 0, "impact"),
    (0, 0, -1, 0, 0, 2, 0, "follow"),
]


def build_strip(draw_fn, mode: str) -> PixelCanvas:
    frames: List[PixelCanvas] = []
    if mode == "idle":
        for body_dy, pack_dy, cloak_dx in IDLE_CONFIGS:
            c = PixelCanvas(32, 32)
            draw_fn(c, body_dy=body_dy, pack_dy=pack_dy, cloak_tail_dx=cloak_dx, front_arm_mode="rest")
            c.add_outline(OUTLINE)
            frames.append(c)
    elif mode == "walk":
        for bdy, pdy, cdx, ldx, ldy, rdx, rdy, arm in WALK_CONFIGS:
            c = PixelCanvas(32, 32)
            draw_fn(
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
    elif mode == "act":
        for bdy, pdy, cdx, ldx, ldy, rdx, rdy, arm in ACT_CONFIGS:
            c = PixelCanvas(32, 32)
            draw_fn(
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
    else:
        raise ValueError(f"Unknown mode: {mode}")
    return compose_strip(frames)


def main() -> None:
    repo_root = Path(__file__).resolve().parent.parent
    out_dir = repo_root / "composeApp" / "src" / "commonMain" / "composeResources" / "drawable"

    outputs = {
        "hero_boy_idle.png": build_strip(draw_boy_frame, "idle"),
        "hero_boy_walk.png": build_strip(draw_boy_frame, "walk"),
        "hero_boy_act.png": build_strip(draw_boy_frame, "act"),
        "hero_girl_idle.png": build_strip(draw_girl_frame, "idle"),
        "hero_girl_walk.png": build_strip(draw_girl_frame, "walk"),
        "hero_girl_act.png": build_strip(draw_girl_frame, "act"),
    }

    for filename, strip in outputs.items():
        target = out_dir / filename
        save_rgba_png(strip, target)
        print(f"Generated {target} ({strip.width}x{strip.height})")


if __name__ == "__main__":
    main()
