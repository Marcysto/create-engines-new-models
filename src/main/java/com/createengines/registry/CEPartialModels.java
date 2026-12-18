package com.createengines.registry;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankThrowBlock;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.engine.sim.Wear;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

public final class CEPartialModels {

	public static final PartialModel CRANKSHAFT = block("crankshaft/block");
	public static final PartialModel CRANK_THROW = block("crank_throw/block");
	public static final PartialModel LIGHT_CRANK_THROW = block("light_crank_throw/block");
	public static final PartialModel HEAVY_CRANK_THROW = block("heavy_crank_throw/block");
	public static final PartialModel BALANCED_CRANK_THROW = block("balanced_crank_throw/block");
	/**
	 * A throw with a split pin fitted, in parts: the hub (shaft stubs and counterweights) turns with the throw angle, and the
	 * low and high halves of the pin, each with its web, half the split angle either side of it. Standard, light, heavy, balanced.
	 */
	private static final PartialModel[] SPLIT_HUBS = splitParts("hub");
	private static final PartialModel[] SPLIT_LOWS = splitParts("low");
	private static final PartialModel[] SPLIT_HIGHS = splitParts("high");
	public static final PartialModel CAMSHAFT = block("camshaft/block");
	public static final PartialModel CAM_LOBE = block("cam_lobe/block");
	/** A lobe set's shaft, collars and spacers, and then its three lobes, each turned on its own. */
	public static final PartialModel CAM_LOBE_SHAFT = block("cam_lobe/shaft");
	public static final PartialModel CAM_LOBE_INTAKE = block("cam_lobe/intake");
	public static final PartialModel CAM_LOBE_EXHAUST = block("cam_lobe/exhaust");
	public static final PartialModel CAM_LOBE_INJECTOR = block("cam_lobe/injector");
	public static final PartialModel ROTOR_ECCENTRIC = block("rotor_housing/eccentric");
	public static final PartialModel ROTOR = block("rotor_housing/rotor");
	public static final PartialModel PISTON = block("cylinder/piston");
	public static final PartialModel FORGED_PISTON = block("cylinder/forged_piston");
	public static final PartialModel HIGH_COMPRESSION_PISTON = block("cylinder/high_compression_piston");
	public static final PartialModel LOW_COMPRESSION_PISTON = block("cylinder/low_compression_piston");
	/** The rings fitted to a piston, drawn at its own pose: one model for one, two and three. */
	private static final PartialModel[] PISTON_RINGS = {block("cylinder/rings_1"), block("cylinder/rings_2"), block("cylinder/rings_3")};
	public static final PartialModel HIGH_COMPRESSION_ROTOR = block("rotor_housing/high_compression_rotor");
	public static final PartialModel LOW_COMPRESSION_ROTOR = block("rotor_housing/low_compression_rotor");
	public static final PartialModel LIGHTWEIGHT_ROTOR = block("rotor_housing/lightweight_rotor");
	public static final PartialModel PRECISION_ROTOR = block("rotor_housing/precision_rotor");
	public static final PartialModel CONNECTING_ROD = block("cylinder/rod");
	public static final PartialModel LIGHT_CONNECTING_ROD = block("cylinder/light_rod");
	public static final PartialModel HEAVY_CONNECTING_ROD = block("cylinder/heavy_rod");
	public static final PartialModel VALVE_STEM = block("cylinder_head/valve");
	/** The wear mode's wrecks, each laid over the part it is the wreck of: a head a rod went through, a gasket pushed out of the joint, the wreck in a bore. */
	public static final PartialModel HEAD_WRECK = block("cylinder_head/wreck");
	public static final PartialModel HEAD_BLOWN_GASKET = block("cylinder_head/blown_gasket");
	public static final PartialModel HEAD_WARPED = block("cylinder_head/warped");
	public static final PartialModel CYLINDER_WRECK = block("cylinder/wreck");
	/** A rotor housing's Plasma Injection System, drawn over the plug its static model shows. */
	public static final PartialModel ROTOR_PLASMA = block("rotor_housing/plasma");
	/** The injector assist on a housing's injector; block entity data, so drawn as a part and not by the blockstate. */
	public static final PartialModel ROTOR_ASSIST = block("rotor_housing/assist");
	/** A failed set of apex seals, sprung out of a rotor housing, in the frame of a housing whose shaft stands upright. */
	public static final PartialModel ROTOR_WRECK = block("rotor_housing/wreck");
	/** A scorched band and a ring of heat colour, drawn at a seized piston's own pose. */
	public static final PartialModel SEIZED_RING = block("cylinder/seized_ring");
	/** A pushrod beside a cylinder block that a cam works from the side, and the rocker on the head it tips. */
	public static final PartialModel PUSHROD = block("cylinder/pushrod");
	public static final PartialModel ROCKER = block("cylinder_head/rocker");
	/** The flap of a rain cap, which the renderer lifts about its hinge. */
	public static final PartialModel RAIN_CAP_FLAP = block("rain_cap/flap");
	public static final PartialModel TURBO_WHEEL = block("turbocharger/wheel");
	public static final PartialModel TURBO_PORT = block("turbocharger/port");
	public static final PartialModel SUPERCHARGER_ROTOR = block("supercharger/rotor");
	public static final PartialModel FLYWHEEL_DISC = block("cast_flywheel/disc");
	/** A Dual-Mass Flywheel's two masses, drawn apart so the secondary can lag the primary (see SpringPackLag). */
	public static final PartialModel DUAL_MASS_PRIMARY = block("dual_mass_flywheel/primary");
	public static final PartialModel DUAL_MASS_SECONDARY = block("dual_mass_flywheel/secondary");

