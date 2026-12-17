package com.createengines.engine;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.battery.BatteryBank;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.engine.sim.BatteryChemistry;
import com.createengines.engine.sim.ChargePriority;
import com.createengines.engine.sim.IgnitionCoil;
import com.createengines.engine.sim.IgnitionSource;
import com.createengines.engine.sim.InjectorAssist;
import com.createengines.engine.sim.PlasmaIgnition;
import com.createengines.engine.sim.Tuning;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The electrical supply behind an engine's spark plugs: every battery touching the engine, and the rest of each bank, drawn
 * on together so the bank runs down evenly. With no battery at all a plug still counts as fitted, it just never fires.
 * <p>
 * A cold engine makes each spark cost more charge ({@link BatteryChemistry#sparkCost}); the controller says how cold it is each
 * tick. The same supply feeds a starter turning a spark engine over ({@link #drawCranking}).
 */
public final class BatteryIgnition implements IgnitionSource {

	private final Level level;
	private final List<BlockPos> batteries;
	/** The batteries behind {@link #batteries}, looked up again when the game tick changes: a step is many sparks, a tick is many steps. */
	private final List<BatteryBlockEntity> found = new ArrayList<>();
	private long foundAt = Long.MIN_VALUE;
	/** How cold the engine feels, 0 to 1, as the controller last said. */
	private volatile double engineCold;

	public BatteryIgnition(Level level, List<BlockPos> batteries) {
		this.level = level;
		this.batteries = batteries;
	}

	/** Tells the supply how cold the engine is (0 warm to 1 as cold as it gets), which sets what a spark costs. */
	public void setEngineCold(double cold) {
		engineCold = cold;
	}

	private List<BatteryBlockEntity> supply() {
		long now = level.getGameTime();
		if (now != foundAt) {
			foundAt = now;
			found.clear();
			for (BlockPos pos : batteries)
				if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BatteryBlockEntity battery)
					found.add(battery);
		}
		return found;
	}

	private float sparkCost() {
		return (float) BatteryChemistry.sparkCost(engineCold, Tuning.batteryCold);
	}

	@Override
	public boolean installed() {
		return true;
	}

	@Override
	public boolean powered() {
		return BatteryBank.deliverable(supply()) >= sparkCost() - 1e-4f;
	}

	@Override
	public boolean spark() {
		return BatteryBank.drawAll(supply(), sparkCost());
	}

	/**
	 * The Plasma Injection Systems' draw on the same batteries: the ignition itself, so like a plug it may take from a reserve,
	 * at {@link PlasmaIgnition#SPARKS} times the charge.
	 */
	private final IgnitionSource plasma = new IgnitionSource() {
		@Override
		public boolean installed() {
			return true;
		}

		@Override
		public boolean powered() {
			return BatteryBank.deliverable(supply()) >= plasmaCost() - 1e-4f;
		}

		@Override
		public boolean spark() {
			return BatteryBank.drawAll(supply(), plasmaCost());
		}

		@Override
		public boolean plasma() {
			return true;
		}
	};

	private float plasmaCost() {
		return (float) (sparkCost() * PlasmaIgnition.SPARKS);
	}

	/** What a cylinder with a Plasma Injection System fitted is lit by. */
	public IgnitionSource plasmaIgnition() {
		return plasma;
	}

	/** Whether the batteries can spare {@code cost} for an optional use, which a battery set to reserve is kept from ({@link ChargePriority}). */
	private boolean spares(double cost) {
		return BatteryBank.deliverable(supply(), ChargePriority.Use.OPTIONAL) >= cost - 1e-4f;
	}

	/** Draws {@code cost} for an optional use if the batteries can spare all of it, and returns whether they did. */
	private boolean drawSpare(double cost) {
		if (!spares(cost))
			return false;
		BatteryBank.drawUpTo(supply(), (float) cost, ChargePriority.Use.OPTIONAL);
		return true;
	}

	/**
	 * The injector assists' draw on the same batteries, an optional use of charge: it cannot take from a reserve, which is kept for
	 * the plugs and the starter.
	 */
	private final InjectorAssist assist = new InjectorAssist() {
		@Override
		public boolean installed() {
			return true;
		}

		@Override
		public boolean powered() {
			return spares(COST);
		}

		@Override
		public boolean fire() {
			return drawSpare(COST);
		}
	};

	/** What a cylinder with an assist fitted draws its shots' charge through. */
	public InjectorAssist assist() {
		return assist;
	}

	/**
	 * The ignition coils' draw, on top of the plug's own spark. Like the assist it is an optional use of charge, so a reserve is
	 * kept for the plugs and the starter: a coil can never leave a plain spark without its charge.
	 */
	private final IgnitionCoil coil = new IgnitionCoil() {
		@Override
		public boolean installed() {
			return true;
		}

		@Override
		public boolean powered() {
			return spares(COST);
		}

		@Override
		public boolean fire() {
			return drawSpare(COST);
		}
	};

	/** What a cylinder with a coil fitted draws its sparks' extra charge through. */
	public IgnitionCoil coil() {
		return coil;
	}

	/** Whether the batteries are there at all: an engine with none has no supply to draw a starter's current from. */
	public boolean hasBatteries() {
		return !supply().isEmpty();
	}

	/** How much of the bank's capacity it can give now, 0 to 1. */
	public double deliverableShare() {
		List<BatteryBlockEntity> supply = supply();
		float capacity = BatteryBank.capacity(supply);
		return capacity <= 0 ? 0 : BatteryBank.deliverable(supply) / capacity;
	}

	/** Takes what a starter turning the engine over uses this tick ({@link BatteryChemistry#crankDraw}), as much of it as there is. */
	public void drawCranking() {
		BatteryBank.drawUpTo(supply(), (float) BatteryChemistry.crankDraw(engineCold, deliverableShare()));
	}
}
