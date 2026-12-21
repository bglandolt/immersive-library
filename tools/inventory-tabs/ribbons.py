#!/usr/bin/env python3
"""Draws the inventory tabs' ribbon bookmarks (textures/gui/inventory_ribbons.png).

Run from anywhere: python3 tools/inventory-tabs/ribbons.py
It rewrites the texture byte for byte from the numbers below, so a tweak is a change here and a run.

The sheet is 128 by 256. Each ribbon is RIBBON_LENGTH by RIBBON_HEIGHT: one row per colour, top down in COLOURS' order,
plain at u 0 and lit (hovered or open) at u 64. Its left end is cut flat: the game draws only the part that sticks out past
the inventory's edge, so that end always sits on the inventory's dark outline, as if the ribbon came out from under it.
Its right end is a swallowtail notch. These sizes must match InventoryTabs.
"""
import os
import struct
import zlib

RIBBON_LENGTH = 30   # InventoryTabs.RIBBON_LENGTH: as far out as a lit ribbon sticks (RIBBON_OUT_LIT)
RIBBON_HEIGHT = 22   # InventoryTabs.RIBBON_HEIGHT: room for an 18-high icon inside the outline and the two shade rows
NOTCH = 6            # how deep the swallowtail cuts in at the middle rows
SHEET_W, SHEET_H = 128, 256
LIT_U = 64

OUTLINE = (28, 18, 20)

# (fill, top highlight, bottom shade) for each colour, in the order the tabs take them down the inventory.
COLOURS = [
    ((186, 56, 46), (222, 98, 80), (124, 34, 30)),     # red
    ((56, 110, 180), (100, 154, 214), (34, 68, 126)),  # blue
    ((82, 150, 56), (128, 192, 90), (48, 98, 36)),     # green
    ((130, 62, 152), (172, 104, 192), (84, 38, 102)),  # purple
    ((204, 144, 40), (236, 190, 86), (144, 92, 22)),   # amber
    ((46, 146, 142), (92, 190, 180), (26, 96, 96)),    # teal
]


def brighten(c, factor=1.15):
    """A lit ribbon: the same colour, brighter, not paler."""
    return tuple(min(255, int(round(v * factor))) for v in c)


def right_edge(y):
    """The last filled column in row y: the swallowtail's V, one column per row, deepest in the two middle rows."""
    middle = (RIBBON_HEIGHT - 1) / 2.0
    indent = max(0, NOTCH - int(abs(y - middle)))
    return RIBBON_LENGTH - 1 - indent


def ribbon(px, u0, v0, colour, lit):
    fill, light, dark = colour
    if lit:
        fill, light, dark = brighten(fill), brighten(light), brighten(dark)
    for y in range(RIBBON_HEIGHT):
        edge = right_edge(y)
        for x in range(edge + 1):
            if y == 0 or y == RIBBON_HEIGHT - 1 or x == edge:
                c = OUTLINE
            elif y == 1:
                c = light
            elif y == RIBBON_HEIGHT - 2:
                c = dark
            elif x == edge - 1 and y > RIBBON_HEIGHT // 2:
                c = dark  # the notch's lower edge is in shadow
            elif x == edge - 1 and y < RIBBON_HEIGHT // 2 - 1 and edge < RIBBON_LENGTH - 1:
                c = light  # and its upper edge catches the light
            else:
                c = fill
            px[v0 + y][u0 + x] = c + (255,)
    # The tips' outer corners are rounded off by a pixel.
    for y in (0, RIBBON_HEIGHT - 1):
        px[v0 + y][u0 + RIBBON_LENGTH - 1] = (0, 0, 0, 0)
    for y in (1, RIBBON_HEIGHT - 2):
        px[v0 + y][u0 + RIBBON_LENGTH - 1] = OUTLINE + (255,)


def write_png(path, px):
    raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in px)

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)

    png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', SHEET_W, SHEET_H, 8, 6, 0, 0, 0)) \
        + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')
    with open(path, 'wb') as f:
        f.write(png)


def main():
    px = [[(0, 0, 0, 0)] * SHEET_W for _ in range(SHEET_H)]
    for i, colour in enumerate(COLOURS):
        ribbon(px, 0, i * RIBBON_HEIGHT, colour, False)
        ribbon(px, LIT_U, i * RIBBON_HEIGHT, colour, True)
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    out = os.path.join(root, 'src', 'main', 'resources', 'assets', 'immersivelibrary', 'textures', 'gui', 'inventory_ribbons.png')
    write_png(out, px)
    print(out)


if __name__ == '__main__':
    main()
