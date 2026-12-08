"""Renders one piece of a cut to a file of its own, with no sound: its stretch of the recording (sped up, brightened and graded
as asked, cut or fitted to the frame) or its card, then in this order the punch-in, letterbox, title, caption, big words, end card,
the pointer to the related video and fades.
"""
import subprocess
import sys

from cards import LAYOUTS, SAFE_BOTTOM, big_words, lower_third
from media import ffmpeg_command

FPS = 60
# A light touch, close to the game's own look: a slight S-curve, a hint of warm highlights and cool shadows, a little more
# colour and edge, and a faint vignette (a stronger grade was tried and judged too much)
GRADE = ("curves=master='0/0 0.25/0.235 0.75/0.765 1/1',colorbalance=rs=-0.01:bs=0.015:rh=0.02:bh=-0.02,"
         "eq=saturation=1.05,unsharp=5:5:0.2,vignette=angle=PI/8")
# The vertical cut: where a `fit` piece's 16:9 band lies (1080x608, a little above the middle)
FIT_Y = 420


class FilterGraph:
    """An ffmpeg filter graph as it is built up: its inputs, its chains, and the label of the picture so far."""

    def __init__(self):
        self.inputs = []
        self.chains = []
        self.picture = "v0"
        self._count = 0

    def add_input(self, *arguments):
        """Adds an input (its options ending in `-i source`) and returns its index."""
        self.inputs.extend(arguments)
        self._count += 1
        return self._count - 1

    def add_still(self, path, seconds):
        """A picture held for `seconds`."""
        return self.add_input("-loop", "1", "-framerate", str(FPS), "-t", f"{seconds:.3f}", "-i", str(path))

    def then(self, label, chain):
        """Passes the picture so far through `chain` (which may take other labels too) into `label`."""
        self.chains.append(f"[{self.picture}]{chain}[{label}]")
        self.picture = label


def _footage(graph, layout, piece):
    """The piece's own picture as [v0]."""
    width, height = LAYOUTS[layout].size
    take = piece.take
    graph.add_input("-ss", f"{take.offset + piece.src:.3f}", "-t", f"{piece.source_seconds + 0.2:.3f}", "-i", take.raw)
    timed = f"[0:v]setpts=(PTS-STARTPTS)/{piece.speed},fps={FPS}"
    if piece.lift:  # a dim shot's shadows and middle tones brought up before the grade; black and white stay put
        up = piece.lift
        timed += (f",curves=master='0/0 0.12/{0.12 + 0.08 * up:.3f} 0.35/{0.35 + 0.13 * up:.3f} "
                  f"0.75/{0.75 + 0.05 * up:.3f} 1/1',eq=saturation={1 + 0.1 * up:.3f}")
    if layout == "tall" and piece.fit:
        # The whole picture in a band, on a blurred, darkened copy of itself filling the frame (blurred small, so it is cheap)
        band = round(width * 9 / 16 / 2) * 2
        graph.chains.append(f"{timed},{GRADE},split[full][back]")
        graph.chains.append(f"[back]scale=270:480:force_original_aspect_ratio=increase,crop=270:480,gblur=sigma=9,"
                            f"eq=brightness=-0.18:saturation=0.85,scale={width}:{height}:flags=bicubic[blur]")
        # zoom= takes a smaller window of the picture into the band, a little above the middle (clear of the hotbar's row)
        zoom = piece.zoom
        window = "" if zoom == 1.0 else f"crop=iw/{zoom:.3f}:ih/{zoom:.3f}:(iw-ow)/2:(ih-oh)*0.4,"
        graph.chains.append(f"[full]{window}scale={width}:{band}:flags=lanczos[band]")
        graph.chains.append(f"[blur][band]overlay=0:{FIT_Y},format=yuv420p[v0]")
    else:
        crop = f"scale={width}:{height}:flags=lanczos"
        if layout == "tall":
            crop = f"crop=608:1080:(iw-608)*{piece.focus:.3f}:0,{crop}"
        graph.chains.append(f"{timed},{crop},{GRADE},format=yuv420p[v0]")


