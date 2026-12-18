// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.serialization.custom_handler;

import net.minecraft.nbt.Tag;

public interface NBTClassHandler<R extends Tag, T> {

	T fromTag(Tag valueOf);

	R toTag(Object obj);
}
