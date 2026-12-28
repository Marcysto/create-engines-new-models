package com.createengines.engine.topology;

import java.util.List;

/** A two-stroke with a cam has no stroke that draws: only a blower in its intake moves air through it, or it says so. */
final class BlowerFit {

	private BlowerFit() {}

	/**
	 * @param ported whether the cylinder is a Ported Cylinder
	 * @param cammed whether it has a cam lobe; one cut off from its camshaft counts too
	 */
	static int apply(int faults, boolean ported, boolean cammed, List<EngineLayout.PortNetwork> ports, int intake) {
		boolean uniflow = ported && (cammed || CylinderFault.BROKEN_CAM.in(faults));
		if (uniflow && intake >= 0 && ports.get(intake)
			.superchargers()
			.isEmpty())
			return faults | CylinderFault.NO_BLOWER.bit();
		return faults;
	}
}
