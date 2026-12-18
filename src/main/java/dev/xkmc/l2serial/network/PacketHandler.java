// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.network;

import dev.xkmc.l2serial.serialization.codec.CodecAdaptor;
import dev.xkmc.l2serial.util.Wrappers;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

@SuppressWarnings("unused")
public class PacketHandler {

	public static final Logger LOGGER = LogManager.getLogger();

	public enum NetDir {
		PLAY_TO_CLIENT,
		PLAY_TO_SERVER;

		public <T extends SimplePacketBase> void register(PacketConfiguration<T> p) {
			switch (this) {
				case PLAY_TO_CLIENT -> {
					PayloadTypeRegistry.playS2C().register(p.id, p.wrapCodec());
					if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
						ClientNetworkSetup.registerReceiver(p.id);
					}
				}
				case PLAY_TO_SERVER -> {
					PayloadTypeRegistry.playC2S().register(p.id, p.wrapCodec());
					ServerPlayNetworking.registerGlobalReceiver(p.id, (payload, context) ->
							payload.packet().handle(new ServerPayloadContext(context)));
				}
			}
		}

	}

	private record ServerPayloadContext(ServerPlayNetworking.Context ctx) implements PayloadContext {

		@Override
		public Player player() {
			return ctx.player();
		}

		@Override
		public void enqueueWork(Runnable runnable) {
			ctx.server().execute(runnable);
		}

	}

	/**
	 * Tracks the currently running server so packets can be sent to all players,
	 * mirroring NeoForge's PacketDistributor behaviour.
	 */
	private static class CurrentServer {

		private static @Nullable MinecraftServer server;

		static {
			ServerLifecycleEvents.SERVER_STARTING.register(s -> server = s);
			ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
		}

		static void init() {
			// force class loading so the lifecycle listeners are registered
		}

	}

	public final String modid;
	public final int ver;
	public final String verStr;

	private final Function<PacketHandler, PacketConfiguration<?>>[] values;
	private final Map<Class<?>, PacketConfiguration<?>> map = new LinkedHashMap<>();

	/**
	 * On Fabric, payload types and receivers are registered immediately:
	 * PacketHandler instances must be created during mod initialization.
	 */
	@SafeVarargs
	public PacketHandler(String id, int version, Function<PacketHandler, PacketConfiguration<?>>... values) {
		modid = id;
		ver = version;
		verStr = String.valueOf(ver);
		this.values = values;
		CurrentServer.init();
		for (var packet : values) {
			var config = packet.apply(this);
			config.register();
			map.put(config.cls, config);
		}
	}

	private ResourceLocation of(Class<?> cls) {
		String name = cls.getSimpleName();
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < name.length(); i++) {
			char ch = name.charAt(i);
			if (ch >= 'a' && ch <= 'z' || ch >= '0' && ch <= '9') {
				builder.append(ch);
			} else if (ch >= 'A' && ch <= 'Z') {
				builder.append((char) (ch - 'A' + 'a'));
			}
		}
		return ResourceLocation.fromNamespaceAndPath(this.modid, builder.toString());
	}

	private <T extends SimplePacketBase> PacketConfiguration<T> of(Class<T> cls, StreamCodec<RegistryFriendlyByteBuf, T> factory, NetDir dir) {
		return new PacketConfiguration<T>(new CustomPacketPayload.Type<>(of(cls)), cls, factory, dir);
	}

	public <T extends SimplePacketBase> PacketConfiguration<T> create(Class<T> type, StreamCodec<RegistryFriendlyByteBuf, T> factory, NetDir dir) {
		return of(type, factory, dir);
	}

	public <T extends Record & SerialPacketBase<T>> PacketConfiguration<T> create(Class<T> type, NetDir dir) {
		return of(type, new CodecAdaptor<>(type).toNetwork(), dir);
	}

	private <T extends SimplePacketBase> BasePayload<T> get(T val) {
		return new BasePayload<>(Wrappers.cast(map.get(val.getClass())), val);
	}

	public void toServer(SimplePacketBase packet) {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
			LOGGER.error("Cannot send packet {} to server from a dedicated server", packet.getClass());
			return;
		}
		ClientNetworkSetup.sendToServer(get(packet));
	}

	public void toTrackingPlayers(SimplePacketBase packet, Entity e) {
		if (e.level() instanceof ServerLevel sl) {
			sl.getChunkSource().broadcastAndSend(e, ServerPlayNetworking.createS2CPacket(get(packet)));
		}
	}

	public void toTrackingOnly(SimplePacketBase packet, Entity e) {
		if (e.level() instanceof ServerLevel sl) {
			sl.getChunkSource().broadcast(e, ServerPlayNetworking.createS2CPacket(get(packet)));
		}
	}

	public void toClientPlayer(SimplePacketBase packet, ServerPlayer e) {
		ServerPlayNetworking.send(e, get(packet));
	}

	public void toAllClient(SimplePacketBase packet) {
		MinecraftServer server = CurrentServer.server;
		if (server == null) {
			LOGGER.error("Cannot send packet {} to all clients: no server is running", packet.getClass());
			return;
		}
		var payload = get(packet);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public void toTrackingChunk(ServerLevel sl, ChunkPos pos, SimplePacketBase packet) {
		var payload = get(packet);
		for (ServerPlayer player : sl.getChunkSource().chunkMap.getPlayers(pos, false)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public void sendToNear(ServerLevel world, BlockPos pos, int range, SimplePacketBase packet) {
		var payload = get(packet);
		double sq = range * range;
		for (ServerPlayer player : world.players()) {
			if (player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) <= sq) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	public record PacketConfiguration<T extends SimplePacketBase>(
			CustomPacketPayload.Type<BasePayload<T>> id,
			Class<T> cls,
			StreamCodec<RegistryFriendlyByteBuf, T> codec,
			NetDir dir
	) {

		private void register() {
			dir.register(this);
		}

		public StreamCodec<RegistryFriendlyByteBuf, BasePayload<T>> wrapCodec() {
			return codec.map(t -> new BasePayload<>(this, t), p -> p.packet);
		}

	}

	public record BasePayload<T extends SimplePacketBase>(PacketConfiguration<T> config, T packet)
			implements CustomPacketPayload {

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return config.id;
		}

	}

}
