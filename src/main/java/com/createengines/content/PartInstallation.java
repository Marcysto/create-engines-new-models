package com.createengines.content;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.rotor.RotorMake;
import com.createengines.registry.CEItems;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Engine parts that are smaller than a block (pistons, connecting rods, injectors) are installed into their housing
 * block by right-clicking, removed by sneak-right-clicking with an empty hand, and dropped when the housing breaks.
 * Each installed part is a block state property, so installing one changes the block and the engine rescans.
 * <p>
 * A slot can also take a precision version of its part. That fills the same property and sets a second one beside it,
 * so everything that asks only whether a piston or an injector is fitted needn't care which it is. A slot for a piston or
 * a rotor also takes high and low compression versions, which a third property tells apart. A rotor's slot takes a
 * lightweight and a precision one too, told apart by one more.
 */
public final class PartInstallation {

	/**
	 * @param property  set while any part is fitted in this slot
	 * @param item      the ordinary part
	 * @param grade     set as well as {@code property} while the precision part is fitted, or null if there is none
	 * @param gradeItem the precision part
	 */
	public record Slot(BooleanProperty property, ItemEntry<Item> item, @Nullable BooleanProperty grade,
					   @Nullable ItemEntry<Item> gradeItem, @Nullable BooleanProperty requires, @Nullable String needs,
					   @Nullable Compressions compressions, @Nullable Makes makes) {

		public Slot(BooleanProperty property, ItemEntry<Item> item) {
			this(property, item, null, null, null, null, null, null);
		}

		public Slot(BooleanProperty property, ItemEntry<Item> item, @Nullable BooleanProperty grade,
					@Nullable ItemEntry<Item> gradeItem) {
			this(property, item, grade, gradeItem, null, null, null, null);
		}

		/** A part that only fits where {@code requires} is already fitted (an injector assist on a head with an injector). */
		public Slot(BooleanProperty property, ItemEntry<Item> item, BooleanProperty requires) {
			this(property, item, null, null, requires, "needs_injector", null, null);
		}

		/** The same, saying {@code needs} (a lang key under {@code create_engines.part.}) when the part it sits on is missing. */
		public Slot(BooleanProperty property, ItemEntry<Item> item, BooleanProperty requires, String needs) {
			this(property, item, null, null, requires, needs, null, null);
		}

		/** This slot, also taking a high and a low compression version of its part; they count as the precision grade, if there is one. */
		public Slot withCompressions(EnumProperty<PartCompression> which, ItemEntry<Item> high, ItemEntry<Item> low) {
			return new Slot(property, item, grade, gradeItem, requires, needs, new Compressions(which, high, low), makes);
		}

		/** This slot, also taking a lightweight and a precision version of its rotor. */
		public Slot withMakes(EnumProperty<RotorMake> which, ItemEntry<Item> lightweight, ItemEntry<Item> precision) {
			return new Slot(property, item, grade, gradeItem, requires, needs, compressions,
				new Makes(which, lightweight, precision));
		}

		/** The item that comes out of this slot as it stands in {@code state}. */
		public ItemStack fitted(BlockState state) {
			if (compressions != null && state.getValue(compressions.property()) != PartCompression.STANDARD)
				return compressions.item(state.getValue(compressions.property()))
					.asStack();
			if (makes != null && state.getValue(makes.property()) != RotorMake.STANDARD)
				return makes.item(state.getValue(makes.property()))
					.asStack();
			return grade != null && state.getValue(grade) ? gradeItem.asStack() : item.asStack();
		}

		/** {@code state} with this slot empty. */
		public BlockState emptied(BlockState state) {
			BlockState next = state.setValue(property, false);
			if (grade != null)
				next = next.setValue(grade, false);
			if (makes != null)
				next = next.setValue(makes.property(), RotorMake.STANDARD);
			return compressions == null ? next : next.setValue(compressions.property(), PartCompression.STANDARD);
		}

		/** {@code state} with the part {@code stack} is fitted in this slot, or null if the stack is no part of it. */
		@Nullable BlockState filledWith(BlockState state, ItemStack stack) {
			if (item.isIn(stack))
				return state.setValue(property, true);
			if (gradeItem != null && gradeItem.isIn(stack))
				return state.setValue(property, true)
					.setValue(grade, true);
			if (makes != null)
				for (RotorMake make : new RotorMake[] {RotorMake.LIGHTWEIGHT, RotorMake.PRECISION})
					if (makes.item(make)
						.isIn(stack))
						return state.setValue(property, true)
							.setValue(makes.property(), make);
			if (compressions == null)
				return null;
			for (PartCompression compression : new PartCompression[] {PartCompression.HIGH, PartCompression.LOW})
				if (compressions.item(compression)
					.isIn(stack)) {
					BlockState next = state.setValue(property, true)
						.setValue(compressions.property(), compression);
					return grade == null ? next : next.setValue(grade, true);
				}
			return null;
		}
	}

