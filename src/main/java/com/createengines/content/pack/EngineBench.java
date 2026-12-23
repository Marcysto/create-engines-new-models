package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.blueprint.BlueprintBuilder;
import com.createengines.content.blueprint.EngineBlueprintPolicy;
import com.createengines.content.blueprint.PartPayment;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.engine.blueprint.BlueprintCodec;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.engine.blueprint.BlueprintRules;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CELang;
import com.createengines.registry.CEPackBlocks;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the engine bench does with a blueprint (benchtop designer, docs/ROADMAP-3.0.md, stage 1: a blueprint stands in for the
 * editor until stage 2): it lays the blueprint's blocks out in a design level, asks {@link PackRules} whether they are one engine
 * and nothing else, takes the parts from the player and hands back a Packed Engine item holding the design at a size.
 * <p>
 * Packing is only ever done here, on the server, and only for a design the real scanner accepts. Nothing is taken from the player
 * unless the pack is made, and a creative player pays nothing. The blueprint holds only the engine's parts, so a pack made from
 * one starts with no fuel in it.
 */
public final class EngineBench {

	/** How an attempt ended. */
	public enum Status {
		PACKED,
		/** The blueprint is damaged or broke the server's rules. */
		BAD_BLUEPRINT,
		/** The design is more than the pack takes (blocks or saved data). */
		TOO_BIG,
		/** The design is not one engine and nothing else: {@link Result#reason()} says why and {@link Result#lines()} marks the blocks. */
		REFUSED,
		/** A block that has no item to pay for it. */
		UNBUILDABLE,
		/** The player does not carry every part; {@link Result#lines()} lists what is short. */
		MISSING
	}

	/**
	 * @param status how it ended
	 * @param packed the Packed Engine item, empty unless {@link Status#PACKED}
	 * @param reason why the design was refused, {@link PackRules.Reason#NONE} otherwise
	 * @param lines  the first few things that stopped it, ready to show: blueprint positions or "3 x Cylinder"
	 */
	public record Result(Status status, ItemStack packed, PackRules.Reason reason, List<Component> lines) {

		static Result of(Status status) {
			return new Result(status, ItemStack.EMPTY, PackRules.Reason.NONE, List.of());
		}
	}

	/** Most things listed when a pack is refused. */
	public static final int MAX_LINES = 5;

	private EngineBench() {
	}

	/** Packs {@code recorded} at {@code size} for {@code player}, taking the parts it costs unless they are creative. */
	public static Result pack(Player player, Level level, RecordedBlueprint recorded, PackSize size) {
		Blueprint blueprint;
		try {
			blueprint = BlueprintCodec.decode(recorded.text());
			BlueprintRules.check(blueprint, EngineBlueprintPolicy.INSTANCE);
		} catch (BlueprintException e) {
			return Result.of(Status.BAD_BLUEPRINT);
		}

		// The design level is a SchematicLevel far from anything, as a running pack's is: final states first, then each block's dials
		SchematicLevel design = new SchematicLevel(PackedEngine.CORNER, level);
		List<BlockPos> blocks = new ArrayList<>();
		for (Blueprint.Part part : blueprint.parts()) {
			BlockState state = BlueprintBuilder.stateOf(part);
			if (state == null)
				return Result.of(Status.BAD_BLUEPRINT);
			BlockPos at = PackedEngine.CORNER.offset(part.x(), part.y(), part.z());
			design.setBlock(at, state, 3);
			blocks.add(at);
		}
		for (Blueprint.Part part : blueprint.parts())
			BlueprintBuilder.setDials(design, PackedEngine.CORNER.offset(part.x(), part.y(), part.z()), part);

		PackRules.Result verdict = PackRules.check(design, blocks);
		if (!verdict.accepted()) {
			List<Component> marked = new ArrayList<>();
			for (BlockPos offender : verdict.offenders()) {
				if (marked.size() >= MAX_LINES)
					break;
				BlockPos in = offender.subtract(PackedEngine.CORNER);
				marked.add(Component.literal(in.toShortString() + " ")
					.append(design.getBlockState(offender)
						.getBlock()
						.getName()));
			}
			return new Result(Status.REFUSED, ItemStack.EMPTY, verdict.reason(), marked);
		}

		PackedDesign captured;
		try {
			captured = PackedDesign.capture(design, blocks);
		} catch (IllegalArgumentException e) {
			return Result.of(Status.TOO_BIG);
		}

		boolean free = player.isCreative();
		PartPayment bill = new PartPayment();
		for (Blueprint.Part part : blueprint.parts()) {
			BlockState state = BlueprintBuilder.stateOf(part);
			if (!bill.add(state, part.dials()) && !free)
				return new Result(Status.UNBUILDABLE, ItemStack.EMPTY, PackRules.Reason.NONE, List.of(state.getBlock()
					.getName()));
		}
		if (!free) {
			List<Component> shortOf = bill.missing(player, MAX_LINES);
			if (!shortOf.isEmpty())
				return new Result(Status.MISSING, ItemStack.EMPTY, PackRules.Reason.NONE, shortOf);
			bill.take(player);
		}
		return new Result(Status.PACKED, packedItem(captured, size), PackRules.Reason.NONE, List.of());
	}

	/** The Packed Engine item holding {@code design} at {@code size}, as a broken pack drops it. */
	public static ItemStack packedItem(PackedDesign design, PackSize size) {
		ItemStack stack = new ItemStack(CEPackBlocks.PACKED_ENGINE.asItem());
		stack.set(CEComponents.PACKED_DESIGN.get(), PackedEngineBlockEntity.packedTag(design, size));
		return stack;
	}

	/** Tells the player how it went. A pack that was made goes into their inventory (or drops at their feet). */
	public static void report(Player player, Result result, String name, PackSize size) {
		switch (result.status()) {
			case PACKED -> {
				if (!player.getInventory()
					.add(result.packed()))
					player.drop(result.packed(), false);
				tell(player, CELang.translate("bench.packed", name, sizeName(size))
					.component(), ChatFormatting.GREEN, true);
			}
			case BAD_BLUEPRINT -> tell(player, CELang.translate("blueprint.refused")
				.component(), ChatFormatting.RED, true);
			case TOO_BIG -> tell(player, CELang.translate("bench.too_big")
				.component(), ChatFormatting.RED, true);
			case REFUSED -> {
				tell(player, CELang.translate("bench.refused." + result.reason()
					.name()
					.toLowerCase(java.util.Locale.ROOT), name)
					.component(), ChatFormatting.RED, true);
				list(player, result);
			}
			case UNBUILDABLE -> tell(player, CELang.translate("blueprint.build.unbuildable", result.lines()
				.get(0))
				.component(), ChatFormatting.RED, true);
			case MISSING -> {
				tell(player, CELang.translate("blueprint.build.missing", name)
					.component(), ChatFormatting.RED, true);
				list(player, result);
			}
		}
	}

	/** "1/2", "1/4" or "1/8". */
	public static String sizeName(PackSize size) {
		return "1/" + size.divisor();
	}

	private static void list(Player player, Result result) {
		for (Component line : result.lines())
			tell(player, Component.literal("  ")
				.append(line), ChatFormatting.GRAY, false);
	}

	private static void tell(Player player, Component message, ChatFormatting colour, boolean overlay) {
		player.displayClientMessage(message.copy()
			.withStyle(colour), overlay);
	}
}
