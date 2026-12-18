// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.serialization.custom_handler;

import net.minecraft.network.RegistryFriendlyByteBuf;

public interface PacketClassHandler<T> {

	void toPacket(RegistryFriendlyByteBuf buf, Object obj);

	T fromPacket(RegistryFriendlyByteBuf buf);
}
