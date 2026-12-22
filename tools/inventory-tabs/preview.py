#!/usr/bin/env python3
"""A still of the survival inventory with its tabs, to look at the ribbons without starting the game.

    python3 tools/inventory-tabs/preview.py CLIENT_JAR TQR_DIR OUT.png

CLIENT_JAR is Minecraft 1.12.2's client jar (ForgeGradle keeps one in its cache); TQR_DIR a ToroQuest clone, for the quest log's
and the followers' icons. It lays the tabs out as InventoryTabs does, with the five tabs the owner's mods add: the recipe book,
the talents, the followers, the quest log and the advancements, top down. Left, the ribbons: the talents' hovered, the rest
plain. Middle, the recipe book open, so its ribbon stays out. Right, the plain tabs from before (Ribbon Look off), the talents'
hovered. Not a game screenshot: items are drawn flat, without the game's lighting.
"""
import os
import sys
import zipfile
from io import BytesIO

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
LIB = os.path.dirname(os.path.dirname(HERE))
TEX = os.path.join(LIB, 'src', 'main', 'resources', 'assets', 'immersivelibrary', 'textures', 'gui')

# InventoryTabs' numbers.
RIBBON_LENGTH, RIBBON_HEIGHT, RIBBON_LIT_U, RIBBON_COLOURS = 30, 22, 64, 6
RIBBON_OUT, RIBBON_OUT_LIT, RIBBON_GAP = 27, RIBBON_LENGTH, 4
TAB_WIDTH, TAB_HEIGHT, TAB_TUCK, TAB_GAP, FIRST_TOP = 28, 24, 3, 2, 8
ICON_W, ICON_H = 20, 18
INV_W, INV_H = 176, 166
SCALE = 4


def jar_image(jar, path):
    with zipfile.ZipFile(jar) as z:
        return Image.open(BytesIO(z.read(path))).convert('RGBA')


def icons(jar, tqr):
    """Each tab's icon as its drawIcon draws it, (plain, hovered), ICON_W by ICON_H."""
    def item(path, dx=2, dy=1):
        """An item's 16x16 picture where IC's talents tab and the advancements tab put it."""
        out = Image.new('RGBA', (ICON_W, ICON_H))
        out.alpha_composite(jar_image(jar, path), (dx, dy))
        return out, out
    recipe = jar_image(jar, 'assets/minecraft/textures/gui/container/inventory.png')
    rb = (recipe.crop((178, 0, 198, 18)), recipe.crop((178, 19, 198, 37)))
    quest = Image.open(os.path.join(tqr, 'src/main/resources/assets/toroquest/textures/gui/quest_log_button.png')).convert('RGBA')
    ql = (quest.crop((0, 0, 20, 18)), quest.crop((0, 19, 20, 37)))
    skin = Image.open(os.path.join(tqr, 'src/main/resources/assets/toroquest/textures/entity/guard/guard_null.png')).convert('RGBA')
    face = skin.crop((8, 8, 16, 16)).copy()
    face.alpha_composite(skin.crop((40, 8, 48, 16)))
    face = face.resize((14, 14), Image.NEAREST)
    lit = Image.new('RGBA', (ICON_W, ICON_H)); lit.alpha_composite(face, (3, 2))
    dim = lit.copy(); px = dim.load()
    for y in range(ICON_H):
        for x in range(ICON_W):
            r, g, b, a = px[x, y]; px[x, y] = (int(r * .8), int(g * .8), int(b * .8), a)
    return [rb, item('assets/minecraft/textures/items/iron_sword.png'),
            (dim, lit), ql, item('assets/minecraft/textures/items/knowledge_book.png')]


def draw(jar, tqr, ribbons, hovered, book_open):
    inv = jar_image(jar, 'assets/minecraft/textures/gui/container/inventory.png').crop((0, 0, INV_W, INV_H))
    canvas = Image.new('RGBA', (INV_W + 44, INV_H + 8), (0, 0, 0, 0))
    left, top = 4, 4
    canvas.alpha_composite(inv, (left, top))
    sheet = Image.open(os.path.join(TEX, 'inventory_ribbons.png' if ribbons else 'inventory_tab.png')).convert('RGBA')
    edge = left + INV_W
    y = top + FIRST_TOP
    for i, (plain, lit_icon) in enumerate(icons(jar, tqr)):
        over = i == hovered
        if ribbons:
            lit = over or (i == 0 and book_open)
            out = RIBBON_OUT_LIT if lit else RIBBON_OUT
            u = (RIBBON_LIT_U if lit else 0) + RIBBON_LENGTH - out
            v = (i % RIBBON_COLOURS) * RIBBON_HEIGHT
            canvas.alpha_composite(sheet.crop((u, v, u + out, v + RIBBON_HEIGHT)), (edge, y))
            ix, iy = edge + out - RIBBON_OUT, y + (RIBBON_HEIGHT - ICON_H) // 2
            y += RIBBON_HEIGHT + RIBBON_GAP
        else:
            x = edge - TAB_TUCK
            canvas.alpha_composite(sheet.crop((0, TAB_HEIGHT if over else 0, TAB_WIDTH, (TAB_HEIGHT if over else 0) + TAB_HEIGHT)), (x, y))
            ix, iy = x + TAB_TUCK + (TAB_WIDTH - TAB_TUCK - ICON_W) // 2, y + (TAB_HEIGHT - ICON_H) // 2
            y += TAB_HEIGHT + TAB_GAP
        canvas.alpha_composite(lit_icon if over else plain, (ix, iy))
    return canvas


def main():
    jar, tqr, out = sys.argv[1:4]
    shots = [draw(jar, tqr, True, 1, False), draw(jar, tqr, True, None, True), draw(jar, tqr, False, 1, False)]
    w = sum(s.width for s in shots) + 12 * (len(shots) - 1)
    sheet = Image.new('RGBA', (w, shots[0].height), (198, 198, 198, 255))
    x = 0
    for s in shots:
        bg = Image.new('RGBA', s.size, (60, 60, 64, 255)); bg.alpha_composite(s)
        sheet.alpha_composite(bg, (x, 0)); x += s.width + 12
    sheet.resize((sheet.width * SCALE, sheet.height * SCALE), Image.NEAREST).save(out)
    print(out)


if __name__ == '__main__':
    main()
