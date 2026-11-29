package com.createengines.gametest;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.filesystem.WritableMount;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * The only GameTest class that names ComputerCraft's types, so the tests load without it. It writes a startup program into
 * a new computer's own folder, turns the computer on between an engine's blocks, and judges what the program wrote down.
 */
final class CompatComputer {

	/** An id no other computer of the run has. */
	private static final int ID = 7301;

	/**
	 * Waits for the engine to run, then writes one line for each thing it could read. The computer faces north: the
	 * crankshaft is behind it, the transmission in front, the battery to one side and the sump on top.
	 */
	private static final String PROGRAM = """
		local seen = {}
		for _ = 1, 600 do
		  local engine = peripheral.find("create_engines_engine")
		  local view = engine and engine.getEngine()
		  if view and view.status == "running" then seen.engine = true break end
		  sleep(0.5)
		end
		for _, name in ipairs(peripheral.getNames()) do
		  local methods = {}
		  for _, method in ipairs(peripheral.getMethods(name)) do methods[method] = true end
		  if methods.getEnergy and peripheral.call(name, "getEnergy") > 0 then seen.battery = true end
		  if methods.tanks then
		    for _, tank in pairs(peripheral.call(name, "tanks")) do
		      if tank.amount and tank.amount > 0 then seen.sump = true end
		    end
		  end
		  if name == "front" then
		    for method in pairs(methods) do
		      if method:lower():find("gear") then seen.transmission = true end
		    end
		  end
		end
		local file = fs.open("seen.txt", "w")
		for key in pairs(seen) do file.writeLine(key) end
		file.writeLine("done")
		file.close()
		""";

	private CompatComputer() {
	}

	static void run(GameTestHelper helper) {
		var server = helper.getLevel()
			.getServer();
		WritableMount disk = ComputerCraftAPI.createSaveDirMount(server, "computer/" + ID, 1_000_000);
		write(disk);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos computer = TestEngine.PRIMARY.north();
		BlockPos battery = computer.west();
		BlockPos sump = computer.above();
		BlockPos transmission = computer.north();
		helper.setBlock(battery, CEBlocks.BATTERY.getDefaultState());
		helper.setBlock(sump, CEBlocks.SUMP.getDefaultState());
		helper.setBlock(transmission, CEBlocks.TRANSMISSION.getDefaultState());
		((BatteryBlockEntity) helper.getBlockEntity(battery)).charge(100);
		((SumpBlockEntity) helper.getBlockEntity(sump)).tank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 500), FluidAction.EXECUTE);
		helper.setBlock(computer, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("computercraft:computer_normal")));
		BlockEntity entity = helper.getBlockEntity(computer);
		CompoundTag tag = new CompoundTag();
		tag.putInt("ComputerId", ID);
		tag.putBoolean("On", true);
		entity.loadWithComponents(tag, helper.getLevel()
			.registryAccess());
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		boolean[] judged = new boolean[1];
		EveryTick.run(helper, () -> {
			if (judged[0] || helper.getTick() % 20 != 0)
				return;
			String seen = read(disk);
			if (seen == null || !seen.contains("done"))
				return;
			judged[0] = true;
			Map<String, String> results = new LinkedHashMap<>();
			results.put("computercraft.engine", seen.contains("engine") ? null
				: "a computer's program never reads the running engine");
			results.put("computercraft.battery", seen.contains("battery") ? null
				: "a computer cannot read a battery's charge");
			results.put("computercraft.sump", seen.contains("sump") ? null : "a computer cannot read an oil sump's tanks");
			results.put("computercraft.transmission", seen.contains("transmission") ? null
				: "a computer cannot read a transmission's gear: it offers no method for it");
			CompatChecks.settleAll(helper, results);
		});
	}

	private static void write(WritableMount disk) {
		try (var channel = disk.openFile("startup.lua",
			Set.of(StandardOpenOption.WRITE, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {
			channel.write(ByteBuffer.wrap(PROGRAM.getBytes(StandardCharsets.UTF_8)));
			if (disk.exists("seen.txt"))
				disk.delete("seen.txt");
		} catch (IOException e) {
			throw new IllegalStateException("the computer's program could not be written", e);
		}
	}

	/** What the program wrote, or null while it has not. */
	private static String read(WritableMount disk) {
		try {
			if (!disk.exists("seen.txt"))
				return null;
			try (var channel = disk.openForRead("seen.txt")) {
				ByteBuffer bytes = ByteBuffer.allocate((int) disk.getSize("seen.txt"));
				while (bytes.hasRemaining() && channel.read(bytes) >= 0) {
				}
				return new String(bytes.array(), StandardCharsets.UTF_8);
			}
		} catch (IOException e) {
			return null;
		}
	}
}
