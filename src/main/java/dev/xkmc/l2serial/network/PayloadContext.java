// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.network;

import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Fabric replacement for NeoForge's IPayloadContext.
 * On the server, {@link #player()} is the sender; on the client, the local player.
 */
public interface PayloadContext {

	@Nullable
	Player player();

	void enqueueWork(Runnable runnable);

}
