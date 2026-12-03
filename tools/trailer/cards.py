"""Everything drawn over or between the footage: the title and end cards, the lower-third captions and the big words, all in
Minecraft's own font (mcfont.py) with the mod's logo and wordmark.
"""
import sys
from dataclasses import dataclass

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import mcfont
from media import ROOT

sys.path.insert(0, str(ROOT / "tools"))
import create_lettering  # noqa: E402  (the "CREATE" lettering above the wordmark)

LOGO = ROOT / "docs" / "images" / "icon.png"
WORDMARK = ROOT / "docs" / "images" / "wordmark.png"  # the gold block-letter title, 2000x650 on transparent
BACKGROUND = (14, 14, 17, 255)
COPPER = (184, 115, 51, 255)
GOLD = (255, 170, 0)  # Minecraft's gold
WHITE = (255, 255, 255)
GREY = (170, 170, 170)
INK = (20, 12, 8, 255)  # the dark outline of the big words
LETTERBOX = 104  # pixels of black at the top and the bottom of the wide cut: 2.2:1, which also hides the hotbar's row


@dataclass(frozen=True)
class Layout:
    """What differs between the wide and the tall cut: the picture, the cards' layout and the words' sizes. `_y` values are
    pixels from the top; `sub`, `links`, `ver`, `notice`, `docs`, `caption` and `kicker` are font scales."""
    size: tuple
    icon: int
    icon_y: int
    create: int
    create_y: int
    mark: int
    mark_y: int
    rule_y: int
    sub: int
    sub_y: int
    links: int
    links_y: int
    ver: int
    ver_y: int
    lone: int  # how much lower a card with nothing at its foot sits
    notice: int
    notice_y: int
    docs: int
    caption: int
    kicker: int
    caption_x: int
    caption_gap: int  # between the caption and the lower letterbox
    letterbox: int
    big: int  # the big words' small line, in screen pixels to a font pixel at BIG_SETUP
    big_gap: int  # between the big words and the lower letterbox


LAYOUTS = {
    # The wide cards keep everything inside the letterbox's bars (CARD_MARGIN clear of them), and rendering stops if they would not
    "wide": Layout(size=(1920, 1080), icon=104, icon_y=126, create=460, create_y=240, mark=900, mark_y=352, rule_y=668, sub=5,
                   sub_y=692, links=4, links_y=758, ver=3, ver_y=810, lone=50, notice=3, notice_y=862, docs=3,
                   caption=4, kicker=3, caption_x=110, caption_gap=28, letterbox=LETTERBOX, big=9, big_gap=56),
    # The tall cut keeps every word above SAFE_BOTTOM, and its end piece's smallest words are four screen pixels to a font pixel:
    # smaller ones were too hard to read on a phone
    # Its end card has no links line (the pointer to the related video, pointer(), stands in its place, under the card and above
    # SAFE_BOTTOM), so the version line and the notice sit where the links were
    "tall": Layout(size=(1080, 1920), icon=120, icon_y=96, create=520, create_y=226, mark=760, mark_y=372, rule_y=668, sub=6,
                   sub_y=698, links=5, links_y=770, ver=4, ver_y=776, lone=0, notice=4, notice_y=884, docs=4,
                   caption=3, kicker=2, caption_x=70, caption_gap=330, letterbox=0, big=8, big_gap=560),
}
# Shorts and TikTok draw the description, the sound's name and their buttons over the bottom of the video: no word of the tall
# cut may reach below this (of 1920), and rendering stops if one would
SAFE_BOTTOM = 1380
# The big words: screen pixels to a font pixel for the small white line and for the big gold one (tall cut; shrunk to fit)
BIG_SETUP, BIG_KEY = 10, 17
GOLD_TOP, GOLD_BOTTOM = (255, 232, 96), (255, 146, 20)  # the gold line's shading, top to bottom
TALL_MARGIN = 130  # the margins the tall cut's big words keep clear of the app's buttons down the right edge
CARD_MARGIN = 16  # pixels a wide card's words and art keep clear of the letterbox's bars


