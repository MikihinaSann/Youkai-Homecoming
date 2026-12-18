// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.ench;

import dev.xkmc.l2core.util.ServerProxy;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class EnchHelper {

	/**
	 * Fabric port: NeoForge's {@code CommonHooks.resolveLookup} is replaced by the
	 * registry access of the current logical side (client level or running server).
	 */
	public static int getLv(ItemStack stack, ResourceKey<Enchantment> key) {
		var access = ServerProxy.getRegistryAccess();
		if (access == null) return 0;
		return access.lookup(Registries.ENCHANTMENT)
				.flatMap(e -> e.get(key))
				.map(e -> EnchantmentHelper.getItemEnchantmentLevel(e, stack))
				.orElse(0);
	}

}
