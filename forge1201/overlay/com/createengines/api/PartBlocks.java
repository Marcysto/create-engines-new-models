package com.createengines.api;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.flywheel.DataFlywheelBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEDataMaps;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Hand-ported: how an addon adds a cylinder, a head or a flywheel of its own. Forge 47 has no event to add a block to a block
 * entity type, so the type's set is replaced at common setup. Keep the rest in step with the main build's file.
 */
public final class PartBlocks {

	/** {@code BlockEntityType.validBlocks}, by its SRG name. */
	private static final String VALID_BLOCKS = "f_58915_";

	private PartBlocks() {
	}

	/** A new cylinder block with the behaviour of this mod's own cylinders. */
	public static Block cylinder(BlockBehaviour.Properties properties) {
		return new CylinderBlock(properties);
	}

	/** A new cylinder head block with the behaviour of this mod's own heads. */
	public static Block cylinderHead(BlockBehaviour.Properties properties) {
		return new CylinderHeadBlock(properties);
	}

	/** A new flywheel block on the engine's crank line, its masses from the {@code flywheel} data map. */
	public static Block flywheel(BlockBehaviour.Properties properties) {
		return new DataFlywheelBlock(properties);
	}

	/**
	 * Tells this mod that a block made by {@link #cylinder}, {@link #cylinderHead} or {@link #flywheel} exists, so its block entity works. Call
	 * it once per block while your mod is being constructed, with your mod's event bus.
	 */
	public static void register(IEventBus modBus, Supplier<? extends Block> block) {
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			Block part = block.get();
			if (part instanceof CylinderBlock)
				add(CEBlockEntities.CYLINDER.get(), part);
			else if (part instanceof CylinderHeadBlock)
				add(CEBlockEntities.CYLINDER_HEAD.get(), part);
			else if (part instanceof DataFlywheelBlock)
				add(CEBlockEntities.DATA_FLYWHEEL.get(), part);
			else
				throw new IllegalArgumentException(part
					+ " was not made by PartBlocks.cylinder, PartBlocks.cylinderHead or PartBlocks.flywheel");
		}));
	}

	private static void add(BlockEntityType<?> type, Block block) {
		Set<Block> blocks = ObfuscationReflectionHelper.getPrivateValue(BlockEntityType.class, type, VALID_BLOCKS);
		Set<Block> more = new HashSet<>(blocks);
		more.add(block);
		ObfuscationReflectionHelper.setPrivateValue(BlockEntityType.class, type, more, VALID_BLOCKS);
	}

	/** The part effect file a block names in the {@code part_effect} data map, or empty if it names none (all of this mod's do). */
	public static Optional<ResourceLocation> partEffect(Block block) {
		String effect = CEDataMaps.partEffect(block);
		return effect == null ? Optional.empty() : Optional.of(new ResourceLocation(effect));
	}
}