# The cut into a new chapter or beat: the shot comes in pushed in, and settles back to its own framing with a fast ease out, on
# the hit, in place of the white flash used up to 2.7
PUNCH_ZOOM, PUNCH_SECONDS = 0.12, 0.4


def _punch(graph, layout, piece):
    width, height = LAYOUTS[layout].size
    zoom = PUNCH_ZOOM * (1.4 if piece.title else 1.0)
    grow = f"(1+{zoom:.3f}*pow(max(0,1-t/{PUNCH_SECONDS}),3))"
    graph.chains.append(f"[{graph.picture}]split[still][moving]")
    # Scaled up by its own size each frame and laid over itself, centred; past the punch it is the picture as it was
    graph.chains.append(f"[moving]scale=w='trunc({width}*{grow}/2)*2':h='trunc({height}*{grow}/2)*2':eval=frame:"
                        f"flags=bicubic[pushed]")
    graph.chains.append(f"[still][pushed]overlay=x='(W-w)/2':y='(H-h)/2':eval=frame:"
                        f"enable='lt(t,{PUNCH_SECONDS + 0.05})'[v1]")
    graph.picture = "v1"


def _letterbox(graph, bar):
    graph.then("v2", f"drawbox=x=0:y=0:w=iw:h={bar}:color=black:t=fill,"
                     f"drawbox=x=0:y=ih-{bar}:w=iw:h={bar}:color=black:t=fill")


def _title(graph, piece, card):
    source = graph.add_still(card, piece.dur)
    # Over a hook (the teaser's first frame, which a feed shows before it plays) it is there from the start
    fade_in = "" if piece.hook else "fade=t=in:st=0:d=0.12:alpha=1,"
    graph.chains.append(f"[{source}:v]format=rgba,{fade_in}fade=t=out:st={piece.dur - 1.3:.2f}:d=1.0:alpha=1[title]")
    graph.then("v3", "[title]overlay=0:0")


def _caption(graph, layout, piece, png):
    lay = LAYOUTS[layout]
    caption = piece.caption
    pad, h = lower_third(caption.kicker, caption.text, layout, png)
    source = graph.add_still(png, piece.dur)
    s, e = caption.start, caption.end
    fades = ["format=rgba"]
    if caption.enter:
        fades.append(f"fade=t=in:st={s:.3f}:d=0.4:alpha=1")
    if caption.leave:
        fades.append(f"fade=t=out:st={e - 0.3:.3f}:d=0.3:alpha=1")
    graph.chains.append(f"[{source}:v]{','.join(fades)}[cap]")
    x0 = lay.caption_x - pad
    y0 = lay.size[1] - lay.letterbox - lay.caption_gap - h + pad
    x = f"{x0}-48*pow(max(0,1-(t-{s:.3f})/0.45),3)" if caption.enter else str(x0)
    graph.then("v4", f"[cap]overlay=x='{x}':y={y0}:enable='between(t,{s:.3f},{e:.3f})'")


def _big(graph, layout, piece, png):
    lay = LAYOUTS[layout]
    h = big_words(piece.big, layout, png)
    source = graph.add_still(png, piece.dur)
    # The hook's words are there on the first frame (the one a feed shows before it plays); the rest pop in on the cut
    # They leave before an end card comes in over the same piece
    s, e = (0.0 if piece.hook else 0.12), (piece.end_at if piece.end_at is not None else piece.dur) - 0.15
    steps = ["format=rgba"]
    if not piece.hook:
        steps.append(f"fade=t=in:st={s}:d=0.08:alpha=1")
    steps.append(f"fade=t=out:st={e - 0.15:.3f}:d=0.15:alpha=1")
    if not piece.hook:
        # They pop: in from small, a little past full size, and back. This comes last: ffmpeg's fade refuses frames whose
        # size changes under it
        steps.append(f"scale=w='trunc(iw*if(lt(t,{s + 0.13:.2f}),0.62+0.46*max(0,t-{s})/0.13,"
                     f"if(lt(t,{s + 0.25:.2f}),1.08-0.08*(t-{s + 0.13:.2f})/0.12,1))/2)*2':h=-2:eval=frame")
    graph.chains.append(f"[{source}:v]{','.join(steps)}[big]")
    # Over a `fit` piece the words sit under the picture's band; otherwise low in the frame, above the app's description
    if layout == "tall":
        # Tall two-line words move up into the gap under the band rather than down past the limit
        width = lay.size[0]
        y0 = min(FIT_Y + round(width * 9 / 16) + 24, SAFE_BOTTOM + 20 - h) if piece.fit else SAFE_BOTTOM - h
        if y0 + h > SAFE_BOTTOM + 20:  # the picture's soft halo may reach a little past the words
            sys.exit(f"the words {piece.big!r} reach below {SAFE_BOTTOM}, where the app draws its description")
    else:
        y0 = lay.size[1] - lay.letterbox - lay.big_gap - h
    # Placed by their centre, so the pop grows out of one spot
    graph.then("v5", f"[big]overlay=x=(W-w)/2:y='{y0}+({h}-h)/2':eval=frame:enable='between(t,{s},{e:.3f})'")


