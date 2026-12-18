// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.serialization.generic_types;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public record CodecReg<T>(Codec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> stream) {

}
