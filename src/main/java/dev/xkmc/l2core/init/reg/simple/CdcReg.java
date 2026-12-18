// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.simple;

import com.mojang.serialization.MapCodec;
import dev.xkmc.l2serial.serialization.codec.MapCodecAdaptor;
import io.github.fabricators_of_create.porting_lib.util.DeferredHolder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/**
 * Registrar for {@code MapCodec}-valued registries.
 * <p>
 * Fabric port: entries are registered into the target registry immediately when
 * {@link #reg} is called, instead of being queued in a NeoForge {@code DeferredRegister}.
 */
public record CdcReg<T>(Registry<MapCodec<? extends T>> registry, String modid) {

	public static <T> CdcReg<T> of(Reg parent, Registry<MapCodec<? extends T>> reg) {
		return new CdcReg<>(reg, parent.modid());
	}

	public <R extends T> CdcVal<R> reg(String id, MapCodec<R> codec) {
		ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(modid, id);
		Registry.register(registry, rl, codec);
		var holder = DeferredHolder.<MapCodec<? extends T>, MapCodec<R>>create(registry.key(), rl);
		return new CdcValImpl<>(holder);
	}

	public <R extends T> CdcVal<R> reg(String id, Class<R> cls) {
		return reg(id, MapCodecAdaptor.of(cls));
	}

	private record CdcValImpl<R extends T, T>(DeferredHolder<MapCodec<? extends T>, MapCodec<R>> val)
			implements CdcVal<R> {

		@Override
		public MapCodec<R> get() {
			return val.get();
		}

		@Override
		public ResourceLocation id() {
			return val.getId();
		}

	}

}
