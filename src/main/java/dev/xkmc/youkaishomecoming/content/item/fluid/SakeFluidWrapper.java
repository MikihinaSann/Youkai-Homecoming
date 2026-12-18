package dev.xkmc.youkaishomecoming.content.item.fluid;

import dev.xkmc.youkaishomecoming.util.FluidUnits;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Fabric Transfer storage of single-serving drink items ({@link SakeBottleItem}) and of their empty
 * containers: a drink item holds exactly {@link IYHFluidItem#amount()} of its fluid and is swapped with
 * its container when drained, and an empty container accepts exactly one serving of a fluid whose
 * container it is.
 */
public class SakeFluidWrapper {

	public static final List<Item> LIST = new ArrayList<>();

	public static synchronized void add(Item item) {
		LIST.add(item);
	}

	public static SingleSlotStorage<FluidVariant> storage(ContainerItemContext context) {
		return new Storage(context);
	}

	private record Storage(ContainerItemContext context) implements SingleSlotStorage<FluidVariant> {

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			ItemVariant variant = context.getItemVariant();
			if (variant.isBlank() || variant.getItem() instanceof SakeBottleItem) return 0;
			if (!(resource.getFluid() instanceof YHFluid sake)) return 0;
			if (sake.type.getContainer() != variant.getItem()) return 0;
			long amount = sake.type.amount();
			if (maxAmount < amount) return 0;
			if (context.exchange(ItemVariant.of(sake.type.asStack(1)), 1, transaction) == 1) {
				return amount;
			}
			return 0;
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			ItemVariant variant = context.getItemVariant();
			if (!(variant.getItem() instanceof SakeBottleItem item)) return 0;
			YHFluid fluid = item.getFluid();
			long amount = fluid.type.amount();
			if (maxAmount < amount || !resource.isOf(fluid.getSource())) return 0;
			Item remain = item.getCraftingRemainingItem();
			if (remain == null || remain == Items.AIR) {
				return context.extract(variant, 1, transaction) == 1 ? amount : 0;
			}
			return context.exchange(ItemVariant.of(remain), 1, transaction) == 1 ? amount : 0;
		}

		@Override
		public boolean isResourceBlank() {
			return !(context.getItemVariant().getItem() instanceof SakeBottleItem);
		}

		@Override
		public FluidVariant getResource() {
			if (context.getItemVariant().getItem() instanceof SakeBottleItem item) {
				return FluidVariant.of(item.getFluid());
			}
			return FluidVariant.blank();
		}

		@Override
		public long getAmount() {
			if (context.getItemVariant().getItem() instanceof SakeBottleItem item) {
				return item.getFluid().type.amount();
			}
			return 0;
		}

		@Override
		public long getCapacity() {
			if (context.getItemVariant().getItem() instanceof SakeBottleItem item) {
				return item.getFluid().type.amount();
			}
			return FluidUnits.mb(250);
		}

	}

}
