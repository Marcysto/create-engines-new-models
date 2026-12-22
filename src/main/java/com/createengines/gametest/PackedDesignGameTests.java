package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackedDesign;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): a design as a pack keeps it. Captured from blocks standing in the world,
 * saved as NBT, read back and filled into a design level, it scans as the same engine and holds every block's data; a
 * tag that is hostile or too big is refused whole.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackedDesignGameTests {

	private static final BlockPos FAR = new BlockPos(1_000_000, 64, 1_000_000);

	private static List<BlockPos> engine(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return blocks;
	}

	@GameTest(template = "empty", batch = "pack-design")
	public static void aDesignSavedAndReadBackScansAsTheSameEngineWithItsData(GameTestHelper helper) {
		List<BlockPos> blocks = engine(helper);
		EngineLayout real = EngineScanner.scan(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY));

		PackedDesign captured = PackedDesign.capture(helper.getLevel(), blocks);
		helper.assertTrue(captured.entries()
			.size() == blocks.size(), "Every block is kept: " + captured.entries()
				.size() + " of " + blocks.size());
		helper.assertTrue(captured.size()
			.getX() >= 6 && captured.size()
				.getY() >= 3, "The box is the design's own: " + captured.size());

		// Through bytes and back, as a packed block stores it
		PackedDesign read = PackedDesign.load(captured.save(), helper.getLevel()
			.registryAccess());
		SchematicLevel design = read.build(helper.getLevel(), FAR);
		BlockPos primary = FAR.offset(helper.absolutePos(TestEngine.PRIMARY)
			.subtract(lowest(blocks)));
		EngineLayout packed = EngineScanner.scan(design, primary);
		helper.assertTrue(packed != null && !packed.incomplete() && !packed.broken(), "The rebuilt design should be whole: " + packed);
		helper.assertTrue(packed.cylinders()
			.size() == real.cylinders()
				.size() && packed.segments()
					.size() == real.segments()
						.size() && packed.members()
							.size() == real.members()
								.size() && packed.ports()
									.size() == real.ports()
										.size(),
			"The same engine: " + packed.cylinders()
				.size() + " cylinders, " + packed.members()
					.size() + " members");

		BlockPos head = packed.heads()
			.get(0);
		helper.assertTrue(design.getBlockEntity(head) instanceof CylinderHeadBlockEntity heads && heads.tank()
			.getFluidAmount() == 250, "The head's fuel came with it");
		helper.assertTrue(design.getBlockEntity(primary) instanceof CrankshaftBlockEntity, "The crank is a crankshaft in the design level");
		helper.succeed();
	}

	/** The lowest corner of the blocks, which a captured design counts from. */
	private static BlockPos lowest(List<BlockPos> blocks) {
		int x = Integer.MAX_VALUE, y = Integer.MAX_VALUE, z = Integer.MAX_VALUE;
		for (BlockPos pos : blocks) {
			x = Math.min(x, pos.getX());
			y = Math.min(y, pos.getY());
			z = Math.min(z, pos.getZ());
		}
		return new BlockPos(x, y, z);
	}

	private static CompoundTag one(int[] pos, String block) {
		CompoundTag entry = new CompoundTag();
		entry.putIntArray("pos", pos);
		CompoundTag state = new CompoundTag();
		state.putString("Name", block);
		entry.put("state", state);
		return entry;
	}

	private static CompoundTag tag(int[] size, CompoundTag... entries) {
		CompoundTag tag = new CompoundTag();
		tag.putIntArray("size", size);
		ListTag list = new ListTag();
		for (CompoundTag entry : entries)
			list.add(entry);
		tag.put("blocks", list);
		return tag;
	}

	private static boolean refused(GameTestHelper helper, CompoundTag tag) {
		try {
			PackedDesign.load(tag, helper.getLevel()
				.registryAccess());
			return false;
		} catch (IllegalArgumentException expected) {
			return true;
		}
	}

	@GameTest(template = "empty", batch = "pack-design")
	public static void aHostileDesignTagIsRefusedWhole(GameTestHelper helper) {
		helper.assertTrue(!refused(helper, tag(new int[] {1, 1, 1}, one(new int[] {0, 0, 0}, "minecraft:stone"))),
			"A well formed tag reads");
		helper.assertTrue(refused(helper, tag(new int[] {1, 1, 1}, one(new int[] {0, 0, 0}, "nobody:nothing"))), "A block that is not registered");
		helper.assertTrue(refused(helper, tag(new int[] {1, 1, 1}, one(new int[] {0, 0, 0}, "Not A Name"))), "A block with a bad name");
		helper.assertTrue(refused(helper, tag(new int[] {1, 1, 1}, one(new int[] {1, 0, 0}, "minecraft:stone"))), "A block past the size");
		helper.assertTrue(refused(helper, tag(new int[] {1, 1, 1}, one(new int[] {-1, 0, 0}, "minecraft:stone"))), "A negative place");
		helper.assertTrue(refused(helper, tag(new int[] {1, 1, 1}, one(new int[] {0, 0}, "minecraft:stone"))), "A place of two numbers");
		helper.assertTrue(refused(helper, tag(new int[] {0, 1, 1})), "An empty edge");
		helper.assertTrue(refused(helper, tag(new int[] {1, 1})), "A size of two edges");
		helper.assertTrue(refused(helper, tag(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, 2})), "A size that overflows");
		helper.assertTrue(refused(helper, new CompoundTag()), "A tag with nothing in it");

		CompoundTag crowded = tag(new int[] {64, 64, 64});
		ListTag list = crowded.getList("blocks", 10);
		for (int i = 0; i <= PackedDesign.MAX_BLOCKS; i++)
			list.add(one(new int[] {i % 64, (i / 64) % 64, i / 4096}, "minecraft:stone"));
		helper.assertTrue(refused(helper, crowded), "More blocks than a design holds");

		CompoundTag heavy = tag(new int[] {1, 1, 1}, one(new int[] {0, 0, 0}, "minecraft:stone"));
		heavy.putByteArray("padding", new byte[PackedDesign.MAX_BYTES + 1]);
		helper.assertTrue(refused(helper, heavy), "Saved data over the cap");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-design")
	public static void aDesignWithNoBlocksCannotBeCaptured(GameTestHelper helper) {
		boolean refused = false;
		try {
			PackedDesign.capture(helper.getLevel(), List.of());
		} catch (IllegalArgumentException expected) {
			refused = true;
		}
		helper.assertTrue(refused, "An empty design is refused");
		helper.succeed();
	}
}