	private CEPartialModels() {
	}

	/** What turns in a crankshaft or throw block in {@code state}. */
	public static PartialModel crank(BlockState state) {
		if (!(state.getBlock() instanceof CrankThrowBlock block))
			return CRANKSHAFT;
		return switch (block.crankType()) {
			case STANDARD -> CRANK_THROW;
			case LIGHT -> LIGHT_CRANK_THROW;
			case HEAVY -> HEAVY_CRANK_THROW;
			case BALANCED -> BALANCED_CRANK_THROW;
		};
	}

	/** What turns with the throw angle in a throw with a split pin fitted: its shaft stubs and counterweights, with no pin. */
	public static PartialModel splitHub(BlockState state) {
		return SPLIT_HUBS[((CrankThrowBlock) state.getBlock()).crankType()
			.ordinal()];
	}

	/** The pin of a throw with a split pin that sits lower on the shaft, in the throw's own kind. */
	public static PartialModel splitLow(BlockState state) {
		return SPLIT_LOWS[((CrankThrowBlock) state.getBlock()).crankType()
			.ordinal()];
	}

	/** The pin of a throw with a split pin that sits higher on the shaft. */
	public static PartialModel splitHigh(BlockState state) {
		return SPLIT_HIGHS[((CrankThrowBlock) state.getBlock()).crankType()
			.ordinal()];
	}

	private static PartialModel[] splitParts(String part) {
		String[] names = {"crank_throw", "light_crank_throw", "heavy_crank_throw", "balanced_crank_throw"};
		PartialModel[] models = new PartialModel[names.length];
		for (int i = 0; i < names.length; i++)
			models[i] = block(names[i] + "/split_" + part);
		return models;
	}

	/** The model a cylinder draws for the rod fitted in it. */
	public static PartialModel rod(Wear.Rod kind) {
		return switch (kind) {
			case STANDARD -> CONNECTING_ROD;
			case LIGHT -> LIGHT_CONNECTING_ROD;
			case HEAVY -> HEAVY_CONNECTING_ROD;
		};
	}

	/** Every piston a cylinder draws, in the order {@link #pistonIndex} numbers them. */
	public static PartialModel[] pistons() {
		return new PartialModel[] {PISTON, FORGED_PISTON, HIGH_COMPRESSION_PISTON, LOW_COMPRESSION_PISTON};
	}

	/** Which of {@link #pistons} a cylinder in {@code state} draws. */
	public static int pistonIndex(BlockState state) {
		return switch (state.getValue(CylinderBlock.COMPRESSION)) {
			case HIGH -> 2;
			case LOW -> 3;
			case STANDARD -> state.getValue(CylinderBlock.FORGED_PISTON) ? 1 : 0;
		};
	}

	/** The model of {@code count} piston rings, 1 to 3. */
	public static PartialModel rings(int count) {
		return PISTON_RINGS[count - 1];
	}

	/** Every rotor a housing draws, in the order {@link #rotorIndex} numbers them. */
	public static PartialModel[] rotors() {
		return new PartialModel[] {ROTOR, HIGH_COMPRESSION_ROTOR, LOW_COMPRESSION_ROTOR, LIGHTWEIGHT_ROTOR, PRECISION_ROTOR};
	}

	/** Which of {@link #rotors} a housing in {@code state} draws. */
	public static int rotorIndex(BlockState state) {
		return switch (state.getValue(RotorHousingBlock.MAKE)) {
			case LIGHTWEIGHT -> 3;
			case PRECISION -> 4;
			case STANDARD -> switch (state.getValue(RotorHousingBlock.COMPRESSION)) {
				case STANDARD -> 0;
				case HIGH -> 1;
				case LOW -> 2;
			};
		};
	}

	/** The center differential's planetary set, drawn lying flat (axis up) like Create's cogwheels, at full size. */
	public static final PartialModel CENTER_DIFFERENTIAL_RING = block("center_differential/ring");
	public static final PartialModel CENTER_DIFFERENTIAL_CARRIER = block("center_differential/carrier");
	public static final PartialModel CENTER_DIFFERENTIAL_HUB = block("center_differential/hub");
	/** The torsen's few-toothed gears, drawn lying flat (axis up) at full size: brass side gears, steel element gears. */
	public static final PartialModel TORSEN_SIDE_GEAR = block("torsen_differential/side_gear");
	public static final PartialModel TORSEN_ELEMENT_GEAR = block("torsen_differential/element_gear");

	/** A hot exhaust pipe's glow along each open end, by {@link Direction#ordinal()}: on a thin pipe and on a Hi-flow one. */
	public static final PartialModel[] EXHAUST_GLOW = glow("exhaust_manifold");
	public static final PartialModel[] HI_FLOW_EXHAUST_GLOW = glow("hi_flow_exhaust_manifold");

	private static PartialModel[] glow(String pipe) {
		Direction[] directions = Direction.values();
		PartialModel[] models = new PartialModel[directions.length];
		for (int i = 0; i < directions.length; i++)
			models[i] = block(pipe + "/glow_" + directions[i].getName());
		return models;
	}

	private static PartialModel block(String path) {
		return PartialModel.of(CreateEngines.asResource("block/" + path));
	}

	/** Loads the class so the partials are registered before models bake. */
	public static void init() {
	}
}
