"""The blocks that command an engine from outside: the Variable Governor and the brakes."""

from models.core import AXIS, AXIS_TOP, BRASS, BRASS_CASING, CASING, DARK, IRON, IRON_BLOCK, RED, box, shaft, write, write_item


def variable_governor():
    """A Governor's taller brother: the same plate and casing, high enough for two dials, and on its lid a hand throttle,
    a lever standing in a brass gate with a red knob."""
    textures = {"plate": IRON, "body": BRASS_CASING, "lid": BRASS, "lever": IRON_BLOCK, "knob": RED,
                "vent": IRON_BLOCK, "bolt": BRASS, "particle": BRASS_CASING}
    elements = [
        box((1, 0, 1), (15, 2, 15), "plate"),
        box((2, 2, 2), (14, 12, 14), "body"),
        box((3, 12, 3), (13, 13, 13), "lid"),
        # The gate: two rails the lever stands between, joined at the ends
        box((4, 13, 5.8), (12, 14, 7), "lid"),
        box((4, 13, 9), (12, 14, 10.2), "lid"),
        box((4, 13, 7), (5, 14, 9), "lid"),
        box((11, 13, 7), (12, 14, 9), "lid"),
        # The lever and its knob, resting toward the low end
        box((6.4, 13, 7.4), (7.6, 15, 8.6), "lever"),
        box((5.8, 15, 6.8), (8.2, 16, 9.2), "knob"),
        # A vent plate on each side, between the two dials
        box((4, 6.2, 1.6), (12, 7.8, 2), "vent"),
        box((4, 6.2, 14), (12, 7.8, 14.4), "vent"),
        box((1.6, 6.2, 4), (2, 7.8, 12), "vent"),
        box((14, 6.2, 4), (14.4, 7.8, 12), "vent"),
    ]
    for x in (1.2, 13.8):
        for z in (1.2, 13.8):
            elements.append(box((x, 2, z), (x + 1, 2.6, z + 1), "bolt"))
    write("variable_governor/block", textures, elements)
    write_item("variable_governor/item", "variable_governor/block")


BRAKE_TEXTURES = {"iron": IRON, "dark": DARK, "brass": BRASS, "pin": IRON_BLOCK, "cap": RED, "bearing": CASING,
                  "particle": IRON}


def compression_brake():
    """A camshaft's bearing frames with a rocker housing between them down one side, two rocker fingers reaching in to
    the shaft, and the solenoid that works them standing out of the side with its red cap. Drawn along Y like the cam
    lobe; the shaft itself is the renderer's, and is only part of the item."""
    body = [
        box((4.5, 1.5, 4.5), (11.5, 3.5, 11.5), "bearing"),
        box((4.5, 12.5, 4.5), (11.5, 14.5, 11.5), "bearing"),
        box((10, 3.5, 4.5), (13, 12.5, 11.5), "iron"),
        box((8, 5, 6), (10, 6.5, 10), "pin"),
        box((8, 9.5, 6), (10, 11, 10), "pin"),
        box((13, 4.5, 5.5), (15, 11.5, 10.5), "brass"),
        box((15, 6, 6.5), (15.5, 10, 9.5), "cap"),
    ]
    write("compression_brake/block", BRAKE_TEXTURES, body)
    textures = dict(BRAKE_TEXTURES, axis=AXIS, end=AXIS_TOP)
    write("compression_brake/item", textures, body + [shaft((6.5, 0, 6.5), (9.5, 16, 9.5))])
    # The part it is made from: one rocker on its pin, with the foot that presses the valve
    write("compression_brake/rocker_item", BRAKE_TEXTURES, [
        box((2, 6, 6.5), (13, 9, 9.5), "iron"),
        box((6, 5, 5), (9, 10, 11), "brass"),
        box((7, 6.5, 4), (8, 8.5, 12), "pin"),
        box((2, 3, 7), (4, 6, 9), "pin"),
        box((11, 9, 7), (13, 11, 9), "cap"),
    ])


def exhaust_brake_items():
    """The butterfly: a round plate, as chunky boxes, on a spindle with its lever."""
    write("exhaust_brake/butterfly_item", BRAKE_TEXTURES, [
        box((5, 3, 7.5), (11, 13, 8.5), "iron"),
        box((3, 5, 7.5), (5, 11, 8.5), "iron"),
        box((11, 5, 7.5), (13, 11, 8.5), "iron"),
        box((7, 1, 7), (9, 15, 9), "pin"),
        box((9, 13.5, 7.25), (14, 15, 8.75), "brass"),
    ])


def controls():
    variable_governor()
    compression_brake()
    exhaust_brake_items()
