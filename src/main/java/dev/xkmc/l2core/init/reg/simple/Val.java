// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.simple;

import com.tterrag.registrate.util.entry.RegistryEntry;
import io.github.fabricators_of_create.porting_lib.util.DeferredHolder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

public interface Val<T> extends Supplier<T> {

	T get();

	ResourceLocation id();

	DeferredHolder<? super T, T> val();

	default ResourceKey<? super T> key() {
		return val().getKey();
	}

	record Registrate<H, T extends H>(RegistryEntry<H, T> val) implements Val<T> {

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
