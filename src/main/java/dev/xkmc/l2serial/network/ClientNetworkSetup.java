// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/**
 * Client-only networking hooks. This class must never be loaded on a dedicated server:
 * it is only referenced behind an {@code EnvType.CLIENT} check in {@link PacketHandler}.
 */
@Environment(EnvType.CLIENT)
class ClientNetworkSetup {

	record ClientPayloadContext(ClientPlayNetworking.Context ctx) implements PayloadContext {

		@Override
		public Player player() {
			return ctx.player();
		}

		@Override
		public void enqueueWork(Runnable runnable) {
			ctx.client().execute(runnable);
		}

	}

	static <T extends SimplePacketBase> void registerReceiver(
			CustomPacketPayload.Type<PacketHandler.BasePayload<T>> type
	) {
		ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
				payload.packet().handle(new ClientPayloadContext(context)));
	}

	static void sendToServer(CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}

}
