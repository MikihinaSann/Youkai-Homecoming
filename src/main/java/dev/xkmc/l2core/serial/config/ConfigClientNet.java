// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.serial.config;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Client-only receiver registration, kept in its own class so dedicated servers never load it.
 */
@Environment(EnvType.CLIENT)
final class ConfigClientNet {

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SyncPacket.TYPE, (payload, context) -> payload.handle());
	}

}
