"""What is delivered beside a cut: its .srt, the video descriptions and the thumbnails."""
import subprocess
from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance, ImageFilter

import mcfont
from cards import COPPER, GOLD, INK, WHITE, create_lettering, logo, outlined, row_shade, wordmark
from media import ffmpeg_command
from plan import shot_named, versions

TALLEST_TITLE = 21  # a short title stops here, so the small line under it stays out of the bottom fifth
BADGE_ROOM = 150  # how far the words move up when there is a badge, so it stays out of the bottom fifth too


# ---------------------------------------------------------------------------------------------------------------- text

def srt_time(seconds):
    ms = int(round(seconds * 1000))
    return f"{ms // 3600000:02d}:{ms // 60000 % 60:02d}:{ms // 1000 % 60:02d},{ms % 1000:03d}"


def write_srt(path, captions):
    """The captions, as (start, end, text) in order, in SubRip form."""
    lines = []
    for number, (start, end, text) in enumerate(captions, 1):
        lines += [str(number), f"{srt_time(start)} --> {srt_time(end)}", text, ""]
    path.write_text("\n".join(lines), encoding="utf-8")


def stamp(seconds):
    """A time as YouTube's chapter lists write it, m:ss."""
    seconds = int(seconds)
    return f"{seconds // 60}:{seconds % 60:02d}"


def _links(words):
    """The `link <name>:` lines of captions.txt as (name, address)."""
    return [(key[len("link "):], text) for key, text in words.items() if key.startswith("link ")]


def _ai_line(words):
    return f"How AI is used, and what is guaranteed: {words['ai_docs_url']}"


def _write_lines(path, lines):
    path.write_text("\n".join(lines).rstrip() + "\n", encoding="utf-8")
    print(f"description: {path}")


def write_description(path, pieces, words):
    """The video's description, written with every full cut so it always matches the cut: the pitch, the links, chapters
    (`chapter <shot>:` lines of captions.txt, at the start of that shot in the cut; YouTube wants the first at 0:00, three or
    more and each at least ten seconds long), the version line and the AI notice."""
    starts = {p.name: p.start for p in pieces if p.kind == "shot"}
    chapters = sorted((starts[name], text) for name, text in words["chapters"].items() if name in starts)
    if chapters and chapters[0][0] > 0:
        chapters.insert(0, (0.0, "Intro"))
    kept = []
    for when, text in chapters:  # a chapter under ten seconds long would be ignored by YouTube: fold it into the one before
        if not kept or when - kept[-1][0] >= 10:
            kept.append((when, text))
    lines = [words.get("title", ""), words.get("description", words.get("subtitle", "")), ""]
    links = _links(words)
    if links:
        lines += ["Links"] + [f"{name}: {url}" for name, url in links] + [""]
    if len(kept) >= 3:
        lines += ["Chapters"] + [f"{stamp(when)} {text}" for when, text in kept] + [""]
    _write_lines(path, lines + [versions(), "", words.get("outro_notice", ""), _ai_line(words)])


def write_vertical_description(path, words):
    """The Shorts description, written with every vertical cut: the hook line, the AI notice and the link to docs/AI.md
    first (a Shorts description shows only its first lines), then the links and the version line."""
    lines = [words.get("vertical_description", words.get("subtitle", "")), "",
             words.get("outro_notice", ""), _ai_line(words), ""]
    links = _links(words)
    if links:
        lines += [f"{name}: {url}" for name, url in links] + [""]
    _write_lines(path, lines + [versions()])


# ---------------------------------------------------------------------------------------------------------------- thumbnails

def _grab(ffmpeg, shot, after, filters, out):
    """One frame of a shot, `after` seconds into it, through `filters`."""
    at = shot.take.offset + shot.start + after
    subprocess.run(ffmpeg_command(ffmpeg, "-ss", f"{at:.3f}", "-i", shot.take.raw, "-frames:v", "1", "-vf", filters, str(out)),
                   check=True)
    return Image.open(out)


def _save(image, path):
    path.resolve().parent.mkdir(parents=True, exist_ok=True)
    image.convert("RGB").save(path)


def wide_crop(words):
    """The ffmpeg filter for the 16:9 thumbnail's frame: `thumbnail_zoom` (1 or more) pushes in, `thumbnail_x` and
    `thumbnail_y` (0..1, default 0.5) place the window."""
    zoom = float(words.get("thumbnail_zoom", 1))
    x, y = (float(words.get(f"thumbnail_{axis}", 0.5)) for axis in "xy")
    return (f"scale=1920:1080:flags=lanczos,crop={round(1920 / zoom)}:{round(1080 / zoom)}:(iw-ow)*{x}:(ih-oh)*{y},"
            "scale=1280:720:flags=lanczos")


