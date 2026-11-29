#!/usr/bin/env python3
"""
Generate Kinhearth app icons across Android, Desktop (JVM), and Web (Wasm).

Uses Pillow (PIL.Image with Image.NEAREST) when available, and includes a
dependency-free pure-Python RGBA PNG/ICO fallback so it runs reliably in any
Python 3 environment (including Xcode Command Line Tools Python).

Outputs:
  - assets_src/kinhearth_icon_foreground.png (512x512, 66% safe zone)
  - assets_src/kinhearth_icon_background.png (512x512, deep twilight forest)
  - assets_src/kinhearth_icon_monochrome.png (512x512, Material You silhouette)
  - composeApp/src/androidMain/res/mipmap-{mdpi..xxxhdpi}/
      ic_launcher_foreground.png, ic_launcher_background.png,
      ic_launcher_monochrome.png, ic_launcher.png, ic_launcher_round.png
  - composeApp/src/desktopMain/resources/icon.png, icon.ico, icon.icns
  - composeApp/src/wasmJsMain/resources/favicon.ico, icon-192.png, icon-512.png
"""

from __future__ import annotations

import argparse
import math
import os
import shutil
import struct
import subprocess
import tempfile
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

GRID_SIZE = 64
MASTER_SIZE = 512
SCALE = MASTER_SIZE // GRID_SIZE  # 8

# Android Adaptive Icon densities: 108dp base layer + 48dp legacy icon
ANDROID_DENSITIES: Dict[str, Tuple[int, int]] = {
    "mdpi": (108, 48),
    "hdpi": (162, 72),
    "xhdpi": (216, 96),
    "xxhdpi": (324, 144),
    "xxxhdpi": (432, 192),
}


def hex_rgba(hex_str: str, alpha: int = 255) -> RGBA:
    s = hex_str.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), alpha)


# ---------------------------------------------------------------------------
# Pure-Python RGBA Image Fallback + Unified Wrapper
# ---------------------------------------------------------------------------


def _paeth_predictor(a: int, b: int, c: int) -> int:
    p = a + b - c
    pa = abs(p - a)
    pb = abs(p - b)
    pc = abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    if pb <= pc:
        return b
    return c


