package com.createengines.engine;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.CamProfiles;
import com.createengines.engine.sim.Camshaft;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.topology.EngineLayout.Cylinder;
import com.createengines.engine.topology.PrecisionParts;
import com.createengines.registry.CEDataMaps;

/** Which simulated cylinder a scanned one is: a four-stroke, a rotor's chamber, or one of the two two-strokes. */
final class CylinderModels {

	private CylinderModels() {
	}

	/**
	 * A fresh model of {@code cylinder}, on {@code camshaft} if it has one, sized as the engine is. Fuel, ignition and the
	 * pipes' flow are the caller's to set.
	 */
	static CylinderModel of(Cylinder cylinder, @Nullable Camshaft camshaft, EngineScale size) {
		// A rotor's ports are cut in its housing, so it needs no camshaft to time them
		if (cylinder.rotary())
			return CylinderModel.rotary(size.apply(CEDataMaps.rotaryStats().apply(PrecisionParts.rotarySpec(cylinder.precision()))),
				CamProfiles.rotary(), cylinder.tdcAngle(), cylinder.chamber());
		CylinderSpec spec = size.apply(CEDataMaps.partStats(PrecisionParts.has(cylinder.precision(), PrecisionParts.BORE))
			.apply(PrecisionParts.spec(cylinder.precision(), cylinder.effects())));
		if (!cylinder.ported())
			return new CylinderModel(spec, CamProfiles.basic(), cylinder.tdcAngle(), camshaft, cylinder.lobeAngle());
		// A two-stroke's ports are its own: a cam profile is a four-stroke's valve timing
		return cylinder.uniflow() ? CylinderModel.uniflow(spec, cylinder.tdcAngle(), camshaft, cylinder.lobeAngle())
			: CylinderModel.crankcase(spec, cylinder.tdcAngle());
	}
}
