package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.createengines.CreateEngines;
import com.createengines.gametest.TutorialScript.Step;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The tutorial video's steps still work: every one is played in order by a player, as the video plays it, and the world is
 * checked after each. A change to the mod that breaks how a part is placed, fitted or run fails here, so the tutorial is not
 * left teaching something that no longer happens. In its own batch so that the default batch's groups are not moved.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TutorialGameTests {

	/**
	 * A real player and not a FakePlayer: Create treats every click a FakePlayer makes on a block with a value panel as a
	 * click on the panel, where a person's only counts on the panel itself. It borrows a FakePlayer's connection, which sends
	 * nothing anywhere.
	 */
	private static ServerPlayer player(GameTestHelper helper) {
		var level = helper.getLevel();
		var profile = new GameProfile(UUID.nameUUIDFromBytes("ce_tutorial".getBytes()), "CETutorial");
		var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
		player.connection = FakePlayerFactory.get(level, profile).connection;
		player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
		return player;
	}

	/** The list the video shows of what to gather: blocks that are taken down and put back are not asked for twice. */
	@GameTest(template = "empty", batch = "tutorial")
	public static void theTutorialsPartsListCountsWhatAPlayerNeeds(GameTestHelper helper) {
		TutorialParts.Lists lists = TutorialParts.count();
		expect(helper, lists.engine(), CEBlocks.CRANKSHAFT.asStack(), 2);
		expect(helper, lists.engine(), CEBlocks.CAMSHAFT.asStack(), 2);
		expect(helper, lists.engine(), AllBlocks.COGWHEEL.asStack(), 2);
		expect(helper, lists.engine(), AllBlocks.HAND_CRANK.asStack(), 2);
		expect(helper, lists.engine(), CEBlocks.EXHAUST_OUTLET.asStack(), 1);
		expect(helper, lists.engine(), AllItems.GOGGLES.asStack(), 1);
		expect(helper, lists.engine(), new ItemStack(CEFluids.DIESEL.getBucket()
			.orElseThrow()), TutorialScript.TANK_BUCKETS);
		// The exhaust comes off the head before the turbo's goes on, but the old intake is still there when the new one does
		expect(helper, lists.upgrades(), CEBlocks.EXHAUST_OUTLET.asStack(), 0);
		expect(helper, lists.upgrades(), CEBlocks.AIR_INTAKE.asStack(), 1);
		expect(helper, lists.upgrades(), CEBlocks.INTAKE_MANIFOLD.asStack(), 2);
		expect(helper, lists.upgrades(), CEBlocks.TURBOCHARGER.asStack(), 1);
		expect(helper, lists.upgrades(), CEBlocks.MAF_SENSOR.asStack(), 1);
		helper.succeed();
	}

	private static void expect(GameTestHelper helper, List<TutorialParts.Part> parts, ItemStack item, int count) {
		int listed = parts.stream()
			.filter(part -> part.item() == item.getItem())
			.mapToInt(TutorialParts.Part::count)
			.sum();
		helper.assertTrue(listed == count, "the parts list asks for " + listed + " of " + item.getItem() + ", not " + count);
	}

	@GameTest(template = "empty_large", timeoutTicks = 6000, batch = "tutorial")
	public static void everyStepOfTheTutorialDoesWhatItSaysAndTheEngineRuns(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(12, 1, 8));
		var player = player(helper);
		TutorialScript.prepare(level, origin);
		TutorialScript.Hands hands = TutorialScript.serverHands(level, player, origin);
		List<Step> steps = TutorialSteps.all();
		List<String> wrong = new ArrayList<>();
		// {which step, ticks into it}
		int[] at = { 0, 0 };
		EveryTick.run(helper, () -> {
			if (at[0] >= steps.size())
				return;
			Step step = steps.get(at[0]);
			TutorialScript.tick(player, origin, step, at[1], hands);
			if (at[1] == 0 && TutorialScript.moveTicks(step) > TutorialScript.firstActionTick(step))
				wrong.add(step.name() + ": the video's eyes are still moving when the step first does something");
			// A block is broken with whatever is held; every other step holds its own item, or nothing
			if (at[1] == 0 && step.kind() != TutorialScript.Kind.BREAK && player.getMainHandItem()
				.getItem() != step.item()
					.get()
					.getItem())
				wrong.add(step.name() + ": the hotbar's slot holds " + player.getMainHandItem() + ", not the step's item");
			// What the crosshair is on when the step is first seen: the viewer must be able to see the thing pointed at
			if (at[1] == 0 && (step.kind() != TutorialScript.Kind.LOOK || step.goggles())) {
				if (step.goggles() && !(level.getBlockEntity(origin.offset(step.pos())) instanceof IHaveGoggleInformation))
					wrong.add(step.name() + ": goggles show nothing on what the player looks at");
				Vec3 eye = step.eye()
					.add(Vec3.atLowerCornerOf(origin));
				Vec3 beyond = step.aim()
					.add(Vec3.atLowerCornerOf(origin))
					.subtract(eye);
				BlockHitResult seen = level.clip(new ClipContext(eye, eye.add(beyond.scale(1.15)), ClipContext.Block.OUTLINE,
					ClipContext.Fluid.NONE, player));
				if (seen.getType() == HitResult.Type.MISS || !seen.getBlockPos()
					.equals(origin.offset(step.pos())))
					wrong.add(step.name() + ": the crosshair is on " + (seen.getType() == HitResult.Type.MISS ? "nothing"
						: seen.getBlockPos()
							.subtract(origin)
							.toShortString())
						+ ", not on " + step.pos()
							.toShortString());
				if (beyond.length() > 5.0)
					wrong.add(step.name() + ": " + beyond.length() + " blocks is out of a player's reach");
			}
			if (++at[1] < step.ticks())
				return;
			if (step.check() != null) {
				String problem = step.check()
					.check(level, origin);
				if (problem != null)
					wrong.add(step.name() + ": " + problem);
			}
			at[0]++;
			at[1] = 0;
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(at[0] >= steps.size(), "still on step " + at[0] + " of " + steps.size());
			if (!wrong.isEmpty())
				CreateEngines.LOGGER.error("Tutorial steps that went wrong:\n{}", String.join("\n", wrong));
			helper.assertTrue(wrong.isEmpty(), wrong.size() + " tutorial steps went wrong: " + String.join(" | ", wrong));
		});
	}
}
