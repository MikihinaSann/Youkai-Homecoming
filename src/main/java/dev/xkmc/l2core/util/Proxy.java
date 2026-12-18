// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.util;

import io.github.fabricators_of_create.porting_lib.core.util.ServerLifecycleHooks;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Client/server side helper. Client-only classes are referenced only from
 * methods guarded by the environment check, so loading this class on a dedicated
 * server is safe as long as the guarded methods are not invoked there.
 */
public class Proxy {

	private static boolean isClientEnv() {
		return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
	}

	@Nullable
	public static Player getPlayer() {
		if (isClientEnv()) {
			return Client.getPlayer();
		}
		return null;
	}

	@Nullable
	public static Level getLevel() {
		if (isClientEnv()) {
			return Client.getLevel();
		}
		var server = ServerLifecycleHooks.getCurrentServer();
		if (server != null) {
			return server.overworld();
		}
		return null;
	}

	@Deprecated
	public static Optional<MinecraftServer> getServer() {
		return Optional.ofNullable(ServerLifecycleHooks.getCurrentServer());
	}

	@Nullable
	public static LocalPlayer getClientPlayer() {
		return Client.getPlayer();
	}

	static boolean isOnClient() {
		return getServer().isEmpty() || Client.isOnRenderThread();
	}

	/**
	 * Isolated holder of client classes; only initialized on the physical client.
	 */
	private static class Client {

		@Nullable
		static LocalPlayer getPlayer() {
			return Minecraft.getInstance().player;
		}

		@Nullable
		static Level getLevel() {
			return Minecraft.getInstance().level;
		}

		static boolean isOnRenderThread() {
			return com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread();
		}

	}

}