def _end_card(graph, piece, card):
    source = graph.add_still(card, piece.dur)
    graph.chains.append(f"[{source}:v]format=rgba,fade=t=in:st={piece.end_at or 0:.3f}:d=0.25:alpha=1[endcard]")
    graph.then("v7", "[endcard]overlay=0:0")


# The pointer to the related video: in a little after the end card, low on the left, bobbing down at the link
POINTER_X, POINTER_IN, POINTER_BOB, POINTER_BEAT = 36, 0.8, 16, 0.75


def _pointer(graph, piece, png):
    from PIL import Image
    with Image.open(png) as picture:
        height = picture.height
    source = graph.add_still(png, piece.dur)
    s = (piece.end_at or 0) + POINTER_IN
    graph.chains.append(f"[{source}:v]format=rgba,fade=t=in:st={s:.2f}:d=0.2:alpha=1[pointer]")
    # Its shadow may reach a little past SAFE_BOTTOM, as the big words' does; the arrow's tip stays above it at the bottom of a bob
    base = SAFE_BOTTOM + 20 - height
    y = f"{base - POINTER_BOB}+{POINTER_BOB}*abs(sin(PI*t/{POINTER_BEAT}))"
    graph.then("v8", f"[pointer]overlay=x={POINTER_X}:y='{y}':eval=frame:enable='gte(t,{s:.2f})'")


def render_piece(ffmpeg, layout, piece, index, work, cards):
    """One piece of the cut to its own file in `work`, at full quality, with no sound; `cards` are the cards' paths by name."""
    out = work / f"piece_{index:03d}.mp4"
    graph = FilterGraph()
    if piece.kind == "card":
        graph.add_still(cards[piece.name], piece.dur + 0.1)
        graph.chains.append(f"[0:v]fps={FPS},format=yuv420p[v0]")
    else:
        _footage(graph, layout, piece)
    if piece.punch:
        _punch(graph, layout, piece)
    if LAYOUTS[layout].letterbox and piece.kind == "shot":
        _letterbox(graph, LAYOUTS[layout].letterbox)
    if piece.title:
        _title(graph, piece, cards["title"])
    if piece.caption:
        _caption(graph, layout, piece, work / f"caption_{index:03d}.png")
    if piece.big:
        _big(graph, layout, piece, work / f"big_{index:03d}.png")
    if piece.end:
        _end_card(graph, piece, cards["end"])
    if piece.pointer:
        _pointer(graph, piece, cards["pointer"])
    fades = []
    if piece.fade_in:
        fades.append(f"fade=t=in:st=0:d={piece.fade_in}")
    if piece.fade_out:
        fades.append(f"fade=t=out:st={piece.dur - piece.fade_out:.3f}:d={piece.fade_out}")
    graph.then("v", ",".join(fades + ["format=yuv420p", "setsar=1"]))

    script = work / f"graph_{index:03d}.txt"
    script.write_text(";\n".join(graph.chains), encoding="utf-8")
    subprocess.run(ffmpeg_command(
        ffmpeg, *graph.inputs, "-/filter_complex", str(script), "-map", "[v]", "-frames:v", str(round(piece.dur * FPS)),
        "-r", str(FPS), "-c:v", "libx264", "-preset", "veryfast", "-crf", "12", "-pix_fmt", "yuv420p", "-an", str(out)),
        check=True)
    return out
