package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.blueprint.BlueprintBuilder;
import com.createengines.content.blueprint.BlueprintItem;
import com.createengines.content.blueprint.BlueprintRecorder;
import com.createengines.content.blueprint.EngineBlueprintPolicy;
import com.createengines.content.blueprint.PartPayment;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackUnpacker;
import com.createengines.content.pack.assembly.EnginePlanItem;
import com.createengines.content.pack.assembly.PackPlan;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.engine.blueprint.BlueprintCodec;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.engine.blueprint.BlueprintRules;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CELang;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The designer's buttons, on the server: pack what stands on it, load a blueprint, a plan or a packed engine onto it, record it
 * into a blueprint, and clear it ({@link DesignerAssembly} prints it). Nothing is made or lost by any of them: a blueprint's or a
 * plan's parts are paid for as a build's are, a packed engine loaded onto the designer is used up and gives its casing back, and
 * one packed from the designer costs a casing and nothing more than what stands there.
 */
public final class DesignerCommands {

	/** Most things named when something is refused. */
	private static final int MAX_LINES = 5;

	private DesignerCommands() {
	}

	/** Packs what stands on the designer at its size and empties it. */
	public static boolean pack(Player player, BenchtopDesignerBlockEntity designer) {
		DesignerBuild build = designer.build();
		List<BlockPos> blocks = build.blocks();
		if (blocks.isEmpty())
			return refuse(player, "designer.empty");
		if (build.draft())
			return refuse(player, "designer.draft.no_pack");
		PackRules.Result verdict = PackRules.check(build.level(), blocks);
		if (!verdict.accepted())
			return refuseDesign(player, verdict);
		PackSize size = designer.packSize();
		PackedDesign design;
		PackCasing casing;
		try {
			design = PackedDesign.capture(build.level(), blocks);
			casing = PackedEngine.casing(designer.getLevel(), design, size);
		} catch (IllegalArgumentException e) {
			return refuse(player, "designer.too_big");
		}
		if (casing.volume() > PackSize.MAX_CELLS)
			return refuse(player, "designer.too_big");
		PartPayment shell = new PartPayment();
		shell.add(new ItemStack(CEPackItems.casing(size)));
		if (!pays(player, designer, shell))
			return false;
		give(player, BenchtopDesigner.packedItem(design, size, casing));
		build.clear();
		designer.changed();
		return true;
	}

	/** Puts what the held stack holds onto an empty designer: a packed engine's design, or a recorded blueprint's. */
	public static boolean load(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand) {
		if (!designer.build()
			.isEmpty())
			return refuse(player, "designer.not_empty");
		ItemStack held = hand.get();
		if (held.is(CEPackBlocks.PACKED_ENGINE.asItem()))
			return loadPacked(player, designer, hand);
		if (held.getItem() instanceof EnginePlanItem)
			return loadPlan(player, designer, held);
		RecordedBlueprint recorded = held.getItem() instanceof BlueprintItem ? BlueprintItem.recorded(held) : null;
		if (recorded == null)
			return refuse(player, "designer.load_what");
		return loadBlueprint(player, designer, recorded);
	}

	private static boolean loadPacked(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand) {
		ItemStack held = hand.get();
		CompoundTag packed = held.get(CEComponents.PACKED_DESIGN.get());
		PackedDesign design = PackedEngineBlockEntity.designOf(packed, designer.getLevel()
			.registryAccess());
		if (design == null)
			return refuse(player, "designer.load_what");
		BlockPos corner = centred(design.size());
		if (corner == null)
			return refuse(player, "designer.too_big");
		designer.build()
			.load(design, corner);
		// A draft only copies the engine: it stays in the hand
		if (!player.isCreative() && !designer.build()
			.draft()) {
			ItemStack left = held.copy();
			left.shrink(1);
			hand.set(left);
			// Only the engine goes onto the designer: its casing comes back
			give(player, PackUnpacker.casing(PackPlan.size(packed)));
		}
		designer.changed();
		return true;
	}

