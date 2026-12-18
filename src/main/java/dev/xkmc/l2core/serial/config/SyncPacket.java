// Vendored from L2 libraries (lcy0x1), ported to Fabric
// Transport is Fabric networking; serialization still goes through the
// l2serial reflection codec, which handles the polymorphic BaseConfig entries.
package dev.xkmc.l2core.serial.config;

import dev.xkmc.l2serial.serialization.codec.CodecAdaptor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;

public record SyncPacket(String id, ArrayList<PacketHandlerWithConfig.ConfigInstance> map)
		implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<SyncPacket> TYPE =
			new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("l2core", "syncpacket"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SyncPacket> STREAM_CODEC =
			new CodecAdaptor<>(SyncPacket.class).toNetwork();

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/**
	 * Called on the client thread.
	 */
	public void handle() {
		if (map != null) {
			var handler = PacketHandlerWithConfig.INTERNAL.get(id);
			if (handler != null) {
				handler.applyClient(map);
			}
		}
	}

}
