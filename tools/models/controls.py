"""The blocks that command an engine from outside: the Variable Governor and the brakes."""

from models.core import BRASS, BRASS_CASING, IRON, IRON_BLOCK, RED, box, write, write_item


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


def controls():
    variable_governor()
