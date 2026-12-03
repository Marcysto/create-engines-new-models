package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.pad;
import static com.createengines.client.ShowcaseRun.set;

import java.util.Locale;

import com.createengines.registry.CEItems;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;

/**
 * The 2.7 trailer's parts pad: the 2.5 pistons and rotors, the 2.4 connecting rods and the rings, each standing big above a
 * casing plinth and turning slowly, like parts in a showroom, where on depots they were too small to make out. They are the
 * game's own item display entities showing each part's own item model, made bigger; the turning is their own smoothing between
 * two angles half a second apart, so nothing is drawn by the harness.
 */
final class ShowcaseRunTurntable {

	/** The tag every display of the pad carries, so the turning and a rebuild find them. */
	private static final String TAG = "ce_turntable";
	/** How long the dais is, in blocks from the pad's corner: the last display, the Creative Service Kit, stands at 30. */
	static final int LENGTH = 31;
	/** How much bigger than an item frame's a part is drawn. */
	private static final float SCALE = 2.0f;
	/** The height of a part's middle above the pad, over a plinth one block high. */
	private static final double HEIGHT = 2.8;
	/** Ticks between two turns of the displays, and the degrees each turns in that time: a turn every ten seconds. */
	static final int TURN_TICKS = 10;
	private static final float DEGREES_A_TURN = 18;

	/** Where each part stands along the dais, by its place in the shots: pistons, rotors, rods, then the ring and the kit. */
	private record Stand(double x, Item item) {
	}

	private static Stand[] stands() {
		return new Stand[] {
			// The three pistons, the forged one between the two compression ones
			new Stand(1.0, CEItems.HIGH_COMPRESSION_PISTON.get()), new Stand(3.2, CEItems.FORGED_PISTON.get()),
			new Stand(5.4, CEItems.LOW_COMPRESSION_PISTON.get()),
			// The five rotors: high, stock and low compression, lightweight and precision
			new Stand(8.6, CEItems.HIGH_COMPRESSION_ROTOR.get()), new Stand(10.8, CEItems.ROTOR.get()),
			new Stand(13.0, CEItems.LOW_COMPRESSION_ROTOR.get()), new Stand(15.2, CEItems.LIGHTWEIGHT_ROTOR.get()),
			new Stand(17.4, CEItems.PRECISION_ROTOR.get()),
			// The three connecting rods: light, standard, heavy
			new Stand(20.6, CEItems.LIGHT_CONNECTING_ROD.get()), new Stand(22.8, CEItems.CONNECTING_ROD.get()),
			new Stand(25.0, CEItems.HEAVY_CONNECTING_ROD.get()),
			// The Piston Ring and the Creative Service Kit
			new Stand(28.2, CEItems.PISTON_RING.get()), new Stand(30.4, CEItems.CREATIVE_SERVICE_KIT.get()) };
	}

	private ShowcaseRunTurntable() {
	}

	/** Lays the dais, a plinth under each part, and the part above it. */
	static void build(ServerLevel level, BlockPos at) {
		ShowcaseRunBuild.dais(level, at, LENGTH);
		MinecraftServer server = level.getServer();
		quietly(server, "kill @e[type=minecraft:item_display,tag=" + TAG + "]");
		for (Stand stand : stands()) {
			set(level, at, (int) Math.floor(stand.x()), 1, CZ, AllBlocks.ANDESITE_CASING.getDefaultState());
			double x = at.getX() + Math.floor(stand.x()) + 0.5;
			quietly(server, String.format(Locale.ROOT,
				"summon minecraft:item_display %.2f %.2f %.2f {Tags:[\"%s\"],item:{id:\"%s\",count:1},item_display:\"fixed\","
					+ "interpolation_duration:%d,transformation:%s}",
				x, at.getY() + HEIGHT, at.getZ() + CZ + 0.5, TAG, BuiltInRegistries.ITEM.getKey(stand.item()), TURN_TICKS,
				transformation(0)));
		}
	}

	/**
	 * Turns every display on to the angle for {@code tick}, smoothed over the {@link #TURN_TICKS} until the next call: the client
	 * moves it there at an even pace, so a turn every {@code TURN_TICKS} reads as a steady spin.
	 */
	static void turn(MinecraftServer server, int tick) {
		float degrees = (tick / TURN_TICKS + 1) * DEGREES_A_TURN % 360;
		quietly(server, "execute as @e[type=minecraft:item_display,tag=" + TAG + "] run data merge entity @s "
			+ "{start_interpolation:0,interpolation_duration:" + TURN_TICKS + ",transformation:" + transformation(degrees) + "}");
	}

	/** Runs a command with no word of it in the chat or the log: the turning runs one twice a second. */
	private static void quietly(MinecraftServer server, String command) {
		server.getCommands()
			.performPrefixedCommand(server.createCommandSourceStack()
				.withSuppressedOutput(), command);
	}

	/** A display's transformation: turned {@code degrees} about the upright, at {@link #SCALE}. */
	private static String transformation(float degrees) {
		return String.format(Locale.ROOT, "{left_rotation:{angle:%.5ff,axis:[0f,1f,0f]},right_rotation:[0f,0f,0f,1f],"
			+ "translation:[0f,0f,0f],scale:[%.2ff,%.2ff,%.2ff]}", Math.toRadians(degrees), SCALE, SCALE, SCALE);
	}
}
