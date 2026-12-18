// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.util;

import io.github.fabricators_of_create.porting_lib.core.util.ServerLifecycleHooks;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Optional;

public class ServerProxy {

	@Nullable
	public static RegistryAccess getRegistryAccess() {
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
			Level level = Proxy.getLevel();
			if (level != null) {
				return level.registryAccess();
			}
		}
		var server = ServerLifecycleHooks.getCurrentServer();
		if (server != null) {
			return server.registryAccess();
		}
		return null;
	}

	public static Optional<MinecraftServer> getServer() {
		return Optional.ofNullable(ServerLifecycleHooks.getCurrentServer());
	}

	public static boolean isOnClient() {
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) return false;
		return Proxy.isOnClient();
	}

}
