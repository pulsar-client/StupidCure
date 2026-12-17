#!/usr/bin/env python3
"""Draws StupidCure's 16x16 textures. Standard library only."""
import os
import struct
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                    "src/main/resources/assets/stupidcure/textures")


def save(name, p):
    raw = b""
    for y in range(16):
        raw += b"\x00"
        for x in range(16):
            c = p.get((x, y))
            raw += bytes((*c, 255)) if c else bytes(4)

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data))

    path = os.path.join(ROOT, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n"
                + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw))
                + chunk(b"IEND", b""))


def rect(p, x0, y0, x1, y1, c):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            p[(x, y)] = c


def disc(p, cx, cy, r, c):
    for x in range(16):
        for y in range(16):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                p[(x, y)] = c


def dots(p, c, *points):
    for point in points:
        p[point] = c


def outline(p):
    edge = {(x + dx, y + dy) for x, y in p for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))}
    for x, y in edge - set(p):
        if 0 <= x < 16 and 0 <= y < 16:
            p[(x, y)] = (35, 28, 40)
    return p


def bottle(liquid, shine, cork):
    p = {}
    disc(p, 7.5, 10, 4.6, liquid)
    rect(p, 7, 4, 8, 6, (200, 230, 240))
    rect(p, 6, 2, 9, 3, cork)
    dots(p, shine, (5, 8), (4, 9), (4, 10))
    return p


def sludge():
    p, g = {}, (96, 150, 60)
    disc(p, 7.5, 9, 4.3, g)
    disc(p, 5, 11, 3, g)
    disc(p, 10.5, 11, 3, g)
    rect(p, 6, 3, 7, 6, g)
    dots(p, (170, 215, 95), (5, 8), (6, 7), (7, 7), (6, 4))
    dots(p, (60, 95, 40), (9, 9), (10, 12), (6, 12), (11, 10))
    return outline(p)


def spores():
    p = {}
    for cx, cy, r in ((5, 5, 2.3), (11, 7, 2.3), (6, 11, 2.8)):
        disc(p, cx, cy, r, (25, 100, 112))
        dots(p, (90, 235, 225), (cx, cy), (cx - 1, cy - 1))
    return outline(p)


def ash():
    p = {}
    for y, w in zip(range(7, 14), (1, 2, 3, 4, 5, 6, 6)):
        rect(p, 8 - w, y, 7 + w, y, (90, 84, 94))
    dots(p, (145, 140, 150), (7, 7), (6, 9), (10, 11), (4, 12))
    dots(p, (255, 130, 30), (8, 9), (6, 11), (11, 12), (9, 13))
    outline(p)
    dots(p, (255, 190, 60), (8, 4), (5, 5), (11, 6))
    return p


def herb():
    p, leaf = {}, (105, 210, 60)
    rect(p, 7, 5, 8, 13, (65, 135, 40))
    disc(p, 4.5, 7, 2.3, leaf)
    disc(p, 10.5, 5, 2.3, leaf)
    disc(p, 10.5, 10, 2, leaf)
    disc(p, 7.5, 3, 1.6, leaf)
    dots(p, (205, 255, 140), (4, 6), (10, 4), (10, 9), (7, 3))
    rect(p, 5, 13, 10, 14, (150, 100, 60))
    return outline(p)


def fragment():
    p = {}
    for x in range(16):
        for y in range(16):
            d = abs(x - 7.5) ** 0.6 + abs(y - 7.5) ** 0.6
            if d <= 3.7:
                p[(x, y)] = (255, 255, 255) if d <= 2.4 else (240, 225, 140)
    return outline(p)


def goop():
    p = bottle((110, 170, 55), (195, 235, 125), (140, 95, 55))
    dots(p, (65, 110, 40), (8, 9), (6, 12), (10, 11))
    return outline(p)


def juice():
    p = bottle((225, 105, 160), (255, 195, 220), (95, 65, 145))
    dots(p, (160, 55, 110), (6, 9), (7, 10), (8, 9), (9, 10), (7, 12), (8, 13), (9, 12))
    return outline(p)


def energy():
    p = {}
    rect(p, 6, 1, 9, 2, (180, 180, 190))
    rect(p, 4, 3, 11, 14, (195, 65, 30))
    rect(p, 5, 4, 5, 13, (250, 130, 60))
    dots(p, (255, 235, 80), (9, 5), (8, 6), (8, 7), (7, 8), (8, 8), (9, 8), (8, 9), (8, 10), (7, 11))
    return outline(p)


def soup():
    p = {}
    for y, w in ((9, 6), (10, 6), (11, 5), (12, 4), (13, 3)):
        rect(p, 8 - w, y, 7 + w, y, (140, 95, 55))
    rect(p, 2, 8, 13, 8, (235, 145, 40))
    rect(p, 4, 7, 11, 7, (235, 145, 40))
    rect(p, 7, 5, 8, 7, (45, 25, 65))
    dots(p, (200, 90, 255), (8, 5), (7, 6))
    dots(p, (90, 180, 60), (4, 8), (11, 7))
    outline(p)
    dots(p, (225, 225, 235), (4, 5), (3, 4), (4, 3), (12, 5), (11, 4), (12, 3))
    return p


def cure():
    p = bottle((55, 205, 220), (220, 255, 255), (240, 190, 50))
    rect(p, 7, 8, 8, 13, (255, 255, 255))
    rect(p, 5, 10, 10, 11, (255, 255, 255))
    return outline(p)


def mistifier():
    p = {}
    rect(p, 0, 0, 15, 15, (120, 125, 138))
    rect(p, 1, 1, 14, 14, (185, 190, 200))
    rect(p, 0, 2, 15, 3, (190, 110, 75))
    rect(p, 0, 12, 15, 13, (190, 110, 75))
    rect(p, 3, 5, 12, 10, (70, 75, 90))
    rect(p, 4, 6, 11, 9, (115, 215, 220))
    dots(p, (230, 255, 255), (5, 8), (6, 7), (7, 8), (8, 8), (9, 7), (10, 6))
    dots(p, (85, 90, 100), (1, 1), (14, 1), (1, 14), (14, 14))
    return p


ITEMS = {
    "fresh_zombie_sludge": sludge,
    "ancient_spores": spores,
    "cursed_ash": ash,
    "suspiciously_fresh_herb": herb,
    "nether_star_fragment": fragment,
    "zombie_goop": goop,
    "brain_juice": juice,
    "microwave_energy": energy,
    "grandmas_soup": soup,
    "ultimate_cure": cure,
}

if __name__ == "__main__":
    for item, draw in ITEMS.items():
        save("item/" + item, draw())
    save("block/mistifier", mistifier())
    print("Wrote", len(ITEMS) + 1, "textures to", ROOT)
