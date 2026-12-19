package com.createengines.forge.porttest;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Wave 4's check for the structure files, which are saved by 1.21 (data version 3955) and read by 1.20.1 as they are:
 * every Ponder scene and GameTest template the port ships reads, and every block it names is a block on the port, so
 * none comes back as air.
 */
@GameTestHolder("create_engines")
@PrefixGameTestTemplate(false)
public class StructureFilesGameTests {

	private static List<Path> files(String folder) throws Exception {
		Path root = ModList.get()
			.getModFileById("create_engines")
			.getFile()
			.findResource(folder);
		if (!Files.isDirectory(root))
			return List.of();
		try (Stream<Path> walk = Files.walk(root)) {
			return walk.filter(path -> path.toString()
				.endsWith(".nbt"))
				.sorted()
				.toList();
		}
	}

	private static void check(GameTestHelper helper, Path file, List<String> problems) throws Exception {
		CompoundTag tag;
		try (InputStream in = Files.newInputStream(file)) {
			tag = NbtIo.readCompressed(in);
		}
		String name = file.getFileName()
			.toString();
		StructureTemplate template = new StructureTemplate();
		template.load(helper.getLevel()
			.holderLookup(Registries.BLOCK), tag);
		if (template.getSize()
			.equals(net.minecraft.core.Vec3i.ZERO))
			problems.add(name + " reads as an empty structure");
		ListTag palette = tag.contains("palette", Tag.TAG_LIST) ? tag.getList("palette", Tag.TAG_COMPOUND)
			: tag.getList("palettes", Tag.TAG_LIST)
				.getList(0);
		for (int i = 0; i < palette.size(); i++) {
			String block = palette.getCompound(i)
				.getString("Name");
			ResourceLocation id = ResourceLocation.tryParse(block);
			boolean known = id != null && (ForgeRegistries.BLOCKS.containsKey(id) || id.equals(ForgeRegistries.BLOCKS.getKey(Blocks.AIR)));
			if (!known)
				problems.add(name + " names " + block + ", not a block on the port");
		}
	}

	@GameTest(template = "port_empty")
	public static void everyStructureFileReadsWithKnownBlocks(GameTestHelper helper) throws Exception {
		List<String> problems = new ArrayList<>();
		int ponder = 0;
		int templates = 0;
		for (Path file : files("assets/create_engines/ponder")) {
			ponder++;
			check(helper, file, problems);
		}
		for (Path file : files("data/create_engines/structures")) {
			templates++;
			check(helper, file, problems);
		}
		if (ponder == 0 || templates == 0)
			problems.add("found " + ponder + " Ponder scenes and " + templates + " templates; both should ship");
		if (!problems.isEmpty())
			helper.fail(String.join("; ", problems));
		helper.succeed();
	}
}
