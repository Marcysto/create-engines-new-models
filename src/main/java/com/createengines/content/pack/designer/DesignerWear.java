package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.sim.Wear;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A part on the designer that wants servicing (benchtop designer, docs/ROADMAP-3.0.md: a pack is serviced on the designer). Read
 * off the blocks themselves, which tell a client their wear as they tell goggles, so either side can ask. Only what something can
 * be done about is one: wear a Service Kit has already brought down as far as it can is not.
 *
 * @param cell the block it is in
 * @param kind which part, or what has become of it
 * @param wear how worn it is, 0 to 1; 1 for a failure
 * @param kit  a Service Kit sets it right, or clears it out of the way; otherwise it takes a new part
 */
public record DesignerWear(BlockPos cell, Kind kind, double wear, boolean kit) {

	public enum Kind {
		PISTON, ROD, GASKET, PLUG, PLASMA, SEALS, TURBO, BATTERY,
		ROD_THROWN, PISTON_SEIZED, HEAD_BROKEN, HEAD_WARPED, GASKET_BLOWN, SEALS_FAILED, TURBO_FAILED, TURBO_LEAKING;

		/** Whether the part has failed, not only worn. */
		public boolean failure() {
			return ordinal() >= ROD_THROWN.ordinal();
		}
	}

	/** Everything on a design that wants servicing, failures first and then the most worn; nothing with the wear mode off. */
	public static List<DesignerWear> of(SchematicLevel design) {
		if (!Tuning.wearMode)
			return List.of();
		List<DesignerWear> found = new ArrayList<>();
		for (BlockPos cell : design.getBlockMap()
			.keySet())
			read(cell.immutable(), design.getBlockEntity(DesignerGrid.at(cell)), found);
		found.sort(Comparator.comparing((DesignerWear part) -> !part.kind()
			.failure())
			.thenComparing(Comparator.comparingDouble(DesignerWear::wear)
				.reversed())
			.thenComparing(DesignerWear::kind)
			.thenComparing(DesignerWear::cell));
		return List.copyOf(found);
	}

	private static void read(BlockPos cell, BlockEntity entity, List<DesignerWear> found) {
		if (entity instanceof CylinderBlockEntity body)
			cylinder(cell, body, found);
		else if (entity instanceof CylinderHeadBlockEntity head)
			head(cell, head, found);
		else if (entity instanceof RotorHousingBlockEntity housing) {
			if (housing.showsApexFailed())
				failed(cell, Kind.SEALS_FAILED, false, found);
			else
				worn(cell, Kind.SEALS, housing.apexWear(), found);
			if (housing.getBlockState()
				.getValue(RotorHousingBlock.HAS_SPARK_PLUG))
				worn(cell, housing.hasPlasma() ? Kind.PLASMA : Kind.PLUG, housing.plugWear(), found);
		} else if (entity instanceof TurbochargerBlockEntity turbo) {
			if (turbo.showsFailed())
				failed(cell, Kind.TURBO_FAILED, false, found);
			else if (turbo.showsSealLeak())
				failed(cell, Kind.TURBO_LEAKING, false, found);
			else
				worn(cell, Kind.TURBO, turbo.wear(), found);
		} else if (entity instanceof BatteryBlockEntity battery)
			worn(cell, Kind.BATTERY, battery.wear(), found);
	}

	private static void cylinder(BlockPos cell, CylinderBlockEntity body, List<DesignerWear> found) {
		if (body.showsThrown()) {
			// The wreck comes out first; what is missing after that the designer says anyway
			failed(cell, Kind.ROD_THROWN, true, found);
			return;
		}
		BlockState state = body.getBlockState();
		if (state.getValue(CylinderBlock.HAS_PISTON))
			if (body.showsSeized())
				failed(cell, Kind.PISTON_SEIZED, true, found);
			else
				worn(cell, Kind.PISTON, body.pistonWear(), found);
		if (state.getValue(CylinderBlock.HAS_ROD))
			worn(cell, Kind.ROD, body.rodWear(), found);
	}

	private static void head(BlockPos cell, CylinderHeadBlockEntity head, List<DesignerWear> found) {
		if (head.showsBroken()) {
			failed(cell, Kind.HEAD_BROKEN, false, found);
			return;
		}
		if (head.showsWarped())
			failed(cell, Kind.HEAD_WARPED, false, found);
		if (head.showsBlown())
			failed(cell, Kind.GASKET_BLOWN, false, found);
		else
			worn(cell, Kind.GASKET, head.gasketWear(), found);
		BlockState state = head.getBlockState();
		if (state.getValue(CylinderHeadBlock.HAS_SPARK_PLUG))
			worn(cell, state.getValue(CylinderHeadBlock.PLASMA) ? Kind.PLASMA : Kind.PLUG, head.plugWear(), found);
	}

	private static void failed(BlockPos cell, Kind kind, boolean kit, List<DesignerWear> found) {
		found.add(new DesignerWear(cell, kind, 1, kit));
	}

	private static void worn(BlockPos cell, Kind kind, double wear, List<DesignerWear> found) {
		if (wear > Wear.REPAIRED_TO)
			found.add(new DesignerWear(cell, kind, wear, Wear.repairable(wear)));
	}
}