def thumbnail(ffmpeg, words, shots, work, path):
    """A 1280x720 still for the mod pages: a frame from the middle of the `thumbnail` shot (or `thumbnail_at` seconds in),
    and the words. With a `thumbnail_title`, the version's own headline layout (YouTube treats thumbnails that look alike
    as the same video, so each version's should look like itself); without one, the wordmark at the lower left."""
    shot = shot_named(shots, words["thumbnail"], "thumbnail")
    after = float(words.get("thumbnail_at", shot.length / 2))
    if words.get("thumbnail_title"):
        _headline_thumbnail(_grab(ffmpeg, shot, after, wide_crop(words), work / "frame.png"), words, path)
        return
    image = _grab(ffmpeg, shot, after, "scale=1280:720:flags=lanczos", work / "frame.png").convert("RGBA")
    half = image.height // 2
    image.alpha_composite(row_shade(image.size, (0, 0, 0), range(half, image.height),
                                    lambda y: 190 * (y - half) / (image.height / 2)))
    mark = wordmark(720)
    mark_y = image.height - mark.height - 44
    image.alpha_composite(mark, (48, mark_y))
    create_lettering.place(image, 380, mark_y - create_lettering.height(380) - 10, 48 + (720 - 380) // 2)
    image.alpha_composite(logo(150), (36, 36))
    _save(image, path)


def _headline_thumbnail(frame, words, path):
    """The headline layout: the frame warmed and sharpened, a dark band down the right with the version's title in outlined
    letters (`thumbnail_title`, lines split by |: the first gold and as big as fits, the rest white and smaller), under a
    copper rule the mod's CREATE lettering and wordmark, the `thumbnail_badge` on a copper plate, and the logo at the top
    left."""
    image = ImageEnhance.Color(frame.convert("RGB")).enhance(1.3)
    image = ImageEnhance.Contrast(image).enhance(1.1)
    image = image.filter(ImageFilter.UnsharpMask(radius=2, percent=60, threshold=2)).convert("RGBA")
    width, height = image.size
    panel = 540  # the band on the right that holds the words
    shade = Image.new("RGBA", image.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(shade)
    start = width - panel - 220
    for x in range(start, width):
        alpha = min(1.0, (x - start) / 260) ** 1.3 * 215
        draw.line((x, 0, x, height), fill=(6, 4, 10, int(alpha)))
    image.alpha_composite(shade)
    middle = width - panel // 2 - 20
    room = panel - 40

    def fitted(line, color, top):  # one line as big as fits the band, up to `top`
        scale = 1
        while scale < top and mcfont.width(line) * (scale + 1) <= room:
            scale += 1
        reach = max(3, scale // 5)
        return outlined(line, scale, color, INK, reach=reach, drop=reach), reach

    # The title: its first line gold and as big as it goes, the second white and smaller
    lines = words["thumbnail_title"].upper().split("|")
    arts = [fitted(line, GOLD if i == 0 else WHITE, 11 if i == 0 else 7) for i, line in enumerate(lines)]
    lettering_width = 230
    mark = wordmark(room - 40)
    badge = words.get("thumbnail_badge")
    badge_art = mcfont.render(badge.upper(), 5, WHITE) if badge else None
    block = (sum(art.height - reach for art, reach in arts) + 30 + create_lettering.height(lettering_width) + 6 + mark.height
             + (badge_art.height + 50 if badge_art else 0))
    y = (height - block) // 2 + 10
    for art, reach in arts:
        image.alpha_composite(art, (middle - art.width // 2, y))
        y += art.height - reach
    # Under a copper rule, the mod's own CREATE lettering and wordmark
    image.alpha_composite(Image.new("RGBA", (room - 60, 8), COPPER), (middle - (room - 60) // 2, y + 10))
    y += 30
    create_lettering.place(image, lettering_width, y, middle - lettering_width // 2)
    y += create_lettering.height(lettering_width) + 6
    image.alpha_composite(mark, (middle - mark.width // 2, y))
    y += mark.height
    if badge_art:
        top = y + 18
        left = middle - badge_art.width // 2
        ImageDraw.Draw(image).rectangle((left - 22, top, left + badge_art.width + 21, top + badge_art.height + 26),
                                        fill=COPPER, outline=INK, width=4)
        image.alpha_composite(badge_art, (left, top + 13))
    ring = Image.new("RGBA", (130, 130), (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse((0, 0, 129, 129), fill=(255, 255, 255, 255))
    image.alpha_composite(ring, (28, 28))
    image.alpha_composite(logo(114), (36, 36))
    _save(image, path)


def tall_crop(words):
    """The ffmpeg filter that takes the Shorts thumbnail's 9:16 window out of a 16:9 frame. `vertical_thumbnail_x` and
    `vertical_thumbnail_y` (0..1, default 0.5) place it, `vertical_thumbnail_zoom` (1 or more) makes it that much smaller."""
    zoom = float(words.get("vertical_thumbnail_zoom", 1))
    x, y = (float(words.get(f"vertical_thumbnail_{axis}", 0.5)) for axis in "xy")
    return (f"scale=1920:1080:flags=lanczos,crop={round(608 / zoom)}:{round(1080 / zoom)}:(iw-ow)*{x}:(ih-oh)*{y},"
            "scale=1080:1920:flags=lanczos")


def vertical_thumbnail(ffmpeg, words, shots, work, path):
    """A 1080x1920 still for YouTube Shorts and the like: one close frame at full height, hot colour, the title in huge outlined
    letters in the upper middle. The bottom fifth and the right edge are left clear, where the app draws its own buttons and
    title, and the logo sits top left, where nothing is drawn."""
    shot = shot_named(shots, words["vertical_thumbnail"], "vertical_thumbnail")
    after = float(words.get("vertical_thumbnail_at", shot.length / 2))
    image = _grab(ffmpeg, shot, after, tall_crop(words), work / "frame_tall.png").convert("RGB")
    image = ImageEnhance.Color(image).enhance(1.35)
    image = ImageEnhance.Contrast(image).enhance(1.12)
    image = image.filter(ImageFilter.UnsharpMask(radius=3, percent=70, threshold=2)).convert("RGBA")
    badge = words.get("vertical_badge")
    raised = BADGE_ROOM if badge else 0  # the words, and the dark behind them, move up to make room for the badge

    def dark(y):  # behind the words in the lower middle, a little at the top for the logo
        low = min(1.0, max(0.0, (y - 880 + raised) / 360)) ** 1.2 * 225 if y < 1500 else 225 - min(1.0, (y - 1500) / 420) * 70
        top = max(0.0, 1 - y / 300) ** 1.5 * 110
        return max(low, top)

    image.alpha_composite(row_shade(image.size, (6, 4, 10), range(image.height), dark))
    margin = 70
    _vertical_words(image, words, 1050 - raised, image.width - 2 * margin - 40, badge)
    ring = Image.new("RGBA", (214, 214), (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse((0, 0, 213, 213), fill=(255, 255, 255, 255))
    image.alpha_composite(ring, (margin - 12, 52 - 12))
    image.alpha_composite(logo(190), (margin, 52))
    _save(image, path)


def _vertical_words(image, words, y, room, badge):
    """The Shorts thumbnail's words from `y` down: the title's two lines (one size, the longer filling `room`), the small line
    under a copper rule, and the badge if there is one."""
    width = image.width
    title_lines = words["vertical_title"].upper().split("|")
    scale = 1
    while scale < TALLEST_TITLE and all(mcfont.width(line) * (scale + 1) <= room for line in title_lines):
        scale += 1
    reach = max(4, scale // 5)
    for line, color in zip(title_lines, (WHITE, GOLD)):
        art = outlined(line, scale, color, INK, reach=reach, drop=reach)
        image.alpha_composite(art, ((width - art.width) // 2, y))
        y += art.height - reach
    sub = outlined(words["vertical_sub"].upper(), 7, WHITE, INK, reach=5, drop=5)
    image.alpha_composite(Image.new("RGBA", (sub.width, 12), COPPER), ((width - sub.width) // 2, y + 12))
    image.alpha_composite(sub, ((width - sub.width) // 2, y + 40))
    if badge:  # its own copper plate, so it does not read as part of the line above ("for Create update 2.4")
        text = mcfont.render(badge.upper(), 7, WHITE)
        top = y + 40 + sub.height + 28
        left = (width - text.width) // 2
        ImageDraw.Draw(image).rectangle((left - 30, top, left + text.width + 29, top + text.height + 35),
                                        fill=COPPER, outline=INK, width=6)
        image.alpha_composite(text, (left, top + 18))
