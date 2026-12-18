// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.serial.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import dev.xkmc.l2serial.network.PacketHandler;
import dev.xkmc.l2serial.serialization.codec.JsonCodec;
import dev.xkmc.l2serial.util.Wrappers;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Data-driven config loaded from the data pack folder {@code <modid>_config} and synced to clients.
 * <p>
 * The constructor only creates the handler (and registers its packets through {@link PacketHandler});
 * {@link #init()} must be called once from the mod initializer to hook the data pack reload listener,
 * player join sync and post-reload resync.
 */
@SuppressWarnings("unused")
public class PacketHandlerWithConfig extends PacketHandler {

	static final Map<String, PacketHandlerWithConfig> INTERNAL = new ConcurrentHashMap<>();

	private static boolean globalInit = false;

	private static synchronized void initGlobal() {
		if (globalInit) return;
		globalInit = true;
		PayloadTypeRegistry.playS2C().register(SyncPacket.TYPE, SyncPacket.STREAM_CODEC);
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
			ConfigClientNet.register();
		}
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			for (PacketHandlerWithConfig h : INTERNAL.values()) {
				h.sync(handler.getPlayer());
			}
		});
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> {
			if (!success) return;
			syncAll(server);
		});
	}

	private static void syncAll(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			for (PacketHandlerWithConfig h : INTERNAL.values()) {
				h.sync(player);
			}
		}
	}

	public ArrayList<ConfigInstance> configs = new ArrayList<>();

	public final String config_path;

	final List<Runnable> listener_before = new ArrayList<>();
	final List<Runnable> listener_after = new ArrayList<>();
	final Map<String, BaseConfigType<?>> types = new HashMap<>();

	private boolean initialized = false;

	@SafeVarargs
	public PacketHandlerWithConfig(String id, int version, Function<PacketHandler, PacketConfiguration<?>>... values) {
		super(id, version, values);
		INTERNAL.put(id, this);
		config_path = id + "_config";
		listener_before.add(configs::clear);
	}

	/**
	 * Registers the data pack reload listener and the client sync hooks. Idempotent.
	 * Must be called from the mod initializer (common entrypoint).
	 */
	public synchronized void init() {
		initGlobal();
		if (initialized) return;
		initialized = true;
		ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
				ResourceLocation.fromNamespaceAndPath(modid, "config"),
				lookup -> new ConfigReloadListener(lookup, config_path));
	}

	private void sync(ServerPlayer player) {
		if (!ServerPlayNetworking.canSend(player, SyncPacket.TYPE)) return;
		ServerPlayNetworking.send(player, new SyncPacket(modid, new ArrayList<>(configs)));
	}

	public void addBeforeReloadListener(Runnable runnable) {
		listener_before.add(runnable);
	}

	public void addAfterReloadListener(Runnable runnable) {
		listener_after.add(runnable);
	}

	public <T extends BaseConfig> void addConfig(String id, Class<T> loader) {
		BaseConfigType<T> c = new BaseConfigType<>(this, id, loader);
		types.put(id, c);
		addBeforeReloadListener(c::beforeReload);
		addAfterReloadListener(c::afterReload);
	}

	public <T extends BaseConfig> void addCachedConfig(String id, Class<T> loader) {
		MergedConfigType<T> c = new MergedConfigType<>(this, id, loader);
		types.put(id, c);
		addBeforeReloadListener(c::beforeReload);
		addAfterReloadListener(c::afterReload);
	}

	<T extends BaseConfig> T getCachedConfig(String id) {
		MergedConfigType<T> type = Wrappers.cast(types.get(id));
		return type.load();
	}

	/**
	 * Called on client side only, with the configs received from the server
	 */
	void applyClient(ArrayList<ConfigInstance> list) {
		types.values().forEach(BaseConfigType::clientBeforeReload);
		for (var e : list) {
			var type = types.get(e.name);
			if (type != null) {
				addClientConfig(type, e.id(), Wrappers.cast(e.config));
			}
		}
		types.values().forEach(BaseConfigType::clientAfterReload);
	}

	private <T extends BaseConfig> void addClientConfig(BaseConfigType<T> type, ResourceLocation k, T config) {
		config.id = k;
		type.clientConfigs.put(k, config);
	}

	private <T extends BaseConfig> void addServerConfig(BaseConfigType<T> type, ResourceLocation k, T config) {
		config.id = k;
		type.configs.put(k, config);
		configs.add(new ConfigInstance(type.id, k, config));
	}

	private class ConfigReloadListener extends SimpleJsonResourceReloadListener implements IdentifiableResourceReloadListener {

		private final HolderLookup.Provider lookup;

		private ConfigReloadListener(HolderLookup.Provider lookup, String path) {
			super(new Gson(), path);
			this.lookup = lookup;
		}

		@Override
		public ResourceLocation getFabricId() {
			return ResourceLocation.fromNamespaceAndPath(modid, "config");
		}

		@Override
		protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager manager, ProfilerFiller filler) {
			listener_before.forEach(Runnable::run);
			map.forEach((k, v) -> {
				if (!k.getNamespace().startsWith("_")) {
					if (!FabricLoader.getInstance().isModLoaded(k.getNamespace())) {
						return;
					}
				}
				String id = k.getPath().split("/")[0];
				if (types.containsKey(id)) {
					String name = k.getPath().substring(id.length() + 1);
					ResourceLocation nk = k.withPath(name);
					addJson(types.get(id), nk, v);
				}
			});
			listener_after.forEach(Runnable::run);
		}

		private <T extends BaseConfig> void addJson(BaseConfigType<T> type, ResourceLocation k, JsonElement v) {
			T config = new JsonCodec(lookup).from(v, type.cls, null);
			if (config != null) {
				addServerConfig(type, k, config);
			}
		}

	}

	public record ConfigInstance(String name, ResourceLocation id, BaseConfig config) {

	}

}
