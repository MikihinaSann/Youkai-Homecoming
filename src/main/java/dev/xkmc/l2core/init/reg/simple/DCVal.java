// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.simple;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public interface DCVal<T> extends Val<DataComponentType<T>> {

	// Fabric port: NeoForge patched ItemStack/DataComponentHolder with Supplier-based
	// overloads of get/set. Those do not exist here, so the component type is
	// dereferenced before use. Behavior is identical.

	@Nullable
	default T get(ItemStack stack) {
		return stack.get(get());
	}

	default T getOrDefault(ItemStack stack, T def) {
		T ans = stack.get(get());
		return ans == null ? def : ans;
	}

	default ItemStack set(ItemStack stack, T val) {
		stack.set(get(), val);
		return stack;
	}

}
