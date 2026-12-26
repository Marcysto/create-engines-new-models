package com.createengines.client;

import java.util.List;
import java.util.Objects;

import com.createengines.content.pack.PackUnpackPlan;
import com.createengines.content.pack.PackView;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.PackedPartBlockEntity;
import com.createengines.registry.CELang;
import com.simibubi.create.AllItems;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * With a wrench in hand and a Packed Engine under the crosshair, outlines where sneak and wrench would set the engine down, with
 * whatever is in the way in red, and says so once each time that changes. Client only.
 */
public final class PackUnpackPreview {

	private static final int CLEAR = 0x9EDE73;
	private static final int BLOCKED = 0xFF7171;
	/** Most cells in the way that are outlined at once. */
	private static final int MOST = 64;
	private static final String BOX = "create_engines.unpack";

	/** What the player was last told, so the line is not sent again each tick over whatever else is said. */
	private static String told;

	private PackUnpackPreview() {
	}

	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		PackedEngineBlockEntity pack = aimedAt(minecraft);
		PackView look = pack == null ? null : pack.view();
		if (look == null || pack.casing() == null) {
			told = null;
			return;
		}
		PackedDesign design = look.seen();
		PackUnpackPlan plan = PackUnpackPlan.of(pack.casing(), pack.getBlockPos(), design.size(), minecraft.player.getLookAngle());
		List<BlockPos> taken = plan.inTheWay(minecraft.player, minecraft.level, pack, design, MOST);

		BlockPos corner = plan.corner();
		BlockPos past = corner.offset(plan.size());
		int colour = taken.isEmpty() ? CLEAR : BLOCKED;
		Outliner.getInstance()
			.showAABB(BOX, new AABB(corner.getX(), corner.getY(), corner.getZ(), past.getX(), past.getY(), past.getZ()))
			.colored(colour)
			.lineWidth(1 / 16f);
		for (int i = 0; i < taken.size(); i++)
			Outliner.getInstance()
				.showAABB(BOX + i, new AABB(taken.get(i)).inflate(1 / 64d))
				.colored(BLOCKED)
				.lineWidth(1 / 32f);

		String now = pack.getBlockPos() + " " + corner + " " + taken.size();
		if (Objects.equals(now, told))
			return;
		told = now;
		BlockPos size = plan.size();
		minecraft.player.displayClientMessage(CELang
			.translate(taken.isEmpty() ? "pack.preview.clear" : "pack.preview.blocked", size.getX(), size.getY(), size.getZ())
			.component()
			.copy()
			.withStyle(taken.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.RED), true);
	}

	/** The pack the player looks at with a wrench in either hand, any cell of its casing counting; null otherwise. */
	private static PackedEngineBlockEntity aimedAt(Minecraft minecraft) {
		if (minecraft.player == null || minecraft.level == null || minecraft.screen != null || minecraft.options.hideGui)
			return null;
		if (!AllItems.WRENCH.isIn(minecraft.player.getItemInHand(InteractionHand.MAIN_HAND))
			&& !AllItems.WRENCH.isIn(minecraft.player.getItemInHand(InteractionHand.OFF_HAND)))
			return null;
		if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
			return null;
		BlockEntity entity = minecraft.level.getBlockEntity(hit.getBlockPos());
		if (entity instanceof PackedPartBlockEntity part && part.pack() != null)
			entity = minecraft.level.getBlockEntity(part.pack());
		return entity instanceof PackedEngineBlockEntity pack ? pack : null;
	}
}
