// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.network;

import net.minecraft.world.entity.player.Player;

public interface SerialPacketBase<T extends Record & SerialPacketBase<T>> extends SimplePacketBase {

	@Override
	default void handle(PayloadContext context) {
		context.enqueueWork(() -> handle(context.player()));
	}

	void handle(Player ctx);

}