	/** Lays a plan's design out as new, paid for as a blueprint's parts are. The plan is kept. */
	private static boolean loadPlan(Player player, BenchtopDesignerBlockEntity designer, ItemStack held) {
		CompoundTag packed = PackPlan.read(held);
		PackedDesign design = PackedEngineBlockEntity.designOf(packed, designer.getLevel()
			.registryAccess());
		if (design == null)
			return refuse(player, "designer.load_what");
		BlockPos corner = centred(design.size());
		if (corner == null)
			return refuse(player, "designer.too_big");
		if (!designer.build()
			.draft() && !pays(player, designer, PackPlan.bill(packed)))
			return false;
		designer.build()
			.load(design, corner);
		designer.changed();
		return true;
	}

	/** Where a design of this size stands in the middle of the floor, or null if it does not fit the designer. */
	private static @Nullable BlockPos centred(BlockPos size) {
		if (size.getX() > DesignerGrid.WIDTH || size.getY() > DesignerGrid.HEIGHT || size.getZ() > DesignerGrid.DEPTH)
			return null;
		return new BlockPos((DesignerGrid.WIDTH - size.getX()) / 2, 0, (DesignerGrid.DEPTH - size.getZ()) / 2);
	}

	private static boolean loadBlueprint(Player player, BenchtopDesignerBlockEntity designer, RecordedBlueprint recorded) {
		Blueprint blueprint;
		try {
			blueprint = BlueprintCodec.decode(recorded.text());
			BlueprintRules.check(blueprint, EngineBlueprintPolicy.INSTANCE);
		} catch (BlueprintException e) {
			return refuse(player, "blueprint.refused");
		}
		int lowX = 0, lowY = 0, lowZ = 0, highX = 0, highY = 0, highZ = 0;
		for (Blueprint.Part part : blueprint.parts()) {
			lowX = Math.min(lowX, part.x());
			lowY = Math.min(lowY, part.y());
			lowZ = Math.min(lowZ, part.z());
			highX = Math.max(highX, part.x());
			highY = Math.max(highY, part.y());
			highZ = Math.max(highZ, part.z());
		}
		BlockPos corner = centred(new BlockPos(highX - lowX + 1, highY - lowY + 1, highZ - lowZ + 1));
		if (corner == null)
			return refuse(player, "designer.too_big");

		PartPayment bill = new PartPayment();
		boolean free = player.isCreative() || designer.build()
			.draft();
		for (Blueprint.Part part : blueprint.parts()) {
			BlockState state = BlueprintBuilder.stateOf(part);
			if (state == null)
				return refuse(player, "blueprint.refused");
			if (!bill.add(state, part.dials()) && !free)
				return refuse(player, "blueprint.build.unbuildable", state.getBlock()
					.getName());
		}
		if (!free) {
			List<ItemStack> parts = purse(player, designer);
			List<Component> shortOf = bill.missing(parts, MAX_LINES);
			if (!shortOf.isEmpty()) {
				refuse(player, "blueprint.build.missing", recorded.name());
				list(player, shortOf);
				return false;
			}
			bill.take(parts);
			designer.setChanged();
		}

		SchematicLevel design = designer.build()
			.level();
		BlockPos origin = DesignerGrid.at(corner.offset(-lowX, -lowY, -lowZ));
		for (Blueprint.Part part : blueprint.parts())
			design.setBlock(origin.offset(part.x(), part.y(), part.z()), BlueprintBuilder.stateOf(part), 3);
		for (Blueprint.Part part : blueprint.parts())
			BlueprintBuilder.setDials(design, origin.offset(part.x(), part.y(), part.z()), part);
		DesignerMultiblocks.join(design, designer.build()
			.blocks());
		designer.changed();
		return true;
	}

