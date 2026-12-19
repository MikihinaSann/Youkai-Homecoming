package dev.xkmc.youkaishomecoming.content.item.food;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Items whose food properties depend on the stack (NeoForge's IItemExtension#getFoodProperties). The method is deliberately not named getFoodProperties: NeoForge-compat mods graft IItemExtension onto Item, and two default methods with one signature throw IncompatibleClassChangeError.
 * Fabric only knows the static {@link DataComponents#FOOD} component, so eating such items is
 * driven by the item itself and every food lookup in the mod goes through {@link #get}.
 */
public interface DynamicFoodItem {

	@Nullable
	static FoodProperties get(ItemStack stack, @Nullable LivingEntity entity) {
		if (stack.getItem() instanceof DynamicFoodItem item) {
			return item.dynamicFood(stack, entity);
		}
		return stack.get(DataComponents.FOOD);
	}

	@Nullable
	default FoodProperties dynamicFood(ItemStack stack, @Nullable LivingEntity entity) {
		return stack.get(DataComponents.FOOD);
	}

}
