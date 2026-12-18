package dev.xkmc.youkaishomecoming.content.item.fluid;

import dev.xkmc.youkaishomecoming.util.FluidUnits;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public interface IYHFluidItem {

	int getColor();

	Item getContainer();

	ItemStack asStack(int count);

	default ItemStack toStack(FluidStack fluid) {
		return asStack((int) (fluid.getAmount() / amount()));
	}

	/**
	 * number of items that make up one bucket
	 */
	default int count() {
		return 4;
	}

	/**
	 * fluid amount of one item, in droplets
	 */
	default long amount() {
		return FluidUnits.mb(250);
	}

}