class SimpleImage:
    """Minimal RGBA image buffer with nearest-neighbor scaling & PNG/ICO I/O."""

    def __init__(self, width: int, height: int, data: Optional[bytearray] = None):
        self.width = width
        self.height = height
        if data is None:
            self.data = bytearray(width * height * 4)
        else:
            if len(data) != width * height * 4:
                raise ValueError("Buffer size mismatch")
            self.data = data

    @classmethod
    def new(cls, width: int, height: int, color: RGBA = (0, 0, 0, 0)) -> "SimpleImage":
        img = cls(width, height)
        if color != (0, 0, 0, 0):
            px = bytes(color)
            img.data = bytearray(px * (width * height))
        return img

    def copy(self) -> "SimpleImage":
        return SimpleImage(self.width, self.height, bytearray(self.data))

    def getpixel(self, x: int, y: int) -> RGBA:
        i = (y * self.width + x) * 4
        return (self.data[i], self.data[i + 1], self.data[i + 2], self.data[i + 3])

    def putpixel(self, x: int, y: int, color: RGBA) -> None:
        if 0 <= x < self.width and 0 <= y < self.height:
            i = (y * self.width + x) * 4
            self.data[i] = color[0]
            self.data[i + 1] = color[1]
            self.data[i + 2] = color[2]
            self.data[i + 3] = color[3]

    def resize_nearest(self, target_w: int, target_h: int) -> "SimpleImage":
        if target_w == self.width and target_h == self.height:
            return self.copy()
        out = bytearray(target_w * target_h * 4)
        src = self.data
        sw, sh = self.width, self.height
        for ty in range(target_h):
            sy = (ty * sh) // target_h
            row_src_base = sy * sw * 4
            row_dst_base = ty * target_w * 4
            for tx in range(target_w):
                sx = (tx * sw) // target_w
                si = row_src_base + sx * 4
                di = row_dst_base + tx * 4
                out[di : di + 4] = src[si : si + 4]
        return SimpleImage(target_w, target_h, out)

    def crop(self, box: Tuple[int, int, int, int]) -> "SimpleImage":
        left, top, right, bottom = box
        cw = right - left
        ch = bottom - top
        out = bytearray(cw * ch * 4)
        for y in range(ch):
            src_start = ((top + y) * self.width + left) * 4
            dst_start = (y * cw) * 4
            out[dst_start : dst_start + cw * 4] = self.data[
                src_start : src_start + cw * 4
            ]
        return SimpleImage(cw, ch, out)

    def alpha_composite(self, fg: "SimpleImage") -> "SimpleImage":
        if fg.width != self.width or fg.height != self.height:
            raise ValueError("Composite dimensions must match")
        out = bytearray(self.data)
        fg_data = fg.data
        for i in range(0, len(out), 4):
            fa = fg_data[i + 3]
            if fa == 0:
                continue
            if fa == 255:
                out[i : i + 4] = fg_data[i : i + 4]
                continue
            ba = out[i + 3]
            inv_fa = 255 - fa
            oa = fa + (ba * inv_fa + 127) // 255
            if oa == 0:
                out[i : i + 4] = b"\x00\x00\x00\x00"
                continue
            for c in range(3):
                fc = fg_data[i + c]
                bc = out[i + c]
                num = fc * fa * 255 + bc * ba * inv_fa
                out[i + c] = min(255, (num + (oa * 255) // 2) // (oa * 255))
            out[i + 3] = oa
        return SimpleImage(self.width, self.height, out)

    def paste_centered(self, child: "SimpleImage") -> "SimpleImage":
        out = self.copy()
        ox = (self.width - child.width) // 2
        oy = (self.height - child.height) // 2
        for y in range(child.height):
            dy = oy + y
            if dy < 0 or dy >= self.height:
                continue
            for x in range(child.width):
                dx = ox + x
                if dx < 0 or dx >= self.width:
                    continue
                px = child.getpixel(x, y)
                if px[3] > 0:
                    out.putpixel(dx, dy, px)
        return out

    def to_png_bytes(self) -> bytes:
        raw_rows = bytearray()
        stride = self.width * 4
        for y in range(self.height):
            raw_rows.append(0)  # Filter type 0 (None)
            start = y * stride
            raw_rows.extend(self.data[start : start + stride])

        compressed = zlib.compress(bytes(raw_rows), level=9)

        def chunk(tag: bytes, payload: bytes) -> bytes:
            crc = zlib.crc32(tag + payload) & 0xFFFFFFFF
            return struct.pack(">I", len(payload)) + tag + payload + struct.pack(">I", crc)

        ihdr = struct.pack(">IIBBBBB", self.width, self.height, 8, 6, 0, 0, 0)
        return (
            b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", ihdr)
            + chunk(b"IDAT", compressed)
            + chunk(b"IEND", b"")
        )

    def save_png(self, path: Path) -> None:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(self.to_png_bytes())

    @classmethod
    def load_png(cls, path: Path) -> "SimpleImage":
        raw = path.read_bytes()
        if raw[:8] != b"\x89PNG\r\n\x1a\n":
            raise ValueError(f"Not a PNG file: {path}")
        pos = 8
        width = height = bit_depth = color_type = 0
        idat_chunks: List[bytes] = []
        while pos < len(raw):
            length = struct.unpack(">I", raw[pos : pos + 4])[0]
            ctype = raw[pos + 4 : pos + 8]
            payload = raw[pos + 8 : pos + 8 + length]
            pos += 12 + length
            if ctype == b"IHDR":
                width, height, bit_depth, color_type, _, _, _ = struct.unpack(
                    ">IIBBBBB", payload
                )
            elif ctype == b"IDAT":
                idat_chunks.append(payload)
            elif ctype == b"IEND":
                break
        if bit_depth != 8 or color_type not in (2, 6):
            raise ValueError(
                f"Unsupported PNG format ({bit_depth}-bit, color_type={color_type}) in {path}"
            )
        bpp = 4 if color_type == 6 else 3
        stride = width * bpp
        decompressed = zlib.decompress(b"".join(idat_chunks))
        out = bytearray(width * height * 4)
        prev_row = bytearray(stride)
        in_pos = 0
        for y in range(height):
            flt = decompressed[in_pos]
            in_pos += 1
            row = bytearray(decompressed[in_pos : in_pos + stride])
            in_pos += stride
            if flt == 1:  # Sub
                for i in range(bpp, stride):
                    row[i] = (row[i] + row[i - bpp]) & 0xFF
            elif flt == 2:  # Up
                for i in range(stride):
                    row[i] = (row[i] + prev_row[i]) & 0xFF
            elif flt == 3:  # Average
                for i in range(stride):
                    a = row[i - bpp] if i >= bpp else 0
                    row[i] = (row[i] + ((a + prev_row[i]) >> 1)) & 0xFF
            elif flt == 4:  # Paeth
                for i in range(stride):
                    a = row[i - bpp] if i >= bpp else 0
                    b = prev_row[i]
                    c = prev_row[i - bpp] if i >= bpp else 0
                    row[i] = (row[i] + _paeth_predictor(a, b, c)) & 0xFF
            elif flt != 0:
                raise ValueError(f"Unsupported PNG filter {flt}")
            prev_row = row
            dst_base = y * width * 4
            if bpp == 4:
                out[dst_base : dst_base + width * 4] = row
            else:
                for x in range(width):
                    si = x * 3
                    di = dst_base + x * 4
                    out[di] = row[si]
                    out[di + 1] = row[si + 1]
                    out[di + 2] = row[si + 2]
                    out[di + 3] = 255
        return cls(width, height, out)


def to_pil(img: SimpleImage) -> "PilImage.Image":
    return PilImage.frombytes("RGBA", (img.width, img.height), bytes(img.data))


def from_pil(pil_img: "PilImage.Image") -> SimpleImage:
    rgba = pil_img.convert("RGBA")
    return SimpleImage(rgba.width, rgba.height, bytearray(rgba.tobytes()))


def load_image(path: Path) -> SimpleImage:
    if HAS_PILLOW:
        with PilImage.open(path) as im:
            return from_pil(im)
    return SimpleImage.load_png(path)


def save_png(img: SimpleImage, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    if HAS_PILLOW:
        to_pil(img).save(path, format="PNG")
    else:
        img.save_png(path)


def resize_nearest(img: SimpleImage, size: int) -> SimpleImage:
    if HAS_PILLOW:
        return from_pil(to_pil(img).resize((size, size), PilImage.NEAREST))
    return img.resize_nearest(size, size)


def crop_image(img: SimpleImage, box: Tuple[int, int, int, int]) -> SimpleImage:
    if HAS_PILLOW:
        return from_pil(to_pil(img).crop(box))
    return img.crop(box)


def alpha_composite(bg: SimpleImage, fg: SimpleImage) -> SimpleImage:
    if HAS_PILLOW:
        return from_pil(PilImage.alpha_composite(to_pil(bg), to_pil(fg)))
    return bg.alpha_composite(fg)


def save_ico(base_img: SimpleImage, path: Path, sizes: Sequence[int]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    if HAS_PILLOW:
        largest = max(sizes)
        pil_largest = to_pil(resize_nearest(base_img, largest))
        pil_largest.save(
            path,
            format="ICO",
            sizes=[(s, s) for s in sizes],
        )
        return

    # Pure-Python PNG-in-ICO writer (supported on Windows Vista+, macOS, all browsers)
    payloads: List[Tuple[int, bytes]] = []
    for s in sizes:
        resized = resize_nearest(base_img, s)
        payloads.append((s, resized.to_png_bytes()))

    count = len(payloads)
    header = struct.pack("<HHH", 0, 1, count)
    offset = 6 + 16 * count
    entries = bytearray()
    blobs = bytearray()
    for s, png_bytes in payloads:
        dim_byte = 0 if s >= 256 else s
        entries.extend(
            struct.pack(
                "<BBBBHHII",
                dim_byte,
                dim_byte,
                0,
                0,
                1,
                32,
                len(png_bytes),
                offset,
            )
        )
        blobs.extend(png_bytes)
        offset += len(png_bytes)
    path.write_bytes(header + bytes(entries) + bytes(blobs))


# ---------------------------------------------------------------------------
# Masking Helpers (for Legacy Android, Desktop, macOS Dock)
# ---------------------------------------------------------------------------


def apply_circle_mask(img: SimpleImage) -> SimpleImage:
    out = img.copy()
    w, h = out.width, out.height
    cx = (w - 1) / 2.0
    cy = (h - 1) / 2.0
    radius = min(w, h) / 2.0
    for y in range(h):
        for x in range(w):
            dist = math.hypot(x - cx, y - cy)
            if dist > radius:
                r, g, b, _ = out.getpixel(x, y)
                out.putpixel(x, y, (r, g, b, 0))
    return out


def apply_rounded_rect_mask(img: SimpleImage, radius_ratio: float = 0.2) -> SimpleImage:
    out = img.copy()
    w, h = out.width, out.height
    rad = max(2.0, min(w, h) * radius_ratio)
    for y in range(h):
        for x in range(w):
            dx = max(rad - x - 0.5, 0.0, (x + 0.5) - (w - rad))
            dy = max(rad - y - 0.5, 0.0, (y + 0.5) - (h - rad))
            if dx > 0.0 and dy > 0.0 and math.hypot(dx, dy) > rad:
                r, g, b, _ = out.getpixel(x, y)
                out.putpixel(x, y, (r, g, b, 0))
    return out


# ---------------------------------------------------------------------------
# Master 64x64 Cozy Fantasy Pixel-Art Generation
# ---------------------------------------------------------------------------


def build_background_grid() -> SimpleImage:
    """Create the 64x64 deep twilight forest background (#1B263B base)."""
    img = SimpleImage.new(GRID_SIZE, GRID_SIZE, hex_rgba("#1B263B"))

    sky_top = hex_rgba("#121B2D")
    sky_mid = hex_rgba("#162135")
    sky_base = hex_rgba("#1B263B")
    glow_outer = hex_rgba("#22304A")
    glow_inner = hex_rgba("#2B3B59")
    glow_warm = hex_rgba("#383E52")
    pine_far = hex_rgba("#131D30")
    pine_near = hex_rgba("#0E1626")
    ground_dark = hex_rgba("#0B121F")
    ground_moss = hex_rgba("#13232C")

    # Subtle twilight sky gradient bands (crisp pixel dithering)
    for y in range(GRID_SIZE):
        for x in range(GRID_SIZE):
            if y < 12:
                color = sky_top
            elif y < 18:
                color = sky_mid if (x + y) % 2 == 0 else sky_top
            elif y < 26:
                color = sky_mid
            elif y < 32:
                color = sky_base if (x + y) % 2 == 0 else sky_mid
            else:
                color = sky_base
            img.putpixel(x, y, color)

    # Soft dithered hearth glow behind the central clearing
    cx, cy = 28.0, 34.0
    for y in range(16, 52):
        for x in range(10, 54):
            d = math.hypot(x - cx, y - cy)
            if d < 9.5:
                img.putpixel(x, y, glow_warm if (x + y) % 2 == 0 else glow_inner)
            elif d < 14.5:
                img.putpixel(x, y, glow_inner)
            elif d < 19.5 and (x + y) % 2 == 0:
                img.putpixel(x, y, glow_outer)

    # Distant twilight pine tree silhouettes along left/right edges & bottom
    pine_peaks = [
        (4, 34, 6),
        (10, 37, 5),
        (53, 35, 6),
        (59, 32, 6),
        (1, 41, 5),
        (62, 40, 5),
    ]
    for px, top_y, half_w in pine_peaks:
        for y in range(top_y, 54):
            span = min(half_w, ((y - top_y) // 2) + 1)
            for dx in range(-span, span + 1):
                img.putpixel(px + dx, y, pine_far)

    # Forest clearing ground & lower pine border
    for y in range(47, GRID_SIZE):
        for x in range(GRID_SIZE):
            if y == 47:
                img.putpixel(x, y, ground_moss if x % 3 != 0 else pine_near)
            elif y < 52:
                img.putpixel(x, y, pine_near if (x + y) % 4 != 0 else ground_moss)
            else:
                img.putpixel(x, y, ground_dark if y > 56 else pine_near)

    # Twinkling stars in upper twilight sky (kept clear of 384x384 crop edge y=8)
    stars = [
        (13, 12, "#C9D8F0"),
        (22, 11, "#F7D794"),
        (36, 12, "#DCE7FA"),
        (48, 14, "#9FB4D9"),
        (17, 17, "#9FB4D9"),
        (45, 11, "#F7D794"),
        (52, 21, "#C9D8F0"),
        (10, 22, "#9FB4D9"),
    ]
    for sx, sy, scol in stars:
        img.putpixel(sx, sy, hex_rgba(scol))

    return img


# Palette for the foreground campfire & emerald/amber hatchling dragon
FG_PALETTE: Dict[str, RGBA] = {
    ".": (0, 0, 0, 0),  # transparent
    "K": hex_rgba("#121521"),  # crisp dark pixel outline
    # Stone ring
    "s": hex_rgba("#4A5568"),  # stone shadow
    "S": hex_rgba("#718096"),  # stone mid
    "L": hex_rgba("#A0AEC0"),  # stone highlight
    # Campfire logs
    "w": hex_rgba("#472716"),  # wood shadow
    "W": hex_rgba("#6B3E26"),  # wood mid
    "b": hex_rgba("#8C5332"),  # wood highlight
    # Flame & sparks
    "R": hex_rgba("#D9481E"),  # outer crimson-orange flame
    "O": hex_rgba("#F47C20"),  # mid tangerine flame
    "Y": hex_rgba("#FBBF24"),  # inner amber flame
    "C": hex_rgba("#FFF4C2"),  # hot cream core
    # Dragon emerald scales
    "d": hex_rgba("#0E543B"),  # deep emerald shadow
    "E": hex_rgba("#1B8A5A"),  # primary emerald
    "G": hex_rgba("#2EB872"),  # bright emerald highlight
    "H": hex_rgba("#63E69F"),  # fire-lit rim highlight
    # Dragon amber belly, horns & wing membrane
    "a": hex_rgba("#C2620A"),  # amber shadow
    "A": hex_rgba("#F59E0B"),  # warm amber
    "M": hex_rgba("#FCD34D"),  # bright gold/amber
    # Eye & highlights
    "e": hex_rgba("#141926"),  # eye dark
    "P": hex_rgba("#FFFFFF"),  # eye specular shine
}

# 64x64 sprite art: centered strictly within Android Adaptive 66% safe circle
# (center = (31.5, 31.5), max radius <= 20.5).
# Left: glowing fantasy campfire. Right: cute emerald & amber hatchling dragon.
FOREGROUND_ART: List[str] = [
    # 0         1         2         3         4         5         6
    # 0123456789012345678901234567890123456789012345678901234567890123
    "................................................................",  # 00
    "................................................................",  # 01
    "................................................................",  # 02
    "................................................................",  # 03
    "................................................................",  # 04
    "................................................................",  # 05
    "................................................................",  # 06
    "................................................................",  # 07
    "................................................................",  # 08
    "................................................................",  # 09
    "................................................................",  # 10
    "................................................................",  # 11
    "................................................................",  # 12
    "................................................................",  # 13
    "................................................................",  # 14
    "................................................................",  # 15
    "................................................................",  # 16
    "................................................................",  # 17
    ".......................Y........................................",  # 18
    "..................................KK....KK......................",  # 19
    "....................C............KMK....KMK.....................",  # 20
    "........................O........KAKK..KKAK.....................",  # 21
    "......................KK........KGGGGGKKGGGK....................",  # 22
    ".....................KROK......KHHHHHHHHGGGGK...................",  # 23
    "....................KRORK......KHHGGGGGGGGGGK...................",  # 24
    "....................KROYRK....KHHGGePGGGGGGEdK..................",  # 25
    "...................KROYORK....KHHGGeeGGGGGGEdK..................",  # 26
    "..................KROYYORK...KHGGGGGGGGGGGGEdK..................",  # 27
    "..................KROYCYORK..KGGGGGGGGGGGGGGdK..................",  # 28
    ".................KROYCCYORK..KGGGGGGGGGGGGEdK...................",  # 29
    ".................KROYCCYORK...KGGGGGGGGGGEdK....................",  # 30
    ".................KROYCCYORK....KKKGGGGGGEdK.KK..................",  # 31
    "..................KROYYORK.......KHAAAAEdK.KAKK.................",  # 32
    "..................KRROORRK......KHMAAAAEdKKAMAK.................",  # 33
    "..................KwbWWbwK.....KHMAAAAAEEGGAAdK.................",  # 34
    ".................KwWWbbWWwK...KHMAAAAAAEEdGAAdK.................",  # 35
    "................KwWbwKwbWWwK.KHMMAAAAAEEEdGddK..................",  # 36
    "...............KsLKwwwwwKLsK.KGGMAAAAAEEEdKK....................",  # 37
    "..............KsSLKKKKKKKLSsK.KKaAAAAAEEEdK.....YY..............",  # 38
    "..............KsSsKLsSLKsSsK....KaAAAaEEEdK....KCYK.............",  # 39
    "...............KKKsSSSSsKKK.....KaAAAaEEEdKK...KYOK.............",  # 40
    ".................KKKKKKKKK......KEEEEEEdEEGdKKKKdK..............",  # 41
    "................................KHHGKKEEdGGGGddK................",  # 42
    "................................KKKK.KEEdKGGGGK.................",  # 43
    ".....................................KKKK.KKKK..................",  # 44
    "................................................................",  # 45
    "................................................................",  # 46
    "................................................................",  # 47
    "................................................................",  # 48
    "................................................................",  # 49
    "................................................................",  # 50
    "................................................................",  # 51
    "................................................................",  # 52
    "................................................................",  # 53
    "................................................................",  # 54
    "................................................................",  # 55
    "................................................................",  # 56
    "................................................................",  # 57
    "................................................................",  # 58
    "................................................................",  # 59
    "................................................................",  # 60
    "................................................................",  # 61
    "................................................................",  # 62
    "................................................................",  # 63
]


def build_foreground_grid() -> SimpleImage:
    assert len(FOREGROUND_ART) == GRID_SIZE
    img = SimpleImage.new(GRID_SIZE, GRID_SIZE, (0, 0, 0, 0))
    cx = (GRID_SIZE - 1) / 2.0
    cy = (GRID_SIZE - 1) / 2.0
    max_safe_radius = 20.5  # Strictly inside Android Adaptive 66% safe circle (21.12)

    for y, row in enumerate(FOREGROUND_ART):
        assert len(row) == GRID_SIZE, f"Row {y} length {len(row)} != {GRID_SIZE}"
        for x, ch in enumerate(row):
            rgba = FG_PALETTE[ch]
            if rgba[3] > 0:
                dist = math.hypot(x - cx, y - cy)
                if dist > max_safe_radius:
                    raise ValueError(
                        f"Foreground pixel ({x},{y}) '{ch}' is outside safe zone: "
                        f"dist={dist:.2f} > {max_safe_radius}"
                    )
            img.putpixel(x, y, rgba)
    return img


def build_monochrome_grid(fg_grid: SimpleImage) -> SimpleImage:
    """
    Build a crisp white (#FFFFFF) Material You monochrome silhouette matching
    the foreground art, with intentional transparent cutouts so the campfire
    flame, dragon eye, and wing separation stay legible at small sizes.
    """
    img = SimpleImage.new(GRID_SIZE, GRID_SIZE, (0, 0, 0, 0))
    white = (255, 255, 255, 255)
    transparent = (0, 0, 0, 0)

    for y, row in enumerate(FOREGROUND_ART):
        for x, ch in enumerate(row):
            if fg_grid.getpixel(x, y)[3] == 0:
                continue
            # Keep crisp internal cutouts for Material You legibility
            if ch in ("C", "e"):
                img.putpixel(x, y, transparent)
            elif ch == "Y" and 18 <= x <= 25 and 27 <= y <= 32:
                # Inner flame teardrop cutout
                img.putpixel(x, y, transparent)
            elif ch == "K" and x == 40 and 33 <= y <= 37:
                # Subtle wing-body separation notch
                img.putpixel(x, y, transparent)
            elif ch == "K" and x == 29 and 35 <= y <= 37:
                # Clean gap between fire logs and dragon paw
                img.putpixel(x, y, transparent)
            else:
                img.putpixel(x, y, white)
    return img


def derive_monochrome_from_image(fg_master: SimpleImage) -> SimpleImage:
    """Fallback if user supplies a custom foreground master without monochrome."""
    out = SimpleImage.new(fg_master.width, fg_master.height, (0, 0, 0, 0))
    for y in range(fg_master.height):
        for x in range(fg_master.width):
            _, _, _, a = fg_master.getpixel(x, y)
            if a >= 128:
                out.putpixel(x, y, (255, 255, 255, a))
    return out


# ---------------------------------------------------------------------------
# macOS .icns Builder (iconutil with pure-Python PNG-in-ICNS fallback)
# ---------------------------------------------------------------------------


def _write_icns_direct(tiles: Dict[bytes, SimpleImage], dest_icns: Path) -> None:
    chunks = bytearray()
    for ostype, tile in tiles.items():
        png_bytes = tile.to_png_bytes()
        chunks.extend(ostype)
        chunks.extend(struct.pack(">I", 8 + len(png_bytes)))
        chunks.extend(png_bytes)
    total_len = 8 + len(chunks)
    dest_icns.parent.mkdir(parents=True, exist_ok=True)
    dest_icns.write_bytes(b"icns" + struct.pack(">I", total_len) + bytes(chunks))


def export_icns(base_composite: SimpleImage, dest_icns: Path) -> bool:
    # macOS HIG icon style: ~84% canvas rounded-square centered on transparent frame
    rounded_master = apply_rounded_rect_mask(base_composite, radius_ratio=0.22)

    def make_mac_tile(px: int) -> SimpleImage:
        inner = max(12, round(px * 0.84))
        tile = resize_nearest(rounded_master, inner)
        return SimpleImage.new(px, px, (0, 0, 0, 0)).paste_centered(tile)

    iconutil = shutil.which("iconutil") or "/usr/bin/iconutil"
    if os.path.exists(iconutil):
        mac_specs = [
            ("icon_16x16.png", 16),
            ("icon_16x16@2x.png", 32),
            ("icon_32x32.png", 32),
            ("icon_32x32@2x.png", 64),
            ("icon_128x128.png", 128),
            ("icon_128x128@2x.png", 256),
            ("icon_256x256.png", 256),
            ("icon_256x256@2x.png", 512),
            ("icon_512x512.png", 512),
            ("icon_512x512@2x.png", 1024),
        ]
        try:
            with tempfile.TemporaryDirectory() as tmpdir:
                iconset_dir = Path(tmpdir) / "Kinhearth.iconset"
                iconset_dir.mkdir(parents=True, exist_ok=True)
                for filename, px in mac_specs:
                    save_png(make_mac_tile(px), iconset_dir / filename)
                dest_icns.parent.mkdir(parents=True, exist_ok=True)
                subprocess.run(
                    [iconutil, "-c", "icns", str(iconset_dir), "-o", str(dest_icns)],
                    check=True,
                    capture_output=True,
                )
            return True
        except subprocess.CalledProcessError:
            pass

    # Pure-Python multi-resolution PNG-in-ICNS container (works everywhere)
    ostype_sizes = [
        (b"icp4", 16),
        (b"icp5", 32),
        (b"icp6", 64),
        (b"ic07", 128),
        (b"ic08", 256),
        (b"ic09", 512),
        (b"ic10", 1024),
        (b"ic11", 32),
        (b"ic12", 64),
        (b"ic13", 256),
        (b"ic14", 512),
    ]
    cached_tiles: Dict[int, SimpleImage] = {}
    chunks: Dict[bytes, SimpleImage] = {}
    for ostype, px in ostype_sizes:
        if px not in cached_tiles:
            cached_tiles[px] = make_mac_tile(px)
        chunks[ostype] = cached_tiles[px]
    _write_icns_direct(chunks, dest_icns)
    return True


# ---------------------------------------------------------------------------
# Main Export Pipeline
# ---------------------------------------------------------------------------


def generate_all(repo_root: Path, force: bool = False) -> None:
    assets_dir = repo_root / "assets_src"
    fg_master_path = assets_dir / "kinhearth_icon_foreground.png"
    bg_master_path = assets_dir / "kinhearth_icon_background.png"
    mono_master_path = assets_dir / "kinhearth_icon_monochrome.png"

    assets_dir.mkdir(parents=True, exist_ok=True)

    # 1. Master 512x512 assets (preserve user-provided foreground if present)
    if fg_master_path.exists() and not force:
        print(f"[keep] Using existing {fg_master_path.relative_to(repo_root)}")
        fg_master = resize_nearest(load_image(fg_master_path), MASTER_SIZE)
    else:
        fg_grid = build_foreground_grid()
        fg_master = resize_nearest(fg_grid, MASTER_SIZE)
        save_png(fg_master, fg_master_path)
        print(f"[gen]  {fg_master_path.relative_to(repo_root)}")

    if bg_master_path.exists() and not force:
        print(f"[keep] Using existing {bg_master_path.relative_to(repo_root)}")
        bg_master = resize_nearest(load_image(bg_master_path), MASTER_SIZE)
    else:
        bg_grid = build_background_grid()
        bg_master = resize_nearest(bg_grid, MASTER_SIZE)
        save_png(bg_master, bg_master_path)
        print(f"[gen]  {bg_master_path.relative_to(repo_root)}")

    if mono_master_path.exists() and not force:
        print(f"[keep] Using existing {mono_master_path.relative_to(repo_root)}")
        mono_master = resize_nearest(load_image(mono_master_path), MASTER_SIZE)
    else:
        if not fg_master_path.exists() or force or fg_master.width == MASTER_SIZE:
            # Generate crisp cutout monochrome when built from our pixel grid
            try:
                fg_grid = build_foreground_grid()
                mono_grid = build_monochrome_grid(fg_grid)
                mono_master = resize_nearest(mono_grid, MASTER_SIZE)
            except Exception:
                mono_master = derive_monochrome_from_image(fg_master)
        else:
            mono_master = derive_monochrome_from_image(fg_master)
        save_png(mono_master, mono_master_path)
        print(f"[gen]  {mono_master_path.relative_to(repo_root)}")

    # 2. Composite and crop central 384x384 (75%) so the 66% emblem fills legacy/Desktop/Web cleanly
    full_composite = alpha_composite(bg_master, fg_master)
    cropped_composite = crop_image(full_composite, (64, 64, 448, 448))
    rounded_composite = apply_rounded_rect_mask(cropped_composite, radius_ratio=0.18)

    # 3. Android mipmap-* (adaptive layers + legacy launcher icons)
    android_res = repo_root / "composeApp/src/androidMain/res"
    for density, (adaptive_px, legacy_px) in ANDROID_DENSITIES.items():
        mipmap_dir = android_res / f"mipmap-{density}"
        save_png(
            resize_nearest(fg_master, adaptive_px),
            mipmap_dir / "ic_launcher_foreground.png",
        )
        save_png(
            resize_nearest(bg_master, adaptive_px),
            mipmap_dir / "ic_launcher_background.png",
        )
        save_png(
            resize_nearest(mono_master, adaptive_px),
            mipmap_dir / "ic_launcher_monochrome.png",
        )
        save_png(
            resize_nearest(rounded_composite, legacy_px),
            mipmap_dir / "ic_launcher.png",
        )
        legacy_round = apply_circle_mask(resize_nearest(cropped_composite, legacy_px))
        save_png(legacy_round, mipmap_dir / "ic_launcher_round.png")
        print(
            f"[gen]  mipmap-{density}: adaptive={adaptive_px}px, legacy={legacy_px}px"
        )

    # 4. Desktop icons (icon.png, icon.ico, icon.icns)
    desktop_res = repo_root / "composeApp/src/desktopMain/resources"
    desktop_png = resize_nearest(rounded_composite, 512)
    save_png(desktop_png, desktop_res / "icon.png")
    save_ico(rounded_composite, desktop_res / "icon.ico", [16, 32, 48, 64, 128, 256])
    built_icns = export_icns(cropped_composite, desktop_res / "icon.icns")
    print(
        f"[gen]  desktopMain/resources: icon.png, icon.ico"
        + (", icon.icns" if built_icns else "")
    )

    # 5. Web Wasm icons (favicon.ico, icon-192.png, icon-512.png)
    web_res = repo_root / "composeApp/src/wasmJsMain/resources"
    save_ico(rounded_composite, web_res / "favicon.ico", [16, 32, 48])
    save_png(resize_nearest(cropped_composite, 192), web_res / "icon-192.png")
    save_png(resize_nearest(cropped_composite, 512), web_res / "icon-512.png")
    print("[gen]  wasmJsMain/resources: favicon.ico, icon-192.png, icon-512.png")


def main() -> None:
    parser = argparse.ArgumentParser(
        description="Generate Kinhearth pixel-art app icons for Android, Desktop, and Web."
    )
    parser.add_argument(
        "--force",
        action="store_true",
        help="Regenerate assets_src/*.png master files even if they already exist.",
    )
    args = parser.parse_args()

    repo_root = Path(__file__).resolve().parent.parent
    mode = "Pillow (Image.NEAREST)" if HAS_PILLOW else "pure-Python RGBA fallback (nearest-neighbor)"
    print(f"Kinhearth Icon Generator [{mode}]")
    generate_all(repo_root, force=args.force)
    print("Done.")


if __name__ == "__main__":
    main()