# ---------------------------------------------------------------------------------------------------------------- pieces of art

def logo(size):
    return Image.open(LOGO).convert("RGBA").resize((size, size), Image.LANCZOS)


def wordmark(width):
    mark = Image.open(WORDMARK).convert("RGBA")
    return mark.resize((width, round(mark.height * width / mark.width)), Image.LANCZOS)


def centred(image, layer, y):
    image.alpha_composite(layer, ((image.width - layer.width) // 2, y))


def row_shade(size, colour, rows, alpha):
    """A clear layer shaded row by row: `alpha(y)` of `colour` across each row in `rows`."""
    shade = Image.new("RGBA", size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(shade)
    for y in rows:
        draw.line((0, y, size[0], y), fill=(*colour, int(alpha(y))))
    return shade


def wrapped(text, scale, limit):
    """Splits a line into the fewest lines that each fit in `limit` pixels."""
    lines, line = [], ""
    for word in text.split():
        trial = f"{line} {word}".strip()
        if mcfont.width(trial) * scale > limit and line:
            lines.append(line)
            line = word
        else:
            line = trial
    return lines + [line]


def soft_shadow(layer, reach=10, strength=150):
    """A blurred dark halo under a layer of text, so it reads on a bright sky without a box behind it. Returns the new picture
    and how far the layer lies inside it."""
    pad = reach * 2
    out = Image.new("RGBA", (layer.width + 2 * pad, layer.height + 2 * pad), (0, 0, 0, 0))
    mask = Image.new("L", out.size, 0)
    mask.paste(layer.getchannel("A"), (pad, pad))
    mask = mask.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.GaussianBlur(reach))
    mask = mask.point(lambda v: min(255, v * strength // 100))
    out.paste(Image.new("RGBA", out.size, (0, 0, 0, 255)), (0, 0), mask)
    out.alpha_composite(layer, (pad, pad))
    return out, pad


def outlined(text, scale, color, outline, reach, drop):
    """Big blocky text with a thick dark outline and a hard offset drop, so it reads at the size of a phone's shelf thumbnail."""
    glyphs = mcfont.render(text, scale, color, shadow=False)
    mask = glyphs.getchannel("A")
    grown = mask.filter(ImageFilter.MaxFilter(2 * reach + 1))
    out = Image.new("RGBA", (glyphs.width + 2 * reach + drop, glyphs.height + 2 * reach + drop), (0, 0, 0, 0))
    out.paste(Image.new("RGBA", grown.size, (0, 0, 0, 255)), (drop, drop), grown)
    out.paste(Image.new("RGBA", grown.size, outline), (0, 0), grown)
    out.alpha_composite(glyphs, (reach, reach))
    return out


def shaded(layer, colour, top, bottom):
    """Recolours the pixels of `layer` that are exactly `colour` with a vertical gradient from `top` to `bottom`."""
    pixels = np.array(layer)
    mine = np.all(pixels[:, :, :3] == colour, axis=2) & (pixels[:, :, 3] > 0)
    rows = np.nonzero(mine.any(axis=1))[0]
    if len(rows):
        t = np.clip((np.arange(pixels.shape[0]) - rows[0]) / max(1, rows[-1] - rows[0]), 0, 1)[:, None]
        ramp = (np.array(top) * (1 - t) + np.array(bottom) * t).astype(np.uint8)
        pixels[:, :, :3] = np.where(mine[:, :, None], ramp[:, None, :], pixels[:, :, :3])
    return Image.fromarray(pixels, "RGBA")


# ---------------------------------------------------------------------------------------------------------------- what is shown

def _centred_rows(image, rows, scale, colour, y):
    """Draws lines of text centred, one under another from `y`, and returns the y under the last."""
    for row in rows:
        layer = mcfont.render(row, scale, colour)
        centred(image, layer, y)
        y += layer.height + scale * 2
    return y


def card_image(line, layout, path, footer=None, notice=None, links=None, docs=None, overlay=False, shade=110):
    """A card: the mod's icon, the "CREATE" lettering and the wordmark under it (together the title), a copper rule, `line`
    under that, and at the foot the links, the version line (`footer`), the AI notice and `docs`, the line under the notice
    saying where to read how AI is used. On the dark card, or with `overlay` on clear glass with a shade (`shade` of 255), to
    lie over footage."""
    lay = LAYOUTS[layout]
    image = Image.new("RGBA", lay.size, (0, 0, 0, 0))  # what is drawn, laid on its background at the end
    dy = 0 if footer or notice else lay.lone  # a title card has no lines at the foot, so it sits lower
    centred(image, wordmark(lay.mark), lay.mark_y + dy)
    create_lettering.place(image, lay.create, lay.create_y + dy)
    centred(image, logo(lay.icon), lay.icon_y + dy)
    half = image.width // 8
    ImageDraw.Draw(image).rectangle(
        (image.width // 2 - half, lay.rule_y + dy, image.width // 2 + half, lay.rule_y + dy + 5), fill=COPPER)
    foot = WHITE if overlay else GREY
    if line:
        centred(image, mcfont.render(line, lay.sub, GOLD), lay.sub_y + dy)
    if links:
        centred(image, mcfont.render(links, lay.links, WHITE), lay.links_y)
    if footer:
        # Too long for one line of the tall card at a readable size: then two lines of two parts each
        rows = [footer]
        if mcfont.width(footer) * lay.ver > image.width - 100:
            parts = footer.split("  |  ")
            rows = ["  |  ".join(parts[:2]), "  |  ".join(parts[2:])]
        _centred_rows(image, rows, lay.ver, foot, lay.ver_y)
    if notice:
        # The AI notice: small, near the foot of the card, wrapped to the card's width
        limit = lay.size[0] - (180 if layout == "tall" else 200)
        y = _centred_rows(image, wrapped(notice, lay.notice, limit), lay.notice, foot, lay.notice_y)
        if docs:
            y = _centred_rows(image, wrapped(docs, lay.docs, limit), lay.docs, GOLD, y + lay.docs * 4)
        if layout == "tall" and y > SAFE_BOTTOM:
            sys.exit(f"the end card's words reach y {y}, below {SAFE_BOTTOM} where the app draws its description")
    if lay.letterbox:
        rows = np.nonzero(np.array(image.getchannel("A")).max(axis=1))[0]
        top, bottom = lay.letterbox + CARD_MARGIN, lay.size[1] - lay.letterbox - CARD_MARGIN
        if len(rows) and (rows[0] < top or rows[-1] >= bottom):
            sys.exit(f"the card reaches rows {rows[0]} to {rows[-1]}, past the letterbox's bars (it must keep to {top}..{bottom})")
    back = Image.new("RGBA", lay.size, (0, 0, 0, shade) if overlay else BACKGROUND)
    back.alpha_composite(image)
    (back if overlay else back.convert("RGB")).save(path)


def lower_third(kicker, text, layout, path):
    """The caption: the chapter's name small in gold, the line under it in white, a copper bar down their left side. Returns
    how far the words lie inside the picture (its soft shadow reaches past them) and the picture's height."""
    lay = LAYOUTS[layout]
    rows = [mcfont.render(row, lay.caption, WHITE)
            for row in wrapped(text, lay.caption, lay.size[0] - 2 * lay.caption_x - 40)]
    head = mcfont.render(kicker.upper(), lay.kicker, GOLD) if kicker else None
    gap = lay.caption * 3
    width = max([r.width for r in rows] + ([head.width] if head else []))
    height = sum(r.height for r in rows) + ((head.height + gap) if head else 0)
    bar, indent = 6, 28
    block = Image.new("RGBA", (indent + width, height), (0, 0, 0, 0))
    ImageDraw.Draw(block).rectangle((0, 0, bar - 1, height - 1), fill=COPPER)
    y = 0
    if head:
        block.alpha_composite(head, (indent, y))
        y += head.height + gap
    for row in rows:
        block.alpha_composite(row, (indent, y))
        y += row.height
    image, pad = soft_shadow(block)
    image.save(path)
    return pad, image.height


def big_words(text, layout, path):
    """The few big words over a piece, on two lines: the setup in white, then the point of it much bigger in shaded gold, both
    with a thick dark outline and a soft halo. A `/` in the words says where the gold line starts; without one it is the last
    word. Returns the picture's height."""
    lay = LAYOUTS[layout]
    room = lay.size[0] - (2 * TALL_MARGIN if layout == "tall" else 140)
    setup, slash, key = text.partition("/")
    if not slash:
        setup, _, key = text.rpartition(" ")
    rows = []
    for words, base, colour in ((setup, BIG_SETUP, WHITE), (key, BIG_KEY, GOLD)):
        words = words.strip().upper()
        if not words:
            continue
        scale = base if layout == "tall" else base * lay.big // BIG_SETUP
        while scale > 4 and mcfont.width(words) * scale + 3 * scale > room:
            scale -= 1
        reach = max(4, scale * 3 // 5)
        row = outlined(words, scale, colour, INK, reach, reach)
        rows.append(shaded(row, GOLD, GOLD_TOP, GOLD_BOTTOM) if colour == GOLD else row)
    gap = 8
    block = Image.new("RGBA", (max(r.width for r in rows), sum(r.height for r in rows) + gap * (len(rows) - 1)),
                      (0, 0, 0, 0))
    y = 0
    for row in rows:
        block.alpha_composite(row, ((block.width - row.width) // 2, y))
        y += row.height + gap
    image, _ = soft_shadow(block, reach=14, strength=120)
    image.save(path)
    return image.height


def pointer(text, path):
    """The tall cut's pointer to the related video, which Shorts shows as a link just under the video's words: `text` as two
    lines split by `|`, a small white one and a big gold one, with a fat arrow beside them pointing down at the link. Returns the
    picture's size."""
    setup, _, key = text.partition("|")
    rows = [outlined(setup.strip().upper(), 5, WHITE, INK, 4, 4)] if setup.strip() else []
    rows.append(shaded(outlined(key.strip().upper(), 9, GOLD, INK, 6, 6), GOLD, GOLD_TOP, GOLD_BOTTOM))
    words_height = sum(r.height for r in rows) + 6 * (len(rows) - 1)
    # The arrow: a shaft and a head, drawn as a mask and outlined and dropped like the words
    width, height, reach = 84, max(words_height, 150), 6
    mask = Image.new("L", (width + 3 * reach, height + 3 * reach), 0)
    draw = ImageDraw.Draw(mask)
    shaft = 26
    draw.rectangle((reach + (width - shaft) // 2, reach, reach + (width + shaft) // 2, reach + height - 52), fill=255)
    draw.polygon([(reach, reach + height - 60), (reach + width, reach + height - 60), (reach + width // 2, reach + height - 1)],
                 fill=255)
    grown = mask.filter(ImageFilter.MaxFilter(2 * reach + 1))
    arrow = Image.new("RGBA", mask.size, (0, 0, 0, 0))
    arrow.paste(Image.new("RGBA", mask.size, (0, 0, 0, 255)), (reach, reach), grown)
    arrow.paste(Image.new("RGBA", mask.size, INK), (0, 0), grown)
    arrow.paste(Image.new("RGBA", mask.size, (*WHITE, 255)), (0, 0), mask)
    arrow = shaded(arrow, WHITE, GOLD_TOP, GOLD_BOTTOM)
    gap = 18
    block = Image.new("RGBA", (arrow.width + gap + max(r.width for r in rows), max(arrow.height, words_height)), (0, 0, 0, 0))
    block.alpha_composite(arrow, (0, 0))
    y = block.height - words_height
    for row in rows:
        block.alpha_composite(row, (arrow.width + gap, y))
        y += row.height + 6
    image, _ = soft_shadow(block, reach=12, strength=120)
    image.save(path)
    return image.size

