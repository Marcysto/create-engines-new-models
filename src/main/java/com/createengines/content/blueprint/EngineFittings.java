package com.createengines.content.blueprint;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.WearService;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.sim.Wear;
import com.createengines.registry.CEItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The parts a player fits into a cylinder, a cylinder head or a rotor housing that are not on the block's state: a light or
 * heavy connecting rod, a gasket, and a rotor housing's Plasma Injection System. They change how the engine runs with the wear
 * mode on or off, so a blueprint carries them beside the dials, under the names below, and a build fits them and pays for them.
 * <p>
 * Only parts that differ from what a fresh block has are recorded, so a blueprint of a plain engine is the same as it always was.
 * Applying a blueprint to a standing engine leaves them alone: swapping parts is not setting a dial.
 */
public final class EngineFittings {

	/** The connecting rod's kind ({@link Wear.Rod} ordinal): 1 light, 2 heavy. Not written for a standard rod. */
	public static final String ROD = "rod";
	/** The gasket fitted in a head: 0 none (never written), else the {@link Wear.Gasket} ordinal plus one. */
	public static final String GASKET = "gasket";
	/** A rotor housing's Plasma Injection System, in its plug's place: 1. Not written for a spark plug. */
	public static final String PLASMA = "plasma";

	private EngineFittings() {
	}

	/** Whether a block takes this fitting. */
	public static boolean has(String blockId, String name) {
		Block block = EngineBlueprintPolicy.block(blockId);
		return ROD.equals(name) && block instanceof CylinderBlock || GASKET.equals(name) && block instanceof CylinderHeadBlock
			|| PLASMA.equals(name) && block instanceof RotorHousingBlock;
	}

	public static int min(String blockId, String name) {
		return has(blockId, name) ? 1 : Integer.MAX_VALUE;
	}

	public static int max(String blockId, String name) {
		if (!has(blockId, name))
			return Integer.MIN_VALUE;
		if (PLASMA.equals(name))
			return 1;
		return ROD.equals(name) ? Wear.Rod.values().length - 1 : Wear.Gasket.values().length;
	}

	/** The fittings on this block entity that differ from a fresh block's, by name. */
	public static void read(BlockEntity entity, Map<String, Integer> into) {
		if (entity instanceof CylinderBlockEntity cylinder && cylinder.rodKind() != Wear.Rod.STANDARD
			&& cylinder.getBlockState()
				.getValue(CylinderBlock.HAS_ROD))
			into.put(ROD, cylinder.rodKind()
				.ordinal());
		if (entity instanceof CylinderHeadBlockEntity head && head.hasGasketItem() && !head.showsBroken())
			into.put(GASKET, head.gasket()
				.ordinal() + 1);
		if (entity instanceof RotorHousingBlockEntity housing && housing.hasPlasma() && housing.getBlockState()
			.getValue(RotorHousingBlock.HAS_SPARK_PLUG))
			into.put(PLASMA, 1);
	}

	/** Fits what the part records into the block entity just placed. */
	public static void apply(@Nullable BlockEntity entity, Map<String, Integer> dials) {
		if (entity instanceof CylinderBlockEntity cylinder && dials.containsKey(ROD))
			cylinder.setRodKind(Wear.Rod.byId(dials.get(ROD)));
		if (entity instanceof CylinderHeadBlockEntity head && dials.containsKey(GASKET) && dials.get(GASKET) > 0)
			head.fit(Wear.Gasket.byId(dials.get(GASKET) - 1));
		if (entity instanceof RotorHousingBlockEntity housing && dials.containsKey(PLASMA))
			housing.setPlasma(true);
	}

	/**
	 * What one block costs with its fittings: the standard cost, except that a light or heavy rod is paid for in place of the
	 * standard one, and a gasket is paid for on top. Null if the block has nothing to pay for it with, as {@code cost} says.
	 */
	public static @Nullable List<ItemStack> cost(BlockState state, Map<String, Integer> dials) {
		Integer rod = dials.get(ROD);
		boolean rodFitted = rod != null && state.getBlock() instanceof CylinderBlock && state.getValue(CylinderBlock.HAS_ROD)
			&& Wear.Rod.byId(rod) != Wear.Rod.STANDARD;
		boolean plasma = dials.containsKey(PLASMA) && state.getBlock() instanceof RotorHousingBlock
			&& state.getValue(RotorHousingBlock.HAS_SPARK_PLUG);
		BlockState priced = rodFitted ? state.setValue(CylinderBlock.HAS_ROD, false) : state;
		List<ItemStack> stacks = BlueprintBuilder.cost(plasma ? priced.setValue(RotorHousingBlock.HAS_SPARK_PLUG, false) : priced);
		if (stacks == null)
			return null;
		stacks = new ArrayList<>(stacks);
		if (rodFitted)
			stacks.add(WearService.itemFor(Wear.Rod.byId(rod)));
		if (plasma)
			stacks.add(CEItems.PLASMA_INJECTION_SYSTEM.asStack());
		Integer gasket = dials.get(GASKET);
		if (gasket != null && gasket > 0 && state.getBlock() instanceof CylinderHeadBlock)
			stacks.add(WearService.itemFor(Wear.Gasket.byId(gasket - 1)));
		return stacks;
	}
}
