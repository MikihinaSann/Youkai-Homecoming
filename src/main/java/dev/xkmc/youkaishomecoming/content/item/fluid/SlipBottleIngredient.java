package dev.xkmc.youkaishomecoming.content.item.fluid;

import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.init.registrate.YHItems;
import dev.xkmc.youkaishomecoming.util.FluidUnits;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

public record SlipBottleIngredient(Fluid fluid) implements CustomIngredient {

	public static Ingredient of(Fluid fluid) {
		return (new SlipBottleIngredient(fluid)).toVanilla();
	}

	@Override
	public List<ItemStack> getMatchingStacks() {
		if (fluid instanceof YHFluid type) {
			var item = type.type.asStack(1);
			if (type.type.bottleSet() != null) {
				var filled = new SlipFluidWrapper(YHItems.SAKE_BOTTLE.asStack());
				filled.setFluid(new FluidStack(fluid, FluidUnits.BUCKET));
				var flask = filled.getContainer();
				if (type.type.bottleSet() instanceof BottledDrinkSet set) {
					return List.of(set.bottle.asStack(), flask, item);
				} else return List.of(flask, item);
			} else return List.of(item);
		}
		return List.of();
	}

	@Override
	public boolean requiresTesting() {
		return true;
	}

	@Override
	public CustomIngredientSerializer<?> getSerializer() {
		return YoukaisHomecoming.ING_BOTTLE.get();
	}

	@Override
	public boolean test(ItemStack stack) {
		if (!(fluid instanceof YHFluid type)) return false;
		if (stack.isEmpty()) return false;
		if (stack.is(type.type.asItem())) return true;
		if (!SlipBottleItem.isSlipContainer(stack)) return false;
		return SlipBottleItem.getFluid(stack).getFluid() == fluid;
	}

}
