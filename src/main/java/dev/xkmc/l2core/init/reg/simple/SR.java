// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.simple;

import io.github.fabricators_of_create.porting_lib.util.DeferredHolder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Simple registrar for vanilla registries.
 * <p>
 * Fabric port: entries are registered into the target registry immediately when
 * {@link #reg} is called, instead of being queued in a NeoForge {@code DeferredRegister}.
 * This is valid because all uses are triggered from static initializers that run inside
 * the owning mod initializer, while Fabric has the vanilla registries unfrozen.
 */
public record SR<T>(Registry<T> registry, ResourceKey<Registry<T>> key, String modid) {

	public static <T> SR<T> of(Reg parent, Registry<T> reg) {
		return new SR<>(reg, castKey(reg.key()), parent.modid());
	}

	public static <T> SR<T> of(Reg parent, ResourceKey<Registry<T>> key) {
		return new SR<>(parent.resolve(key), key, parent.modid());
	}

	@SuppressWarnings("unchecked")
	private static <T> ResourceKey<Registry<T>> castKey(ResourceKey<? extends Registry<T>> key) {
		return (ResourceKey<Registry<T>>) key;
	}

	public <H extends T> ValImpl<T, H> reg(String id, Supplier<H> sup) {
		return reg(id, rl -> sup.get());
	}

	public <H extends T> ValImpl<T, H> reg(String id, Function<ResourceLocation, H> sup) {
		ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(modid, id);
		Registry.register(registry, rl, sup.apply(rl));
		return new ValImpl<>(DeferredHolder.create(key, rl));
	}

	public record ValImpl<R, T extends R>(DeferredHolder<R, T> val) implements Val<T> {

		@Override
		public T get() {
			return val.get();
		}

		@Override
		public ResourceLocation id() {
			return val.getId();
		}

	}

}
