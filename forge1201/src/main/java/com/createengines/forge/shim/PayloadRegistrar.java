package com.createengines.forge.shim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Payloads on one {@link SimpleChannel}. The channel's message class is a wrapper holding any payload, and the payload's id
 * goes first on the wire, so the order payloads are registered in does not matter. As the main build registers them as
 * optional, a side without the mod is accepted.
 */
public final class PayloadRegistrar {

	/** Who a payload came from: the player on the server, null on the client. */
	public record Context(Player player) {
	}

	private record Entry<T extends CustomPacketPayload>(StreamCodec<RegistryFriendlyByteBuf, T> codec,
		BiConsumer<T, Context> handler, boolean toServer) {

		@SuppressWarnings("unchecked")
		void encode(RegistryFriendlyByteBuf buf, CustomPacketPayload payload) {
			codec.encode(buf, (T) payload);
		}

		@SuppressWarnings("unchecked")
		void handle(CustomPacketPayload payload, Context context) {
			handler.accept((T) payload, context);
		}
	}

	private record Message(CustomPacketPayload payload) {
	}

	private static final Map<ResourceLocation, Entry<?>> ENTRIES = new HashMap<>();
	private static SimpleChannel channel;

	private final String version;

	PayloadRegistrar(String version) {
		this.version = version;
	}

	public PayloadRegistrar optional() {
		return this;
	}

	public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type,
		StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Context> handler) {
		add(type, codec, handler, false);
	}

	public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type,
		StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Context> handler) {
		add(type, codec, handler, true);
	}

	private <T extends CustomPacketPayload> void add(CustomPacketPayload.Type<T> type,
		StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, Context> handler, boolean toServer) {
		channel(type.id()
			.getNamespace());
		ENTRIES.put(type.id(), new Entry<>(codec, handler, toServer));
	}

	private void channel(String namespace) {
		if (channel != null)
			return;
		channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(namespace, "main"), () -> version,
			NetworkRegistry.acceptMissingOr(version), NetworkRegistry.acceptMissingOr(version));
		channel.messageBuilder(Message.class, 0)
			.encoder(PayloadRegistrar::encode)
			.decoder(PayloadRegistrar::decode)
			.consumerMainThread((message, supplier) -> {
				Entry<?> entry = ENTRIES.get(message.payload()
					.type()
					.id());
				boolean onServer = supplier.get()
					.getDirection() == NetworkDirection.PLAY_TO_SERVER;
				// A payload that arrives from the wrong side is dropped
				if (entry.toServer() == onServer)
					entry.handle(message.payload(), new Context(supplier.get()
						.getSender()));
			})
			.add();
	}

	private static void encode(Message message, FriendlyByteBuf buf) {
		ResourceLocation id = message.payload()
			.type()
			.id();
		buf.writeResourceLocation(id);
		ENTRIES.get(id)
			.encode(new RegistryFriendlyByteBuf(buf), message.payload());
	}

	private static Message decode(FriendlyByteBuf buf) {
		ResourceLocation id = buf.readResourceLocation();
		Entry<?> entry = ENTRIES.get(id);
		if (entry == null)
			throw new IllegalArgumentException("Unknown payload " + id);
		return new Message(entry.codec()
			.decode(new RegistryFriendlyByteBuf(buf)));
	}

	static SimpleChannel channel() {
		return channel;
	}

	static Object message(CustomPacketPayload payload) {
		return new Message(payload);
	}

	/** What has been registered, for tests. */
	public static List<ResourceLocation> registered() {
		return new ArrayList<>(ENTRIES.keySet());
	}

	/** Whether a registered payload goes to the server (true) or to a client (false), for tests. */
	public static boolean toServer(ResourceLocation id) {
		return ENTRIES.get(id)
			.toServer();
	}

	/** Whether the channel was made, for tests. */
	public static boolean hasChannel() {
		return channel != null;
	}

	/**
	 * A payload written and read back by the channel's own encoder and decoder, for tests. Bytes left unread are an error,
	 * as they would put the next payload out of step.
	 */
	public static CustomPacketPayload roundTrip(CustomPacketPayload payload) {
		FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
		try {
			encode(new Message(payload), buf);
			Message back = decode(buf);
			if (buf.isReadable())
				throw new IllegalStateException(buf.readableBytes() + " bytes left unread after " + payload.type()
					.id());
			return back.payload();
		} finally {
			buf.release();
		}
	}
}
