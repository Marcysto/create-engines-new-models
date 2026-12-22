package com.createengines.engine;

import com.createengines.compat.pollution.PollutionCompat;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.airflow.PortKind;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.engine.sim.Altitude;
import com.createengines.engine.sim.BiomeAir;
import com.createengines.engine.sim.IntakeAir;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineLayout.Cylinder;
import com.createengines.engine.topology.EngineTopology;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** The air an engine breathes where it is, and the world water round one on a moving structure. Part of {@link EngineController}. */
final class EngineAmbient {

	private final EngineController engine;

	EngineAmbient(EngineController engine) {
		this.engine = engine;
	}

	/** The level the world around the engine is read in: its anchor's (a packed engine), else its own. */
	private Level worldLevel() {
		EngineAnchor anchor = engine.primary.anchor();
		return anchor != null ? anchor.level() : engine.primary.getLevel();
	}

	/** The cell the world around the engine is read at: the anchor's block (a packed engine), else the crank's own. */
	private BlockPos worldPos() {
		EngineAnchor anchor = engine.primary.anchor();
		return anchor != null ? anchor.pos() : engine.primary.getBlockPos();
	}

	/** Where an opening is read: the anchor's block for a packed engine, whose design cells are no place in the world. */
	private BlockPos readingAt(BlockPos opening) {
		return engine.primary.anchor() != null ? worldPos() : opening;
	}

	/**
	 * How thick the air is where this engine really is. On a moving structure (Sable) that is its height in the world, not its
	 * plot's, and it changes as the structure climbs, so it is read again every {@link #AIR_INTERVAL} ticks.
	 */
	double airDensity() {
		readIntakeAir();
		return heightDensity() * (1 - intakeLoss);
	}

	/** The share of its air density the engine loses to dirty air at its intakes: 0 unless polluted intake air is on. */
	double intakeLoss;

	/**
	 * Reads what the air at each intake opening holds and works out what it costs after any filter, as the mean over the intake
	 * lines that open to the air. The reading of each mouth is cached, so this is cheap to ask for often.
	 */
	void readIntakeAir() {
		Level level = worldLevel();
		if (level == null || !PollutionCompat.pollutedIntake()) {
			intakeLoss = 0;
			return;
		}
		long full = PollutionCompat.dirtiestAir();
		double lost = 0;
		int lines = 0;
		for (EngineLayout.PortNetwork network : engine.layout.ports()) {
			if (network.kind() != PortKind.INTAKE || network.outlets()
				.isEmpty())
				continue;
			double dirt = 0;
			for (BlockPos opening : network.outlets())
				dirt += IntakeAir.dirt(
					PollutionCompat.gasAtMouth(level, readingAt(opening)), full);
			lost += IntakeAir.loss(dirt / network.outlets()
				.size(), network.filtering());
			lines++;
		}
		intakeLoss = lines == 0 ? 0 : lost / lines;
	}

	/** The air density where the engine is, from its height alone (or Sable's pressure). */
	double heightDensity() {
		if (!Tuning.altitudeThinning)
			return 1;
		Level level = worldLevel();
		BlockPos at = worldPos();
		if (level != null && Tuning.sableAirPressure) {
			// With Sable the air is as thick as its own pressure says where the engine is, so a plane's ceiling is Sable's
			double pressure = SableCompat.airPressure(level, at);
			if (!Double.isNaN(pressure))
				return pressure;
		}
		return Altitude.density(level == null ? at.getY() : SableCompat.worldY(level, at));
	}

	/** The air at the intakes in degrees Celsius, or {@link EngineSummary#NO_AIR_READING} while the biome's air is not read. */
	float intakeCelsius = EngineSummary.NO_AIR_READING;

	/**
	 * Reads how warm the air is from the biomes at the intake openings (the engine's own block when it has none) and returns it
	 * as the charge temperature the simulation takes: 1 with the setting off. Read when the engine is built; see
	 * {@link #followBiomeAir}.
	 */
	double readBiomeAir() {
		Level level = worldLevel();
		if (level == null || !Tuning.biomeIntakeAir) {
			intakeCelsius = EngineSummary.NO_AIR_READING;
			return 1;
		}
		double sum = 0;
		int read = 0;
		for (EngineLayout.PortNetwork network : engine.layout.ports()) {
			if (network.kind() != PortKind.INTAKE)
				continue;
			for (BlockPos opening : network.outlets()) {
				double degrees = celsiusAt(level, readingAt(opening));
				if (!Double.isNaN(degrees)) {
					sum += degrees;
					read++;
				}
			}
		}
		double degrees = read == 0 ? celsiusAt(level, worldPos()) : sum / read;
		if (Double.isNaN(degrees))
			degrees = BiomeAir.REFERENCE_CELSIUS;
		intakeCelsius = (float) degrees;
		return BiomeAir.chargeTemperature(degrees);
	}

	/**
	 * Reads the air again only when it can have changed without the engine being rebuilt: the setting was switched, or the engine
	 * is on a moving structure (Sable), which carries it from one biome to another.
	 */
	void followBiomeAir() {
		boolean read = intakeCelsius != EngineSummary.NO_AIR_READING;
		if (read != Tuning.biomeIntakeAir
			|| read && SableCompat.onStructure(worldLevel(), worldPos()))
			engine.sim.setAirTemperature(readBiomeAir());
	}

	/**
	 * The air's temperature in the biome of the cell {@code pos} is in, or NaN when that chunk is not loaded. The biome of the one
	 * cell, from a loaded chunk: {@code level.getBiome} blends with the cells round it, which at a chunk's edge loads the next.
	 */
	private static double celsiusAt(Level level, BlockPos pos) {
		BlockPos where = SableCompat.worldBlockPos(level, pos);
		if (!level.isLoaded(where))
			return Double.NaN;
		return BiomeAir.celsius(level.getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(where.getX()),
				net.minecraft.core.QuartPos.fromBlock(where.getY()), net.minecraft.core.QuartPos.fromBlock(where.getZ()))
			.value()
			.getBaseTemperature());
	}

	/** What {@link #worldWater} read last, and whether it has read at all; see {@link #watchWorldWater}. */
	int lastWorldWater;
	boolean worldWaterKnown;

	/**
	 * An engine on a moving structure (Sable) is under water when the world around the structure says so, which no block
	 * update tells it as the structure moves. Every {@link #AIR_INTERVAL} ticks it reads which of its cylinders, heads and
	 * outlets are in a real fluid, and when that changes it asks for a rescan, which makes the same check the scanner makes for
	 * any engine. Off a structure this costs one check.
	 */
	void watchWorldWater(Level level) {
		if (!SableCompat.onStructure(level, engine.primary.getBlockPos())) {
			worldWaterKnown = false;
			return;
		}
		int now = worldWater(level);
		if (worldWaterKnown && now != lastWorldWater)
			EngineTopology.markDirty(level, engine.primary.getBlockPos());
		lastWorldWater = now;
		worldWaterKnown = true;
	}

	int worldWater(Level level) {
		int hash = 1;
		for (Cylinder cylinder : engine.layout.cylinders()) {
			hash = 31 * hash + (SableCompat.wetInWorld(level, cylinder.pos())
				|| cylinder.head() != null && SableCompat.wetInWorld(level, cylinder.head()) ? 1 : 0);
		}
		for (var network : engine.layout.ports())
			for (BlockPos outlet : network.outlets()) {
				var state = level.getBlockState(outlet);
				hash = 31 * hash + (state.getBlock() instanceof PortOpeningBlock
					&& PortOpeningBlock.isFlooded(level, outlet, state) ? 1 : 0);
			}
		return hash;
	}
}
