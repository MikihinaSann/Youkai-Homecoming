package dev.xkmc.youkaishomecoming.content.item.food;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Items whose food properties depend on the stack (NeoForge's IItemExtension#getFoodProperties).
 * Fabric only knows the static {@link DataComponents#FOOD} component, so eating such items is
 * driven by the item itself and every food lookup in the mod goes through {@link #get}.
 */
public interface DynamicFoodItem {

	@Nullable
	static FoodProperties get(ItemStack stack, @Nullable LivingEntity entity) {
		if (stack.getItem() instanceof DynamicFoodItem item) {
			return item.getFoodProperties(stack, entity);
		}
		return stack.get(DataComponents.FOOD);
	}

	@Nullable
	default FoodProperties getFoodProperties(ItemStack stack, @Nullable LivingEntity entity) {
		return stack.get(DataComponents.FOOD);
	}

}
