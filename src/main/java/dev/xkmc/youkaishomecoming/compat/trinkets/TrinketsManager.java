package dev.xkmc.youkaishomecoming.compat.trinkets;

import dev.emi.trinkets.api.TrinketsApi;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/**
 * Accessory-slot lookup. On Fabric the accessory mod is Trinkets (replacing Curios);
 * Trinkets classes are only touched from {@link Trinkets}, which loads only when Trinkets is present.
 */
public class TrinketsManager {

	private static final String TRINKETS = "trinkets";

	/**
	 * @param checkRender kept from the NeoForge Curios version: Trinkets has no per-slot
	 *                    visibility toggle, so an equipped trinket is always rendered.
	 */
	public static boolean hasHead(LivingEntity le, Item item, boolean checkRender) {
		if (le.getItemBySlot(EquipmentSlot.HEAD).is(item))
			return true;
		if (FabricLoader.getInstance().isModLoaded(TRINKETS)) {
			return Trinkets.isEquipped(le, item);
		}
		return false;
	}

	private static final class Trinkets {

		private static boolean isEquipped(LivingEntity le, Item item) {
			return TrinketsApi.getTrinketComponent(le)
					.map(e -> e.isEquipped(item))
					.orElse(false);
		}

	}

}
