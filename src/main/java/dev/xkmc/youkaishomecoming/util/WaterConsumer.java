package dev.xkmc.youkaishomecoming.util;

import io.github.fabricators_of_create.porting_lib.transfer.MutableContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluids;

/**
 * Water sources for recipes that consume water from the held item. Amounts are in droplets.
 */
public class WaterConsumer {

	private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

	public static boolean isWaterContainer(ItemStack stack, long minAmount) {
		if (stack.is(Items.WATER_BUCKET)) return minAmount <= FluidUnits.BUCKET;
		if (stack.is(Items.POTION)) {
			var potion = stack.get(DataComponents.POTION_CONTENTS);
			if (potion != null && potion.is(Potions.WATER))
				return minAmount <= FluidUnits.mb(250);
		}
		var storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
		if (storage == null) return false;
		try (Transaction t = Transaction.openOuter()) {
			return storage.extract(WATER, minAmount, t) >= minAmount;
		}
	}

	/**
	 * @param stack a single container item
	 * @return the container after draining
	 */
	public static ItemStack drainWater(ItemStack stack, long minAmount) {
		if (stack.is(Items.WATER_BUCKET))
			return Items.BUCKET.getDefaultInstance();
		if (stack.is(Items.POTION))
			return Items.GLASS_BOTTLE.getDefaultInstance();
		var context = new MutableContainerItemContext(stack);
		var storage = context.find(FluidStorage.ITEM);
		if (storage == null) return stack;
		try (Transaction t = Transaction.openOuter()) {
			if (storage.extract(WATER, minAmount, t) < minAmount) return stack;
			t.commit();
		}
		return context.getItemVariant().toStack((int) context.getAmount());
	}

}
