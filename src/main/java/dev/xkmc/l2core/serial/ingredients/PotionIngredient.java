// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.serial.ingredients;

import dev.xkmc.l2core.init.L2LibReg;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

public record PotionIngredient(Holder<Potion> potion) implements CustomIngredient {

	public static Ingredient of(Holder<Potion> potion) {
		return new PotionIngredient(potion).toVanilla();
	}

	@Override
	public List<ItemStack> getMatchingStacks() {
		ItemStack stack = new ItemStack(Items.POTION);
		stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
		return List.of(stack);
	}

	@Override
	public boolean requiresTesting() {
		return true;
	}

	@Override
	public CustomIngredientSerializer<?> getSerializer() {
		return L2LibReg.ING_POTION.get();
	}

	@Override
	public boolean test(ItemStack stack) {
		PotionContents val = stack.get(DataComponents.POTION_CONTENTS);
		return val != null && val.is(potion);
	}

}