	/** Records the engine on the designer into the held blueprint, as using one on a built engine does. */
	public static boolean record(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand) {
		ItemStack held = hand.get();
		if (!(held.getItem() instanceof BlueprintItem))
			return refuse(player, "designer.record_what");
		DesignerBuild build = designer.build();
		BlockPos engine = null;
		if (!build.isEmpty()) {
			PackRules.Result verdict = PackRules.check(build.level(), build.blocks());
			if (verdict.layout() != null)
				engine = verdict.layout()
					.primary();
		}
		if (engine == null)
			return refuse(player, "designer.refused.no_engine", CELang.translate("designer.this_design")
				.component());
		BlueprintRecorder.Result result = BlueprintRecorder.record(build.level(), engine, BlueprintItem.nameOf(held),
			player.getGameProfile()
				.getName());
		if (!result.ok())
			return refuse(player, "blueprint.refused");
		try {
			ItemStack stamped = held.copy();
			stamped.set(CEComponents.BLUEPRINT.get(), new RecordedBlueprint(BlueprintCodec.encode(result.blueprint()), result
				.blueprint()
				.name(), result.blueprint()
					.parts()
					.size()));
			hand.set(stamped);
		} catch (BlueprintException e) {
			return refuse(player, "blueprint.too_big");
		}
		player.displayClientMessage(CELang.translate("blueprint.recorded", result.blueprint()
			.parts()
			.size())
			.component()
			.copy()
			.withStyle(ChatFormatting.GREEN), true);
		return true;
	}

	/**
	 * Begins a draft on an empty designer, or ends one: an empty draft just stops, one with something on it has its parts
	 * bought ({@link DesignerAssembly#buy}).
	 */
	public static boolean draft(Player player, BenchtopDesignerBlockEntity designer, boolean on) {
		DesignerBuild build = designer.build();
		if (on == build.draft())
			return false;
		if (!on && !build.isEmpty())
			return DesignerAssembly.buy(player, designer);
		if (on && !build.isEmpty())
			return refuse(player, "designer.draft.not_empty");
		build.draft(on);
		return true;
	}

	/** Takes everything off the designer, parts into the stash. */
	public static boolean clear(Player player, ServerLevel world, BenchtopDesignerBlockEntity designer, Consumer<ItemStack> back) {
		DesignerBuild build = designer.build();
		if (build.isEmpty())
			return false;
		BlockPos lowest = build.blocks()
			.get(0);
		DesignerEditor.sound(player, build.level(), lowest, build.level()
			.getBlockState(lowest), false);
		for (BlockPos at : designer.highestFirst()) {
			if (build.level()
				.getBlockState(at)
				.isAir())
				continue;
			List<ItemStack> drops = DesignerLinks.breakOff(world, build.level(), at, designer.getBlockPos(), player);
			if (!player.isCreative() && !build.draft())
				drops.forEach(back);
		}
		build.clear();
		designer.changed();
		return true;
	}

	/** The designer's stash, then the player's own pockets: where everything is paid from, in that order. */
	static List<ItemStack> purse(Player player, BenchtopDesignerBlockEntity designer) {
		List<ItemStack> held = new ArrayList<>();
		for (int slot = 0; slot < designer.stash()
			.getSlots(); slot++)
			held.add(designer.stash()
				.getStackInSlot(slot));
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			held.add(player.getInventory()
				.getItem(slot));
		return held;
	}

	/** Takes {@code bill} from the purse, or says what is short and takes nothing. A creative player pays nothing. */
	static boolean pays(Player player, BenchtopDesignerBlockEntity designer, PartPayment bill) {
		if (player.isCreative())
			return true;
		List<ItemStack> held = purse(player, designer);
		List<Component> shortOf = bill.missing(held, MAX_LINES);
		if (!shortOf.isEmpty()) {
			refuse(player, "designer.missing");
			list(player, shortOf);
			return false;
		}
		bill.take(held);
		designer.setChanged();
		return true;
	}

	static void list(Player player, List<Component> lines) {
		for (Component line : lines)
			player.displayClientMessage(Component.literal("  ")
				.append(line)
				.withStyle(ChatFormatting.GRAY), false);
	}

	/** Says why what stands on the designer is not one engine. */
	static boolean refuseDesign(Player player, PackRules.Result verdict) {
		return refuse(player, "designer.refused." + verdict.reason()
			.name()
			.toLowerCase(java.util.Locale.ROOT), CELang.translate("designer.this_design")
				.component());
	}

	static boolean refuse(Player player, String key, Object... args) {
		player.displayClientMessage(CELang.translate(key, args)
			.component()
			.copy()
			.withStyle(ChatFormatting.RED), true);
		return false;
	}

	static void give(Player player, ItemStack stack) {
		if (!player.getInventory()
			.add(stack))
			player.drop(stack, false);
	}
}
