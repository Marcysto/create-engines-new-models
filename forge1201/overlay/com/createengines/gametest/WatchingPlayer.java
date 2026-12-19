package com.createengines.gametest;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;

import com.mojang.authlib.GameProfile;

import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The main build's WatchingPlayer for 1.20.1: a player whose connection ends in the test, so the server builds and sends
 * it real packets. 1.20.1 sends chunks as the player moves (there is no chunk batch to acknowledge) and writes a play
 * packet as its id and body, which is what is counted here, uncompressed, as on the main build.
 */
final class WatchingPlayer {

	/** Packets and their bytes. */
	record Traffic(long packets, long bytes) {
		static final Traffic NONE = new Traffic(0, 0);

		Traffic plus(Traffic other) {
			return new Traffic(packets + other.packets, bytes + other.bytes);
		}
	}

	private final ServerPlayer player;
	private final EmbeddedChannel channel;
	private final BoundingBox area;
	/** Block entity data by the type's id. */
	private final Map<String, Traffic> traffic = new TreeMap<>();
	/** Changed blocks told of, by the block's id. */
	private final Map<String, Long> changed = new TreeMap<>();
	boolean counting;

	WatchingPlayer(ServerLevel level, BlockPos at, BoundingBox area) {
		this.area = area;
		MinecraftServer server = level.getServer();
		GameProfile profile = new GameProfile(UUID.randomUUID(), "watcher");
		player = new ServerPlayer(server, level, profile) {
			@Override
			public boolean isSpectator() {
				return false;
			}

			@Override
			public boolean isCreative() {
				return true;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		channel = new EmbeddedChannel(connection);
		server.getPlayerList()
			.placeNewPlayer(connection, player);
		player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		level.getChunkSource()
			.move(player);
	}

	/** Counts what has arrived since the last tick. */
	void tick() {
		Object message;
		while ((message = channel.readOutbound()) != null)
			if (message instanceof Packet<?> packet)
				take(packet);
	}

	private void take(Packet<?> packet) {
		if (packet instanceof BundlePacket<?> bundle) {
			for (Packet<?> sub : bundle.subPackets())
				take(sub);
			return;
		}
		if (!counting)
			return;
		if (packet instanceof ClientboundBlockEntityDataPacket be) {
			if (area.isInside(be.getPos()))
				count(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType())
					.toString(), packet);
		} else if (packet instanceof ClientboundBlockUpdatePacket block) {
			changed(block.getPos(), block.getBlockState());
		} else if (packet instanceof ClientboundSectionBlocksUpdatePacket section) {
			section.runUpdates(this::changed);
		}
	}

	private void changed(BlockPos pos, BlockState state) {
		if (area.isInside(pos))
			changed.merge(BuiltInRegistries.BLOCK.getKey(state.getBlock())
				.toString(), 1L, Long::sum);
	}

	private void count(String key, Packet<?> packet) {
		FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
		try {
			buffer.writeVarInt(ConnectionProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, packet));
			packet.write(buffer);
			traffic.merge(key, new Traffic(1, buffer.readableBytes()), Traffic::plus);
		} finally {
			buffer.release();
		}
	}

	/** The block entity data counted, sorted into the groups {@code group} names for each block entity type's id. */
	Map<String, Traffic> traffic(Function<String, String> group) {
		Map<String, Traffic> grouped = new TreeMap<>();
		traffic.forEach((type, sum) -> grouped.merge(group.apply(type), sum, Traffic::plus));
		return grouped;
	}

	/** How many changed blocks of {@code namespace} have been told of. */
	long blocksChanged(String namespace) {
		return changed.entrySet()
			.stream()
			.filter(e -> e.getKey()
				.startsWith(namespace + ":"))
			.mapToLong(Map.Entry::getValue)
			.sum();
	}

	void leave() {
		player.getServer()
			.getPlayerList()
			.remove(player);
	}
}
