package com.createengines.gametest;

import java.util.AbstractSet;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;

import com.mojang.authlib.GameProfile;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

/**
 * A player whose connection ends in the test, so the server builds and sends it real packets, as it does for anyone
 * watching: a GameTest server has no players, so no other test pays for what the engine sends. What it receives about
 * blocks inside {@code area} is counted: block entity data with the size of each packet in the play protocol,
 * uncompressed, and the blocks it is told have changed. Those are counted as blocks, not packets, because how many share
 * a packet depends on where in a chunk section a test happens to be placed.
 * <p>
 * Whoever makes one calls {@link #tick} every tick, since nothing else ticks this connection, and {@link #leave} at the end.
 * A test with one runs in a batch of its own, so it never sits beside another test's blocks.
 */
final class WatchingPlayer {

	/** Packets and their bytes. */
	record Traffic(long packets, long bytes) {
		static final Traffic NONE = new Traffic(0, 0);

		Traffic plus(Traffic other) {
			return new Traffic(packets + other.packets, bytes + other.bytes);
		}
	}

	/** Every channel, so NeoForge lets every payload through as if this player had negotiated them all. */
	private static final Set<ResourceLocation> EVERY_CHANNEL = new AbstractSet<>() {
		@Override
		public boolean contains(Object o) {
			return true;
		}

		@Override
		public boolean add(ResourceLocation id) {
			return true;
		}

		@Override
		public Iterator<ResourceLocation> iterator() {
			return Collections.emptyIterator();
		}

		@Override
		public int size() {
			return 0;
		}
	};

	private final ServerPlayer player;
	private final EmbeddedChannel channel;
	private final ProtocolInfo<ClientGamePacketListener> play;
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
		CommonListenerCookie cookie = new CommonListenerCookie(profile, 0, ClientInformation.createDefault(), false,
			ConnectionType.NEOFORGE);
		player = new ServerPlayer(server, level, profile, cookie.clientInformation()) {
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
		channel.attr(ChannelAttributes.ADHOC_CHANNELS)
			.set(EVERY_CHANNEL);
		ChannelAttributes.setConnectionType(connection, ConnectionType.NEOFORGE);
		server.getPlayerList()
			.placeNewPlayer(connection, player, cookie);
		player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		level.getChunkSource()
			.move(player);
		play = GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(level.registryAccess(), ConnectionType.NEOFORGE));
	}

	/** Takes the chunks waiting to be sent, and counts what has arrived since the last tick. */
	void tick() {
		player.connection.chunkSender.onChunkBatchReceivedByClient(64);
		player.connection.chunkSender.sendNextChunks(player);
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

	@SuppressWarnings({"unchecked", "rawtypes"})
	private void count(String key, Packet<?> packet) {
		ByteBuf buffer = Unpooled.buffer();
		try {
			((ProtocolInfo) play).codec()
				.encode(buffer, packet);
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
