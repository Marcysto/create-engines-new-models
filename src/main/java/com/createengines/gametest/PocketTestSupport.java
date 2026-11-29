package com.createengines.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.joml.Quaterniond;
import org.joml.Vector3d;

import com.mojang.authlib.GameProfile;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * Create: Pocket Sized, its Pym library and Sable as {@link PocketCompatGameTests} uses them, kept apart so that class loads
 * without any of them. Pocketing and placing go the way a player does it: a sneaking right-click with a pocket case on the
 * structure, then a sneaking use of the filled case on a block. Only resizing calls Pym, by name, so nothing is compiled
 * against the mod.
 */
final class PocketTestSupport {

	/** A moving structure: its id, and the corners of what its plot holds. */
	record Plot(UUID id, BlockPos min, BlockPos max) {
	}

	private PocketTestSupport() {
	}

	/** A creative player that keeps what it is told: a mock player drops the message saying why a case did nothing. */
	static final class Pocketer extends Player {

		final List<String> told = new ArrayList<>();

		Pocketer(ServerLevel level) {
			super(level, BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "test-pocketer"));
		}

		@Override
		public boolean isSpectator() {
			return false;
		}

		@Override
		public boolean isCreative() {
			return true;
		}

		@Override
		public void displayClientMessage(Component message, boolean actionBar) {
			told.add(message.getString());
		}
	}

	/** The structure holding a plot position, with the plot's corners as they are now. */
	static Plot at(ServerLevel level, BlockPos inPlot) {
		return plot((ServerSubLevel) Sable.HELPER.getContaining(level, inPlot));
	}

	private static Plot plot(ServerSubLevel sub) {
		BoundingBox3ic box = sub.getPlot()
			.getBoundingBox();
		return new Plot(sub.getUniqueId(), new BlockPos(box.minX(), box.minY(), box.minZ()),
			new BlockPos(box.maxX(), box.maxY(), box.maxZ()));
	}

	static boolean exists(ServerLevel level, UUID id) {
		SubLevel sub = container(level).getSubLevel(id);
		return sub != null && !sub.isRemoved();
	}

	private static ServerSubLevelContainer container(ServerLevel level) {
		return SubLevelContainer.getContainer(level);
	}

	private static Set<UUID> ids(ServerLevel level) {
		Set<UUID> ids = new HashSet<>();
		for (SubLevel sub : container(level).getAllSubLevels())
			if (!sub.isRemoved())
				ids.add(sub.getUniqueId());
		return ids;
	}

	/** Right-clicks the structure, sneaking, with a creative pocket case (it takes any size), and hands back what is held. */
	static ItemStack pocket(Player player, BlockPos inPlot) {
		Item creative = BuiltInRegistries.ITEM.get(ResourceLocation.parse("pocket:creative_pocket_case"));
		if (creative == Items.AIR)
			throw new IllegalStateException("Pocket Sized has no creative pocket case");
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(creative));
		CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, inPlot,
			new BlockHitResult(Vec3.atCenterOf(inPlot), Direction.UP, inPlot, false));
		return player.getMainHandItem();
	}

	/**
	 * Uses a filled case, sneaking, on top of {@code ground}, which may be in another dimension.
	 *
	 * @return the structure that appeared, or null if the mod placed none
	 */
	static Plot place(ServerLevel level, Player player, ItemStack filled, BlockPos ground) {
		Set<UUID> before = ids(level);
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, filled);
		BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(ground.above()), Direction.UP, ground, false);
		InteractionResult result = filled.getItem()
			.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, filled, hit) {
			});
		if (!result.consumesAction())
			return null;
		for (SubLevel sub : container(level).getAllSubLevels())
			if (!sub.isRemoved() && !before.contains(sub.getUniqueId()))
				return plot((ServerSubLevel) sub);
		return null;
	}

	static void remove(ServerLevel level, UUID id) {
		SubLevel sub = container(level).getSubLevel(id);
		if (sub != null && !sub.isRemoved())
			container(level).removeSubLevel(sub, SubLevelRemovalReason.REMOVED);
	}

	/** Resizes a structure at once, as Pym's own command does. */
	static void resize(ServerLevel level, UUID id, double scale) {
		ServerSubLevel sub = (ServerSubLevel) container(level).getSubLevel(id);
		try {
			Object resizing = call(Class.forName("com.misterblusky9.pym.api.Pym"), null, "resize");
			Object request = resizing.getClass()
				.getMethod("request", ServerSubLevel.class)
				.invoke(resizing, sub);
			request.getClass()
				.getMethod("scaleTo", double.class)
				.invoke(request, scale);
			call(request.getClass(), request, "immediate");
			Object result = call(request.getClass(), request, "submit");
			if (!(boolean) call(result.getClass(), result, "accepted"))
				throw new IllegalStateException("Pym refused a scale of " + scale);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Pym's resize API is not the one these tests were written for", e);
		}
	}

	/**
	 * Keeps a structure still where it first finds it. A structure shrunk to 1/32 and left to gravity can pass through the
	 * ground, and once it is far enough below the world Pocket Sized calls it mounted and will not pick it up.
	 */
	static final class Pin {

		private UUID id;
		private final Vector3d at = new Vector3d();
		private final Quaterniond facing = new Quaterniond();

		void hold(ServerLevel level, UUID structure) {
			ServerSubLevel sub = (ServerSubLevel) container(level).getSubLevel(structure);
			if (sub == null || sub.isRemoved())
				return;
			if (!structure.equals(id)) {
				id = structure;
				at.set(sub.logicalPose()
					.position());
				facing.set(sub.logicalPose()
					.orientation());
			}
			RigidBodyHandle body = RigidBodyHandle.of(sub);
			body.teleport(at, facing);
			// Or it gathers the speed it would have fallen at, a tick at a time
			body.addLinearAndAngularVelocity(body.getLinearVelocity(new Vector3d())
				.negate(), body.getAngularVelocity(new Vector3d())
					.negate());
		}
	}

	/** What Pym says of a structure's size, for the message when the mod will not pick it up. */
	static String sizeState(ServerLevel level, UUID id) {
		SubLevel sub = container(level).getSubLevel(id);
		try {
			Object query = call(Class.forName("com.misterblusky9.pym.api.Pym"), null, "scale");
			StringBuilder state = new StringBuilder();
			for (String method : new String[] {"of", "settled", "isSettled"})
				state.append(method)
					.append(' ')
					.append(query.getClass()
						.getMethod(method, SubLevel.class)
						.invoke(query, sub))
					.append(", ");
			return state.append("removed ")
				.append(sub == null || sub.isRemoved())
				.append(", at height ")
				.append(sub == null ? "unknown" : String.valueOf(sub.logicalPose()
					.position()
					.y()))
				.toString();
		} catch (ReflectiveOperationException e) {
			return "unknown (" + e + ")";
		}
	}

	/** The structure's scale as Pym reports it. */
	static double scale(ServerLevel level, UUID id) {
		try {
			Object query = call(Class.forName("com.misterblusky9.pym.api.Pym"), null, "scale");
			return (double) query.getClass()
				.getMethod("of", SubLevel.class)
				.invoke(query, container(level).getSubLevel(id));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Pym's scale API is not the one these tests were written for", e);
		}
	}

	private static Object call(Class<?> type, Object target, String method) throws ReflectiveOperationException {
		return type.getMethod(method)
			.invoke(target);
	}
}
