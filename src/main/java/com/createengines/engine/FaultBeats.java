package com.createengines.engine;

import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.effects.ExhaustLook;
import com.createengines.engine.sim.Camshaft;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.engine.topology.EngineLayout.Cylinder;
import net.minecraft.world.level.Level;

import java.util.Arrays;

/**
 * Where in its cycle an engine's worn and broken parts are to be heard ({@link FaultBeat}), for its summary. Wear mode
 * only, and only the sound: nothing here changes how the engine runs. Rotor housings have none of these parts.
 */
final class FaultBeats {

	/** How worn a rod is before it is heard: while a Service Kit can still set it right, and well before it can be thrown. */
	static final double ROD_HEARD_FROM = 0.3;
	/** How often the parts are looked at again, in ticks. */
	private static final int EVERY = 10;
	private static final int[] NONE = new int[0];

	private final EngineController engine;
	private int[] beats = NONE;
	private long readAt = Long.MIN_VALUE;

	FaultBeats(EngineController engine) {
		this.engine = engine;
	}

	int[] read() {
		Level level = engine.primary.getLevel();
		if (!Tuning.wearMode || level == null)
			return NONE;
		long now = level.getGameTime();
		if (readAt == Long.MIN_VALUE || now - readAt >= EVERY) {
			readAt = now;
			beats = build(level);
		}
		return beats;
	}

	/** How strongly a rod this worn is heard, 0 (not yet) to {@link FaultBeat#LOUDEST}. */
	static int rodLevel(double wear) {
		if (!(wear >= ROD_HEARD_FROM))
			return 0;
		return 1 + (int) Math.round((Math.min(1, wear) - ROD_HEARD_FROM) / (1 - ROD_HEARD_FROM) * (FaultBeat.LOUDEST - 1));
	}

	private int[] build(Level level) {
		var cylinders = engine.layout.cylinders();
		int working = 0;
		for (CylinderModel model : engine.models)
			if (model != null)
				working++;
		int[] found = new int[cylinders.size() * 4];
		int count = 0;
		for (int i = 0; i < cylinders.size(); i++) {
			Cylinder cylinder = cylinders.get(i);
			if (cylinder.rotary())
				continue;
			CylinderModel model = engine.models.get(i);
			if (model == null) {
				// A blown gasket stops its cylinder, so the place it would have fired is worked out from its lobe. A thrown
				// rod or a broken head has nothing left to chuff
				int faults = engine.faultsOf(cylinder);
				double angle = firingAngle(cylinder);
				if (CylinderFault.BLOWN_GASKET.in(faults) && !CylinderFault.THROWN_ROD.in(faults) && !Double.isNaN(angle)) {
					found[count++] = FaultBeat.pack(angle, FaultBeat.Kind.GASKET, FaultBeat.LOUDEST);
					if (cylinder.ported())
						found[count++] = FaultBeat.pack(angle + 360, FaultBeat.Kind.GASKET, FaultBeat.LOUDEST);
				}
				continue;
			}
			if (!model.isTimed())
				continue;
			double angle = model.firingRotorAngle();
			int knock = Math.round(ExhaustLook.knockPing((float) model.lastCycle().preignition, working)
				* FaultBeat.LOUDEST);
			if (knock > 0) {
				found[count++] = FaultBeat.pack(angle, FaultBeat.Kind.KNOCK, knock);
				if (model.twoStroke())
					found[count++] = FaultBeat.pack(angle + 360, FaultBeat.Kind.KNOCK, knock);
			}
			CylinderBlockEntity body = WearKeeper.body(level, cylinder);
			int rod = body == null ? 0 : rodLevel(body.rodWear());
			if (rod > 0) {
				// Once a turn of the crank: at its firing top and at the other
				found[count++] = FaultBeat.pack(angle, FaultBeat.Kind.ROD, rod);
				found[count++] = FaultBeat.pack(angle + 360, FaultBeat.Kind.ROD, rod);
			}
		}
		if (count == 0)
			return NONE;
		int[] made = Arrays.copyOf(found, count);
		// By angle, which is the top of the packed value
		Arrays.sort(made);
		return Arrays.equals(made, beats) ? beats : made;
	}

	/** Where a cylinder with no model would fire, or NaN where nothing times it; within one turn for a two-stroke. */
	private double firingAngle(Cylinder cylinder) {
		// A crankcase two-stroke has no cam: it fires as its piston reaches the top
		if (cylinder.ported() && !cylinder.uniflow())
			return (engine.sim.direction() * cylinder.tdcAngle() % 360 + 360) % 360;
		if (cylinder.camLine() < 0)
			return Double.NaN;
		Camshaft cam = engine.camshafts.get(cylinder.camLine());
		if (!(cylinder.ported() ? cam.locksAtCrankSpeed() : cam.isPhaseLocked()))
			return Double.NaN;
		// How far the cam turns for each degree of crank
		double ratio = cylinder.ported() ? 1 : Camshaft.FOUR_STROKE_RATIO;
		double lobe = cylinder.lobeAngle();
		double leader = cylinder.lobeLeaderTdc();
		if (!Double.isNaN(leader)) {
			double apart = engine.sim.direction() > 0 ? cylinder.tdcAngle() - leader : leader - cylinder.tdcAngle();
			lobe += ((apart % 360 + 360) % 360) * ratio;
		}
		double angle = lobe / ratio;
		return cylinder.ported() ? angle % 360 : angle;
	}
}
