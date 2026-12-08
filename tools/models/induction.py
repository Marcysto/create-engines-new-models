"""Turbochargers and superchargers."""

from models.core import BRASS, BRASS_CASING, CASING, COPPER_CASING, DARK, IRON, IRON_BLOCK, box, write


TURBO_WHEEL_TEXTURES = {"blade": BRASS, "hot": IRON_BLOCK, "shaft": IRON, "hub": IRON, "particle": BRASS}


def spun_box(a, b, tex, angle):
    """A box turned about the vertical axis through the middle of the block."""
    element = box(a, b, tex)
    if angle:
        element["rotation"] = {"origin": [8, (a[1] + b[1]) / 2, 8], "axis": "y", "angle": angle}
    return element


def blade_fan(slices, tex, thickness=0.55):
    """Eight vanes from four crossed plates (two square on, two at 45 degrees). Each slice is (y0, y1, radius): the
    stack steps in towards the nose, so the vanes sweep back from the hub like a real impeller. Plates at different
    angles are offset a hair in height so crossing faces never fight."""
    half = thickness / 2
    parts = []
    for i, angle in enumerate((0, 45, 90, -45)):
        nudge = 0.02 * i
        for y0, y1, r in slices:
            lo, hi = (y0, y1 - nudge) if y0 < y1 else (y1 + nudge, y0)
            a = (8 - r, lo, 8 - half) if angle in (0, 45, -45) else (8 - half, lo, 8 - r)
            b = (8 + r, hi, 8 + half) if angle in (0, 45, -45) else (8 + half, hi, 8 + r)
            parts.append(spun_box(a, b, tex, 0 if angle in (0, 90) else angle))
    return parts


def turbo_wheel():
    """Compressor wheel up (+Y), turbine wheel down, joined by the shaft. Each is a stepped, tapering hub on a back
    plate with a fan of vanes whose outline steps in towards the nose; the turbine is the finer, heavier of the two."""
    parts = [box((7.25, 6, 7.25), (8.75, 10, 8.75), "shaft")]
    # Compressor: back plate, tapering hub, nose nut, and vanes that shorten as they rise
    parts += [
        box((4.6, 10, 4.6), (11.4, 10.5, 11.4), "blade"),
        box((6.5, 10.5, 6.5), (9.5, 12.2, 9.5), "hub"),
        box((7, 12.2, 7), (9, 13.8, 9), "hub"),
        box((7.4, 13.8, 7.4), (8.6, 14.8, 8.6), "hub"),
        box((7.75, 14.8, 7.75), (8.25, 15.5, 8.25), "blade"),
    ]
    parts += blade_fan([(10.5, 11.9, 5.2), (11.9, 13.1, 4.4), (13.1, 14.1, 3.4), (14.1, 14.9, 2.4)], "blade")
    # Turbine: heavier back plate, a shorter, fatter hub, and a denser, shallower fan
    parts += [
        box((4.2, 5.5, 4.2), (11.8, 6, 11.8), "hot"),
        box((6.4, 3.8, 6.4), (9.6, 5.5, 9.6), "hub"),
        box((6.9, 2.4, 6.9), (9.1, 3.8, 9.1), "hub"),
        box((7.4, 1.4, 7.4), (8.6, 2.4, 8.6), "hub"),
        box((7.75, 0.8, 7.75), (8.25, 1.4, 8.25), "hot"),
    ]
    parts += blade_fan([(5.5, 4.4, 4.6), (4.4, 3.4, 3.8), (3.4, 2.4, 3.0), (2.4, 1.4, 2.1)], "hot", 0.45)
    return parts


def turbocharger():
    """Compressor housing up (+Y), turbine housing down, bearing housing between. The wheels are a separate model so
    they can spin; both housings are open at the middle of their outer faces so the wheels show."""
    textures = {"compressor": COPPER_CASING, "turbine": DARK, "centre": IRON, "bolt": BRASS, "pipe": BRASS,
                "particle": COPPER_CASING}

    def ring(y0, y1, hole, tex):
        lo, hi = 8 - hole, 8 + hole
        return [box((1, y0, 1), (15, y1, lo), tex), box((1, y0, hi), (15, y1, 15), tex),
                box((1, y0, lo), (lo, y1, hi), tex), box((hi, y0, lo), (15, y1, hi), tex)]

    elements = ring(10, 16, 2.5, "compressor") + ring(0, 6, 2, "turbine")
    elements += [
        # Bearing housing between the two, with its oil feed and the clamp bands that hold the housings on
        box((4.5, 6, 4.5), (11.5, 10, 11.5), "centre"),
        box((3.5, 6.5, 3.5), (12.5, 7.5, 12.5), "bolt"),
        box((3.5, 8.5, 3.5), (12.5, 9.5, 12.5), "bolt"),
        box((11.5, 7, 7.25), (13.5, 8.75, 8.75), "pipe"),
        box((12.75, 8.75, 7.25), (13.5, 10.5, 8.75), "pipe"),
    ]
    for x in (1.6, 13.4):
        for z in (1.6, 13.4):
            elements.append(box((x, 15.6, z), (x + 1, 16.2, z + 1), "bolt"))
            elements.append(box((x, -0.2, z), (x + 1, 0.4, z + 1), "bolt"))
    write("turbocharger/block", textures, elements)

    wheel_textures = TURBO_WHEEL_TEXTURES
    wheel = turbo_wheel()
    write("turbocharger/wheel", wheel_textures, wheel)
    write("turbocharger/item", {**textures, **wheel_textures}, elements + wheel)


