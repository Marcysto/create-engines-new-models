package com.createengines.content.pack.designer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.createengines.CreateEngines;
import com.createengines.content.pack.BenchtopDesignerBlock;
import com.createengines.content.pack.PackSize;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * What the Benchtop Designer's screen asks of the server: one edit of the build or one button. The server trusts none of it: it acts
 * only for a player who has that designer's screen open and can still reach it, on cells inside the designer, with the stack it knows is
 * on the player's cursor, and never more than a few times a tick.
 *
 * @param container the menu the ask is for
 * @param kind      what is asked: an edit's {@link DesignerEditor.Op} ordinal, or one of the buttons after them
 * @param argument  the size for {@link #SIZE}
 */
public record DesignerAction(int container, int kind, int argument, BlockPos cell, int face, float x, float y, float z, float yaw,
	float pitch, BlockPos to) implements CustomPacketPayload {

	public static final int SIZE = 4;
	public static final int PACK = 5;
	public static final int LOAD = 6;
	public static final int RECORD = 7;
	public static final int CLEAR = 8;
	public static final int PRINT = 9;
	/** More of the block in {@link #cell} into the hand. */
	public static final int PICK = 10;
	public static final int UNDO = 11;
	public static final int REDO = 12;
	/** The dial {@link #face} of the block in {@link #cell} moved by {@link #argument} steps. */
	public static final int DIAL = 13;
	/** The use of the held stack aimed at {@link #cell}, repeated along a straight row as far as {@link #to}. */
	public static final int ROW = 14;
	/** Try the build out, {@link #x} the throttle and {@link #y} the load, or with {@link #argument} 0 stop. Sent again while it runs. */
	public static final int TRY = 15;
	/** Begin a draft, or with {@link #argument} 0 end it, buying what stands on it. */
	public static final int DRAFT = 16;
	/** Build a draft with the item whose registry number is {@link #argument}, or with -1 with nothing. */
	public static final int HOLD = 17;

	/** Most asks of one player answered in a tick: more than any hand makes, and no more work than a tick bears. */
	static final int PER_TICK = 4;

	public static final Type<DesignerAction> TYPE = new Type<>(CreateEngines.asResource("designer_action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DesignerAction> CODEC = StreamCodec.of(DesignerAction::write, DesignerAction::read);

	/** The tick each player last asked in, and how often; one per server, since packets are handled on the server thread. */
	private static final Map<UUID, long[]> ASKED = new WeakHashMap<>();

	public static DesignerAction edit(int container, DesignerEditor.Op op, DesignerEditor.Aim aim) {
		return edit(container, op, aim, 0);
	}

	/** An edit with the held block turned {@code turns} ways on; see {@link DesignerEditor#apply}. */
	public static DesignerAction edit(int container, DesignerEditor.Op op, DesignerEditor.Aim aim, int turns) {
		return aimed(container, op.ordinal(), turns, aim, BlockPos.ZERO);
	}

	/** The click {@code aim} with the held block turned {@code turns} ways on, repeated from its cell along to {@code to}. */
	public static DesignerAction row(int container, DesignerEditor.Aim aim, BlockPos to, int turns) {
		return aimed(container, ROW, turns, aim, to);
	}

	public static DesignerAction tryOut(int container, boolean on, float throttle, float load) {
		return new DesignerAction(container, TRY, on ? 1 : 0, BlockPos.ZERO, 0, throttle, load, 0, 0, 0, BlockPos.ZERO);
	}

	public static DesignerAction hold(int container, @Nullable Item item) {
		return button(container, HOLD, item == null ? -1 : BuiltInRegistries.ITEM.getId(item));
	}

	private static DesignerAction aimed(int container, int kind, int argument, DesignerEditor.Aim aim, BlockPos to) {
		return new DesignerAction(container, kind, argument, aim.cell(), aim.face()
			.get3DDataValue(), (float) aim.within().x, (float) aim.within().y, (float) aim.within().z, aim.yaw(), aim.pitch(), to);
	}

	public static DesignerAction button(int container, int kind, int argument) {
		return new DesignerAction(container, kind, argument, BlockPos.ZERO, 0, 0, 0, 0, 0, 0, BlockPos.ZERO);
	}

	public static DesignerAction pick(int container, BlockPos cell) {
		return new DesignerAction(container, PICK, 0, cell, 0, 0, 0, 0, 0, 0, BlockPos.ZERO);
	}

	public static DesignerAction dial(int container, BlockPos cell, int which, int steps) {
		return new DesignerAction(container, DIAL, steps, cell, which, 0, 0, 0, 0, 0, BlockPos.ZERO);
	}

	private static void write(RegistryFriendlyByteBuf buffer, DesignerAction action) {
		buffer.writeVarInt(action.container);
		buffer.writeVarInt(action.kind);
		buffer.writeVarInt(action.argument);
		buffer.writeBlockPos(action.cell);
		buffer.writeVarInt(action.face);
		buffer.writeFloat(action.x);
		buffer.writeFloat(action.y);
		buffer.writeFloat(action.z);
		buffer.writeFloat(action.yaw);
		buffer.writeFloat(action.pitch);
		buffer.writeBlockPos(action.to);
	}

	private static DesignerAction read(RegistryFriendlyByteBuf buffer) {
		return new DesignerAction(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBlockPos(), buffer.readVarInt(),
			buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readBlockPos());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void register(PayloadRegistrar registrar) {
		registrar.playToServer(TYPE, CODEC, (payload, context) -> payload.apply(context.player()));
		DesignerTrialState.register(registrar);
	}

	/** Does what is asked for {@code player}, if they may ask it. Returns whether anything may have changed. */
	public boolean apply(Player player) {
		if (!(player.containerMenu instanceof BenchtopDesignerMenu menu) || menu.containerId != container || !menu.stillValid(player)
			|| !(player.level() instanceof ServerLevel world) || !allow(player, world.getServer()
				.getTickCount()))
			return false;
		BenchtopDesignerBlockEntity designer = menu.designer();
		if (kind == HOLD) {
			Item item = argument < 0 ? null : BuiltInRegistries.ITEM.byId(argument);
			if (item == null || DraftPalette.offers(item))
				menu.draft()
					.choose(item);
			return false;
		}
		// No step to take back either, and none before it can be: they are of the other kind of build
		if (kind == DRAFT) {
			boolean drafted = DesignerCommands.draft(player, designer, argument != 0);
			if (drafted) {
				designer.history()
					.forget();
				designer.changed();
			}
			menu.broadcastChanges();
			return drafted;
		}
		// Trying the build out changes nothing, so it is no step to take back
		if (kind == TRY) {
			if (!(player instanceof ServerPlayer asking) || !within(x) || !within(y))
				return false;
			designer.tryOut(asking, container, argument != 0, x, y);
			return false;
		}
		DesignerEditor.Hand hand = handOf(player, menu);
		Consumer<ItemStack> back = drop -> give(player, designer, drop);
		boolean changed = switch (kind) {
			case UNDO -> designer.history()
				.undo(player, designer, hand);
			case REDO -> designer.history()
				.redo(player, designer, hand);
			default -> designer.history()
				.keep(player, designer, hand, () -> act(player, world, menu, hand, back));
		};
		// Whether there is anything to take back or do again is part of what the screen is sent
		if (changed)
			designer.sendData();
		menu.broadcastChanges();
		return changed;
	}

	private boolean act(Player player, ServerLevel world, BenchtopDesignerMenu menu, DesignerEditor.Hand hand, Consumer<ItemStack> back) {
		BenchtopDesignerBlockEntity designer = menu.designer();
		switch (kind) {
			case SIZE -> {
				if (argument < 0 || argument >= PackSize.values().length)
					return false;
				BlockState state = designer.getBlockState();
				world.setBlock(designer.getBlockPos(), state.setValue(BenchtopDesignerBlock.SIZE, argument), Block.UPDATE_ALL);
				designer.changed();
				return true;
			}
			case PACK -> {
				return DesignerCommands.pack(player, designer);
			}
			case LOAD -> {
				return DesignerCommands.load(player, designer, hand);
			}
			case RECORD -> {
				return DesignerCommands.record(player, designer, hand);
			}
			case CLEAR -> {
				return DesignerCommands.clear(player, world, designer, back);
			}
			case PRINT -> {
				return DesignerAssembly.print(player, designer);
			}
			case PICK -> {
				return DesignerPick.pick(player, designer, cell, hand);
			}
			case DIAL -> {
				if (!DesignerGrid.holds(cell) || !DesignerDials.move(designer.build()
					.level(), DesignerGrid.at(cell), face, argument))
					return false;
				designer.changed();
				return true;
			}
			default -> {
				boolean row = kind == ROW;
				if (!row && (kind < 0 || kind >= DesignerEditor.Op.values().length) || face < 0 || face >= Direction.values().length
					|| !within(x) || !within(y) || !within(z) || !Float.isFinite(yaw) || !Float.isFinite(pitch))
					return false;
				DesignerEditor.Aim aim = new DesignerEditor.Aim(cell, Direction.from3DDataValue(face), new Vec3(x, y, z), yaw, pitch);
				boolean changed;
				if (designer.build()
					.draft()) {
					// The player's own stacks stay out of a draft: see DesignerDraft
					DesignerDraft draft = menu.draft();
					changed = edit(draft.standFor(player, world), world, designer, aim, draft.hand(), drop -> {
					});
					draft.settle();
				} else
					changed = edit(player, world, designer, aim, hand, back);
				if (changed)
					designer.changed();
				return changed;
			}
		}
	}

	private boolean edit(Player editor, ServerLevel world, BenchtopDesignerBlockEntity designer, DesignerEditor.Aim aim,
		DesignerEditor.Hand hand, Consumer<ItemStack> back) {
		return kind == ROW
			? DesignerStroke.draw(editor, world, designer.getBlockPos(), designer.build(), aim, to, argument, hand, back)
			: DesignerEditor.apply(editor, world, designer.getBlockPos(), designer.build(), DesignerEditor.Op.values()[kind], aim, argument,
				hand, back);
	}

	private static boolean within(float share) {
		return share >= 0 && share <= 1;
	}

	private static boolean allow(Player player, long now) {
		long[] asked = ASKED.computeIfAbsent(player.getUUID(), id -> new long[] {now, 0});
		if (asked[0] != now) {
			asked[0] = now;
			asked[1] = 0;
		}
		return ++asked[1] <= PER_TICK;
	}

	private static DesignerEditor.Hand handOf(Player player, BenchtopDesignerMenu menu) {
		return new DesignerEditor.Hand() {
			@Override
			public ItemStack get() {
				return menu.getCarried();
			}

			@Override
			public void set(ItemStack stack) {
				menu.setCarried(stack);
			}

			@Override
			public List<ItemStack> pockets() {
				return DesignerCommands.purse(player, menu.designer());
			}
		};
	}

	/** What comes off the designer goes to its stash, then to the player, then to the floor at their feet. */
	static void give(Player player, BenchtopDesignerBlockEntity designer, ItemStack drop) {
		ItemStack left = drop;
		for (int slot = 0; slot < designer.stash()
			.getSlots() && !left.isEmpty(); slot++)
			left = designer.stash()
				.insertItem(slot, left, false);
		if (!left.isEmpty() && !player.getInventory()
			.add(left))
			player.drop(left, false);
	}
}
