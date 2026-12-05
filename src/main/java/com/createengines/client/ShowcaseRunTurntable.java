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
	/** The rotors' own tag: they spin face on (see {@link #turn}). */
	private static final String FACE_TAG = "ce_turntable_face";
	/**
	 * Where the dais starts and ends, in blocks from the pad's corner: inside the courtyard's walls (x -10 and 24), which the
	 * first layout ran through, so the rods, the ring and the kit stood in the east wall.
	 */
	static final int FIRST = -8;
	static final int LAST = 21;
	/** How much bigger than an item frame's a part is drawn: a piston stands a block and a half tall. */
	private static final float SCALE = 3.0f;
	/** A rotor is flatter and smaller than a piston, so it is drawn bigger still. */
	private static final float ROTOR_SCALE = 3.8f;
	/** The height of a part's middle above the pad, over a plinth one block high. */
	private static final double HEIGHT = 3.0;
	/** Ticks between two turns of the displays, and the degrees each turns in that time: a turn every ten seconds. */
	static final int TURN_TICKS = 10;
	private static final float DEGREES_A_TURN = 18;

	/**
	 * Where each part stands along the dais (blocks from the pad's corner), by its place in the shots: pistons, rotors, rods,
	 * then the ring and the kit. A rotor stands {@code face} on: upright and spinning about its own axis, which points north and
	 * south, where the cameras stand, as a rotor lying flat and turning about the upright was mostly seen edge on.
	 */
	private record Stand(int x, Item item, boolean face) {
	}

	private static Stand[] stands() {
		return new Stand[] {
			// The three pistons, the forged one between the two compression ones
			new Stand(-7, CEItems.HIGH_COMPRESSION_PISTON.get(), false), new Stand(-5, CEItems.FORGED_PISTON.get(), false),
			new Stand(-3, CEItems.LOW_COMPRESSION_PISTON.get(), false),
			// The five rotors: high, stock and low compression, lightweight and precision
			new Stand(0, CEItems.HIGH_COMPRESSION_ROTOR.get(), true), new Stand(2, CEItems.ROTOR.get(), true),
			new Stand(4, CEItems.LOW_COMPRESSION_ROTOR.get(), true), new Stand(6, CEItems.LIGHTWEIGHT_ROTOR.get(), true),
			new Stand(8, CEItems.PRECISION_ROTOR.get(), true),
			// The three connecting rods: light, standard, heavy
			new Stand(11, CEItems.LIGHT_CONNECTING_ROD.get(), false), new Stand(13, CEItems.CONNECTING_ROD.get(), false),
			new Stand(15, CEItems.HEAVY_CONNECTING_ROD.get(), false),
			// The Piston Ring and the Creative Service Kit
			new Stand(18, CEItems.PISTON_RING.get(), false), new Stand(20, CEItems.CREATIVE_SERVICE_KIT.get(), false) };
	}

	private ShowcaseRunTurntable() {
	}

	/** Lays the dais, a plinth under each part, and the part above it. */
	static void build(ServerLevel level, BlockPos at) {
		ShowcaseRunBuild.dais(level, at.offset(FIRST, 0, 0), LAST - FIRST);
		MinecraftServer server = level.getServer();
		quietly(server, "kill @e[type=minecraft:item_display,tag=" + TAG + "]");
		for (Stand stand : stands()) {
			set(level, at, stand.x(), 1, CZ, AllBlocks.ANDESITE_CASING.getDefaultState());
			quietly(server, String.format(Locale.ROOT,
				"summon minecraft:item_display %.2f %.2f %.2f {Tags:[\"%s\"%s],item:{id:\"%s\",count:1},item_display:\"fixed\","
					+ "interpolation_duration:%d,transformation:%s}",
				at.getX() + stand.x() + 0.5, at.getY() + HEIGHT, at.getZ() + CZ + 0.5, TAG, stand.face() ? ",\"" + FACE_TAG + "\"" : "",
				BuiltInRegistries.ITEM.getKey(stand.item()), TURN_TICKS, transformation(0, stand.face())));
		}
	}

	/** Called every client tick of a trailer run: turns the displays every {@link #TURN_TICKS}. */
	static void tick(int ticksInWorld) {
		if (ShowcaseRun.TRAILER && ticksInWorld % TURN_TICKS == 0)
			ShowcaseRun.server(server -> turn(server, ticksInWorld));
	}

	/**
	 * Turns every display on to the angle for {@code tick}, smoothed over the {@link #TURN_TICKS} until the next call: the client
	 * moves it there at an even pace, so a turn every {@code TURN_TICKS} reads as a steady spin.
	 */
	static void turn(MinecraftServer server, int tick) {
		float degrees = (tick / TURN_TICKS + 1) * DEGREES_A_TURN % 360;
		for (boolean face : new boolean[] { false, true })
			quietly(server, "execute as @e[type=minecraft:item_display,tag=" + (face ? FACE_TAG : TAG) + (face ? "" : ",tag=!" + FACE_TAG)
				+ "] run data merge entity @s {start_interpolation:0,interpolation_duration:" + TURN_TICKS + ",transformation:"
				+ transformation(degrees, face) + "}");
	}

	/** Runs a command with no word of it in the chat or the log: the turning runs one twice a second. */
	private static void quietly(MinecraftServer server, String command) {
		server.getCommands()
			.performPrefixedCommand(server.createCommandSourceStack()
				.withSuppressedOutput(), command);
	}

	/**
	 * A display's transformation. A part turns {@code degrees} about the upright. A rotor ({@code face}) is first stood up (its
	 * item model lies flat, as a rotor lies in its housing) and then spins {@code degrees} about the north-south line.
	 */
	private static String transformation(float degrees, boolean face) {
		double half = Math.toRadians(degrees) / 2;
		float scale = face ? ROTOR_SCALE : SCALE;
		// Quaternions as [x, y, z, w]: the spin is left of the scale, the standing up right of it, so the model is stood up first
		String spin = face ? String.format(Locale.ROOT, "[0f,0f,%.5ff,%.5ff]", Math.sin(half), Math.cos(half))
			: String.format(Locale.ROOT, "[0f,%.5ff,0f,%.5ff]", Math.sin(half), Math.cos(half));
		String stand = face ? String.format(Locale.ROOT, "[%.5ff,0f,0f,%.5ff]", Math.sin(Math.PI / 4), Math.cos(Math.PI / 4))
			: "[0f,0f,0f,1f]";
		return String.format(Locale.ROOT, "{left_rotation:%s,right_rotation:%s,translation:[0f,0f,0f],scale:[%.2ff,%.2ff,%.2ff]}",
			spin, stand, scale, scale, scale);
	}
}
