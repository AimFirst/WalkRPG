#!/usr/bin/env python3
"""
Generates the 14 new pixel-art horizontal PNG sprite strips introduced in Milestone 2.
"""

from __future__ import annotations

from pathlib import Path
from typing import Dict

from generate_all_missing_sprites import (
    OUTLINE,
    PixelCanvas,
    hex_rgba,
    save_rgba_png,
    shade,
)


def _add_outline(canvas: PixelCanvas, outline: tuple[int, int, int, int] = OUTLINE) -> PixelCanvas:
    out = canvas.copy()
    for y in range(canvas.height):
        for x in range(canvas.width):
            if canvas.get(x, y)[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < canvas.width and 0 <= ny < canvas.height and canvas.get(nx, ny)[3] > 0:
                        out.put(x, y, outline)
                        break
    return out


def _make_2frame_item(draw_fn) -> PixelCanvas:
    strip = PixelCanvas(48, 24)
    for idx in range(2):
        f = PixelCanvas(24, 24)
        draw_fn(f, idx)
        f = _add_outline(f)
        for y in range(24):
            for x in range(24):
                c = f.get(x, y)
                if c[3] > 0:
                    strip.put(idx * 24 + x, y, c)
    return strip


def draw_iron_ore(c: PixelCanvas, frame: int) -> None:
    rock = hex_rgba("#5D6B78")
    rock_dk = hex_rgba("#3B4652")
    ore = hex_rgba("#A8BAC9")
    ore_hi = hex_rgba("#E1EEF7")
    c.oval(12, 13, 6.5, 5.2, rock)
    c.oval(13, 15, 5.5, 3.4, rock_dk)
    c.rect(8, 10, 4, 3, ore)
    c.rect(13, 12, 4, 3, ore)
    c.rect(10, 14, 3, 2, ore)
    if frame == 1:
        c.put(9, 10, ore_hi)
        c.put(14, 12, ore_hi)
        c.put(16, 7, ore_hi)
    else:
        c.put(10, 11, ore_hi)
        c.put(15, 13, ore_hi)


def draw_tier_essence(c: PixelCanvas, frame: int, primary: str, glow: str, core: str) -> None:
    p = hex_rgba(primary)
    p_dk = shade(p, 0.72)
    g = hex_rgba(glow)
    w = hex_rgba(core)
    bob = -1 if frame == 1 else 0
    for dy in range(-5, 6):
        half_w = max(1, 5 - abs(dy))
        for dx in range(-half_w, half_w + 1):
            col = p_dk if dx > 1 or dy > 2 else p
            c.put(12 + dx, 12 + dy + bob, col)
    c.rect(11, 10 + bob, 2, 4, g)
    c.put(11, 9 + bob, w)
    c.put(6, 8 + (1 - frame), g)
    c.put(17, 14 - frame, g)


def draw_egg_shard(c: PixelCanvas, frame: int) -> None:
    shell = hex_rgba("#F2E8D5")
    shell_sh = hex_rgba("#C8B79F")
    fleck = hex_rgba("#7AC785")
    hi = hex_rgba("#FFFFFF")
    bob = -1 if frame == 1 else 0
    c.oval(12, 13 + bob, 5.5, 4.5, shell)
    c.rect(7, 8 + bob, 10, 4, (0, 0, 0, 0))
    # Jagged top edge
    for x, top_y in [(7, 11), (8, 10), (9, 12), (10, 9), (11, 11), (12, 9), (13, 11), (14, 10), (15, 12), (16, 11)]:
        for y in range(top_y + bob, 15 + bob):
            c.put(x, y, shell if y < 14 + bob else shell_sh)
    c.rect(9, 13 + bob, 2, 2, fleck)
    c.rect(13, 12 + bob, 2, 2, fleck)
    if frame == 1:
        c.put(10, 10 + bob, hi)
        c.put(16, 7, hi)


def draw_starfrost_blade(c: PixelCanvas, frame: int) -> None:
    blade = hex_rgba("#99E2FF")
    blade_hi = hex_rgba("#EBF9FF")
    edge = hex_rgba("#4B9CD3")
    hilt = hex_rgba("#C99E46")
    grip = hex_rgba("#3D5366")
    for i in range(10):
        bx = 16 - i
        by = 6 + i
        c.put(bx, by, blade)
        c.put(bx - 1, by, blade_hi if i < 6 else edge)
        c.put(bx, by + 1, edge)
    # Crossguard & grip
    c.rect(6, 14, 5, 2, hilt)
    c.rect(5, 16, 2, 3, grip)
    c.put(4, 18, hilt)
    if frame == 1:
        c.put(16, 5, blade_hi)
        c.put(14, 7, blade_hi)


def draw_glacierforged_mail(c: PixelCanvas, frame: int) -> None:
    plate = hex_rgba("#6EB4D1")
    plate_dk = hex_rgba("#3E6E8A")
    trim = hex_rgba("#D8F3FF")
    core = hex_rgba("#52D1FF")
    c.rect(7, 7, 10, 10, plate)
    c.rect(6, 8, 2, 5, plate_dk)
    c.rect(16, 8, 2, 5, plate_dk)
    c.rect(9, 6, 6, 2, trim)
    c.rect(8, 13, 8, 4, plate_dk)
    c.rect(11, 9, 2, 3, trim if frame == 1 else core)
    c.put(7, 7, trim)
    c.put(16, 7, trim)


def draw_starlight_aegis_rune(c: PixelCanvas, frame: int) -> None:
    stone = hex_rgba("#3A3459")
    rim = hex_rgba("#7668B8")
    glow = hex_rgba("#FFE27A") if frame == 1 else hex_rgba("#B388FF")
    hi = hex_rgba("#FFF7CC")
    c.oval(12, 12, 6.2, 7.2, stone)
    c.oval(12, 12, 4.8, 5.8, rim)
    c.oval(12, 12, 3.6, 4.6, stone)
    c.rect(11, 8, 2, 8, glow)
    c.rect(9, 11, 6, 2, glow)
    c.put(11, 11, hi)


def build_node_iron_vein() -> PixelCanvas:
    strip = PixelCanvas(64, 32)
    rock = hex_rgba("#556270")
    rock_dk = hex_rgba("#343E47")
    ore = hex_rgba("#B5C8D8")
    hi = hex_rgba("#F2FAFF")
    for idx in range(2):
        f = PixelCanvas(32, 32)
        dy = 1 if idx == 1 else 0
        f.oval(16, 21 + dy, 9.5, 7.0, rock)
        f.oval(17, 23 + dy, 8.0, 4.5, rock_dk)
        f.oval(13, 16 + dy, 5.0, 4.0, rock)
        f.rect(11, 15 + dy, 4, 3, ore)
        f.rect(18, 18 + dy, 5, 3, ore)
        f.rect(13, 21 + dy, 4, 3, ore)
        f.put(12, 15 + dy, hi)
        f.put(19, 18 + dy, hi)
        if idx == 1:
            f.put(22, 12, hi)
        f = _add_outline(f)
        for y in range(32):
            for x in range(32):
                col = f.get(x, y)
                if col[3] > 0:
                    strip.put(idx * 32 + x, y, col)
    return strip


def build_campfire_building_strip(tier: str) -> PixelCanvas:
    strip = PixelCanvas(192, 48)
    stone = {
        "base": hex_rgba("#6E7780"),
        "outpost": hex_rgba("#76808A"),
        "guildhall": hex_rgba("#8A929B"),
        "citadel": hex_rgba("#9CA6B2"),
    }[tier]
    stone_dk = shade(stone, 0.68)
    wood = hex_rgba("#7B4B2A")
    flame_out = hex_rgba("#E85D2A")
    flame_mid = hex_rgba("#FF9E2C")
    flame_in = hex_rgba("#FFF08A")
    astral = hex_rgba("#7BE4FF")

    for idx in range(4):
        f = PixelCanvas(48, 48)
        # Hearth stone ring
        f.oval(24, 34, 13.0, 6.5, stone_dk)
        f.oval(24, 33, 12.0, 5.5, stone)
        f.oval(24, 33, 7.5, 3.2, hex_rgba("#2B1C16"))
        # Crossed logs
        f.rect(17, 31, 14, 3, wood)
        f.rect(20, 29, 8, 5, shade(wood, 0.85))
        # Animated flame height & sway
        sway = (-1, 0, 1, 0)[idx]
        height_boost = (0, 2, 1, 3)[idx]
        if tier in ("guildhall", "citadel"):
            # Stone hearth arch pillars behind fire
            f.rect(12, 22, 4, 11, stone)
            f.rect(32, 22, 4, 11, stone)
            f.rect(12, 20, 24, 3, stone_dk)
        if tier == "citadel":
            f.rect(20, 16, 8, 4, hex_rgba("#D6A84A"))
            f.rect(22, 14, 4, 2, astral)

        flame_h = 10 + height_boost + (2 if tier != "base" else 0)
        for dy in range(flame_h):
            t = dy / max(1, flame_h - 1)
            rx = max(1.2, (1.0 - t) * 5.8)
            cx = 24 + sway * (1 if t > 0.5 else 0)
            cy = 31 - dy
            col = flame_out if t > 0.65 else (flame_mid if t > 0.3 else flame_in)
            f.oval(cx, cy, rx, 1.4, col)

        if tier == "citadel":
            f.put(16 + (idx % 2), 14, astral)
            f.put(31 - (idx % 2), 15, astral)

        f = _add_outline(f)
        for y in range(48):
            for x in range(48):
                col = f.get(x, y)
                if col[3] > 0:
                    strip.put(idx * 48 + x, y, col)
    return strip


def build_tribe_quest_walk() -> PixelCanvas:
    c = PixelCanvas(32, 32)
    boot = hex_rgba("#8A5430")
    sole = hex_rgba("#4A2B18")
    cuff = hex_rgba("#67B868")
    gold = hex_rgba("#FFCB47")
    c.rect(8, 9, 7, 11, boot)
    c.rect(7, 18, 12, 5, boot)
    c.rect(7, 22, 13, 2, sole)
    c.rect(8, 8, 7, 3, cuff)
    # Trail banner star
    c.rect(20, 9, 2, 6, gold)
    c.rect(18, 11, 6, 2, gold)
    return _add_outline(c)


def build_tribe_quest_bounties() -> PixelCanvas:
    c = PixelCanvas(32, 32)
    steel = hex_rgba("#C8D8E6")
    steel_dk = hex_rgba("#7E93A6")
    gold = hex_rgba("#F2B84B")
    # Crossed blades
    for i in range(13):
        c.rect(8 + i, 20 - i, 2, 2, steel)
        c.rect(22 - i, 20 - i, 2, 2, steel_dk)
    c.rect(7, 19, 4, 4, gold)
    c.rect(21, 19, 4, 4, gold)
    c.rect(14, 12, 4, 4, gold)
    return _add_outline(c)


def main() -> None:
    repo_root = Path(__file__).resolve().parent.parent
    drawable = repo_root / "composeApp/src/commonMain/composeResources/drawable"
    drawable.mkdir(parents=True, exist_ok=True)

    outputs: Dict[str, PixelCanvas] = {
        "item_iron_ore": _make_2frame_item(draw_iron_ore),
        "node_iron_vein": build_node_iron_vein(),
        "item_tier_2_essence": _make_2frame_item(
            lambda c, f: draw_tier_essence(c, f, "#4AD6A7", "#9EFFE0", "#FFFFFF")
        ),
        "item_tier_3_essence": _make_2frame_item(
            lambda c, f: draw_tier_essence(c, f, "#9A7BFF", "#D5C6FF", "#FFF6B3")
        ),
        "item_egg_shard": _make_2frame_item(draw_egg_shard),
        "item_starfrost_blade": _make_2frame_item(draw_starfrost_blade),
        "item_glacierforged_mail": _make_2frame_item(draw_glacierforged_mail),
        "item_starlight_aegis_rune": _make_2frame_item(draw_starlight_aegis_rune),
        "building_central_campfire": build_campfire_building_strip("base"),
        "building_central_campfire_outpost": build_campfire_building_strip("outpost"),
        "building_central_campfire_guildhall": build_campfire_building_strip("guildhall"),
        "building_central_campfire_citadel": build_campfire_building_strip("citadel"),
        "quest_tribe_tribe_walk_10000_steps": build_tribe_quest_walk(),
        "quest_tribe_tribe_win_6_bounties": build_tribe_quest_bounties(),
    }

    for key, canvas in sorted(outputs.items()):
        target = drawable / f"{key}.png"
        save_rgba_png(canvas, target)
        print(f"[m2-gen] {target.relative_to(repo_root)} ({canvas.width}x{canvas.height})")


if __name__ == "__main__":
    main()