def turbo_port():
    """The flange a turbocharger shows on a side that something is joined to. The housings stand a pixel in from the
    block's sides, so without it a pipe or an outlet on a side stops that pixel short. Modelled on the top face; the
    renderer turns it to each joined side."""
    write("turbocharger/port", {"flange": IRON, "particle": IRON}, [box((3, 15, 3), (13, 16, 13), "flange")])


def variable_turbocharger():
    """A turbocharger with a ring of vanes round its turbine: the same housings and wheels, in gold-coloured
    compressor casing, with a vane ring and an actuator on the turbine housing."""
    textures = {"compressor": BRASS_CASING, "turbine": DARK, "centre": IRON, "bolt": BRASS, "pipe": BRASS,
                "vane": IRON_BLOCK, "actuator": COPPER_CASING, "particle": BRASS_CASING}

    def ring(y0, y1, hole, tex):
        lo, hi = 8 - hole, 8 + hole
        return [box((1, y0, 1), (15, y1, lo), tex), box((1, y0, hi), (15, y1, 15), tex),
                box((1, y0, lo), (lo, y1, hi), tex), box((hi, y0, lo), (15, y1, hi), tex)]

    elements = ring(10, 16, 2.5, "compressor") + ring(0, 6, 2, "turbine")
    elements += [
        box((4.5, 6, 4.5), (11.5, 10, 11.5), "centre"),
        box((3.5, 6.5, 3.5), (12.5, 7.5, 12.5), "bolt"),
        box((3.5, 8.5, 3.5), (12.5, 9.5, 12.5), "bolt"),
        box((11.5, 7, 7.25), (13.5, 8.75, 8.75), "pipe"),
        box((12.75, 8.75, 7.25), (13.5, 10.5, 8.75), "pipe"),
        # The vane ring: a thin collar of blades just inside the turbine housing, and the actuator that turns it
        box((2.5, 2, 2.5), (13.5, 3, 13.5), "vane"),
        box((3.5, 3, 3.5), (12.5, 3.75, 12.5), "vane"),
        box((13.5, 1.5, 6), (16, 4.5, 10), "actuator"),
        box((15.5, 2.25, 7.25), (16.5, 3.75, 8.75), "bolt"),
    ]
    for x in (1.6, 13.4):
        for z in (1.6, 13.4):
            elements.append(box((x, 15.6, z), (x + 1, 16.2, z + 1), "bolt"))
            elements.append(box((x, -0.2, z), (x + 1, 0.4, z + 1), "bolt"))
    write("variable_turbocharger/block", textures, elements)

    wheel_textures = TURBO_WHEEL_TEXTURES
    wheel = turbo_wheel()
    write("variable_turbocharger/item", {**textures, **wheel_textures}, elements + wheel)


def square_ring(y0, y1, outer, hole, tex, **faces):
    """A flat square ring round the shaft: outer is its inset from the block's edge, hole its half-width."""
    lo, hi, near, far = 8 - hole, 8 + hole, outer, 16 - outer
    return [box((near, y0, near), (far, y1, lo), tex, **faces), box((near, y0, hi), (far, y1, far), tex, **faces),
            box((near, y0, lo), (lo, y1, hi), tex, **faces), box((hi, y0, lo), (far, y1, hi), tex, **faces)]


def supercharger_frame(tex, top_hole=2):
    """A casing frame round the blower's chamber: a cap at each end with a hole where the shaft turns, and a post at
    each corner. Between them each face has a square window into the chamber, so the roots rotor shows turning, and
    each window takes an intake pipe. The chamber's walls are dark so the rotor stands out against them. top_hole
    widens the top cap's hole for a part set into it."""
    posts = [box((x, 4, z), (x + 4, 12, z + 4), tex, **{"east" if x == 0 else "west": "chamber",
                                                         "south" if z == 0 else "north": "chamber"})
             for x in (0, 12) for z in (0, 12)]
    return (square_ring(0, 4, 0, 2, tex, up="chamber") + square_ring(12, 16, 0, top_hole, tex, down="chamber")
            + posts)


SUPERCHARGER_ROTOR_TEXTURES = {"shaft": IRON, "lobe": BRASS, "particle": BRASS}


def supercharger_rotor():
    """The shaft through the block and a roots rotor on it: two lobes at right angles round a square core, as the pair
    of a roots blower looks end on. A separate model so it can spin."""
    return [
        box((6, 0, 6), (10, 16, 10), "shaft"),
        box((3.5, 4, 6.5), (12.5, 12, 9.5), "lobe"),
        box((6.5, 4, 3.5), (9.5, 12, 12.5), "lobe"),
        box((5, 4.5, 5), (11, 11.5, 11), "lobe"),
    ]


def supercharger():
    """A belt-driven blower along the Y axis, in andesite casing: a frame with the rotor turning behind a window on
    each face (see supercharger_frame)."""
    textures = {"casing": CASING, "chamber": DARK, "particle": CASING}
    elements = supercharger_frame("casing")
    write("supercharger/block", textures, elements)
    rotor = supercharger_rotor()
    write("supercharger/rotor", SUPERCHARGER_ROTOR_TEXTURES, rotor)
    write("supercharger/item", {**textures, **SUPERCHARGER_ROTOR_TEXTURES}, elements + rotor)


def variable_supercharger():
    """The supercharger in brass casing with a variable-ratio drive: the same frame and rotor (shared, so it spins),
    with a copper drive drum set into the top, a pixel below the brass rim round it."""
    textures = {"casing": BRASS_CASING, "chamber": DARK, "drive": COPPER_CASING, "particle": BRASS_CASING}
    elements = supercharger_frame("casing", top_hole=5) + square_ring(12, 15, 3, 2, "drive", down="chamber")
    write("variable_supercharger/block", textures, elements)
    write("variable_supercharger/item", {**textures, **SUPERCHARGER_ROTOR_TEXTURES}, elements + supercharger_rotor())