	/** The high and low compression versions of a slot's part, and the property that says which is in. */
	public record Compressions(EnumProperty<PartCompression> property, ItemEntry<Item> high, ItemEntry<Item> low) {
		ItemEntry<Item> item(PartCompression compression) {
			return compression == PartCompression.HIGH ? high : low;
		}
	}

	/** The lightweight and precision versions of a rotor slot's part, and the property that says which is in. */
	public record Makes(EnumProperty<RotorMake> property, ItemEntry<Item> lightweight, ItemEntry<Item> precision) {
		ItemEntry<Item> item(RotorMake make) {
			return make == RotorMake.LIGHTWEIGHT ? lightweight : precision;
		}
	}

	private PartInstallation() {
	}

	/** Whether {@code stack} is an Ignition Coil held to a Plasma Injection System, which takes none; says so if it is. */
	public static boolean refusesCoil(ItemStack stack, Level level, Player player, boolean plasma) {
		if (!plasma || !CEItems.IGNITION_COIL.isIn(stack))
			return false;
		if (!level.isClientSide)
			player.displayClientMessage(Component.translatable("create_engines.part.no_coil_on_plasma"), true);
		return true;
	}

	public static ItemInteractionResult tryInstall(ItemStack stack, BlockState state, Level level, BlockPos pos,
												   Player player, Slot... slots) {
		for (Slot slot : slots) {
			if (state.getValue(slot.property()))
				continue;
			if (slot.requires() != null && !state.getValue(slot.requires()) && slot.item().isIn(stack)) {
				// Say why it will not go in, instead of leaving the click to do nothing
				if (!level.isClientSide)
					player.displayClientMessage(Component.translatable("create_engines.part." + slot.needs()), true);
				return ItemInteractionResult.sidedSuccess(level.isClientSide);
			}
			BlockState next = slot.filledWith(state, stack);
			if (next == null)
				continue;
			if (!level.isClientSide) {
				level.setBlockAndUpdate(pos, next);
				if (!player.isCreative())
					stack.shrink(1);
				level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.6f, 1.4f);
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/** Removes the last installed part in {@code slots} (the order they are listed is install order). */
	public static boolean tryRemove(BlockState state, Level level, BlockPos pos, Player player, Slot... slots) {
		return tryRemove(state, level, pos, player, Dresser.NONE, slots);
	}

	/** Gives a part that has come out of a block anything it carries with it: the wear it had, for a part that wears. */
	@FunctionalInterface
	public interface Dresser {
		Dresser NONE = (slot, part) -> part;

		ItemStack dress(Slot slot, ItemStack part);
	}

	/** As above, with {@code dresser} giving the part that comes out its wear (and the one that drops when the block breaks). */
	public static boolean tryRemove(BlockState state, Level level, BlockPos pos, Player player, Dresser dresser, Slot... slots) {
		if (!player.isShiftKeyDown())
			return false;
		for (int i = slots.length - 1; i >= 0; i--) {
			Slot slot = slots[i];
			if (!state.getValue(slot.property()))
				continue;
			if (!level.isClientSide) {
				ItemStack part = dresser.dress(slot, slot.fitted(state));
				level.setBlockAndUpdate(pos, slot.emptied(state));
				if (!player.isCreative())
					player.getInventory()
						.placeItemBackInInventory(part);
				level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.BLOCKS, 0.6f, 1.4f);
			}
			return true;
		}
		return false;
	}

	/**
	 * What a schematic cannon must be given to build {@code state}: the housing block and every part fitted in it. A
	 * fitted part is only a block state flag, which Create would otherwise price at nothing, so a schematic of a finished
	 * engine would come with its pistons, rods, injectors, plugs and rotors for free.
	 */
	public static ItemRequirement requirement(BlockState state, Slot... slots) {
		ItemRequirement needed = NewPartRequirement.block(state);
		for (Slot slot : slots)
			if (state.getValue(slot.property()))
				needed = needed.union(NewPartRequirement.of(slot.fitted(state)));
		return needed;
	}

	public static void dropParts(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved, Slot... slots) {
		dropParts(state, level, pos, newState, moved, Dresser.NONE, slots);
	}

	/** As above, with the parts that drop carrying the wear {@code dresser} gives them. */
	public static void dropParts(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved, Dresser dresser,
		Slot... slots) {
		// A moved block (a contraption, a moving structure) takes its parts with it: dropping them too would copy them
		if (level.isClientSide || moved || state.is(newState.getBlock()))
			return;
		for (Slot slot : slots)
			if (state.getValue(slot.property()))
				Block.popResource(level, pos, dresser.dress(slot, slot.fitted(state)));
	}
}
