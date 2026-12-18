package dev.xkmc.youkaishomecoming.content.item.fluid;

import dev.xkmc.youkaishomecoming.init.registrate.YHItems;
import dev.xkmc.youkaishomecoming.util.DCFluid;
import dev.xkmc.youkaishomecoming.util.FluidUnits;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fluid content of a flask (sake bottle) or of a bottled drink block item. Amounts are in droplets.
 * The flask holds any fluid up to one bucket; a flask holding exactly one bucket of a fluid that has
 * a bottle block turns into that bottle, and an empty flask loses its fluid component.
 */
public class SlipFluidWrapper {

	public static final List<Item> LIST = new ArrayList<>();

	public static synchronized void add(Item item) {
		LIST.add(item);
	}

	public static boolean isSlip(Item item) {
		return item instanceof SlipBottleItem || item instanceof BucketBottleItem;
	}

	@Nullable
	public static SlipFluidWrapper of(ItemStack stack) {
		return isSlip(stack.getItem()) ? new SlipFluidWrapper(stack) : null;
	}

	public static SingleSlotStorage<FluidVariant> storage(ContainerItemContext context) {
		return new Storage(context);
	}

	protected ItemStack container;

	public SlipFluidWrapper(ItemStack container) {
		this.container = container;
	}

	@NotNull
	public ItemStack getContainer() {
		return container;
	}

	public long getCapacity() {
		return FluidUnits.BUCKET;
	}

	@NotNull
	public FluidStack getFluid() {
		if (container.getItem() instanceof BucketBottleItem bucket) {
			return new FluidStack(bucket.fluid.source(), getCapacity());
		}
		var ans = container.get(YHItems.DC_FLUID.get());
		return ans == null ? FluidStack.EMPTY : ans.stack().copy();
	}

	protected void setFluid(@NotNull FluidStack fluidStack) {
		if (fluidStack.getAmount() == getCapacity()) {
			if (YHFluidHandler.of(fluidStack) instanceof IYHFluidBottled fluid) {
				if (fluid.bottleSet() instanceof BottledDrinkSet set) {
					container = set.bottle.asStack();
					return;
				}
			}
		}
		if (fluidStack.isEmpty()) {
			var ans = container.get(YHItems.DC_FLUID.get());
			if (ans == null) {
				container = YHItems.SAKE_BOTTLE.asStack();
				return;
			}
			container.remove(YHItems.DC_FLUID.get());
		}
		if (!container.is(YHItems.SAKE_BOTTLE.get())) {
			container = YHItems.SAKE_BOTTLE.asStack();
		}
		container.set(YHItems.DC_FLUID.get(), new DCFluid(fluidStack.copy()));
	}

	/**
	 * @return the amount filled, in droplets
	 */
	public long fill(FluidStack resource, boolean execute) {
		if (resource.isEmpty()) return 0;
		var current = getFluid();
		if (current.isEmpty() || FluidStack.isSameFluidSameComponents(current, resource)) {
			long toFill = Math.min(getCapacity() - current.getAmount(), resource.getAmount());
			if (toFill <= 0) return 0;
			if (execute) {
				setFluid(resource.copyWithAmount(toFill + current.getAmount()));
			}
			return toFill;
		}
		return 0;
	}

	@NotNull
	public FluidStack drain(long maxDrain, boolean execute) {
		var current = getFluid();
		if (current.isEmpty() || maxDrain <= 0) return FluidStack.EMPTY;
		long toDrain = Math.min(current.getAmount(), maxDrain);
		var ans = current.copyWithAmount(toDrain);
		if (execute) {
			setFluid(current.copyWithAmount(current.getAmount() - toDrain));
		}
		return ans;
	}

	/**
	 * Fabric Transfer view of a flask held in a {@link ContainerItemContext}: one item of the context is
	 * replaced by the flask after the operation.
	 */
	private record Storage(ContainerItemContext context) implements SingleSlotStorage<FluidVariant> {

		@Nullable
		private SlipFluidWrapper current() {
			ItemVariant variant = context.getItemVariant();
			if (variant.isBlank() || !isSlip(variant.getItem())) return null;
			return new SlipFluidWrapper(variant.toStack());
		}

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			var wrapper = current();
			if (wrapper == null) return 0;
			long filled = wrapper.fill(new FluidStack(resource, maxAmount), true);
			if (filled <= 0) return 0;
			if (context.exchange(ItemVariant.of(wrapper.getContainer()), 1, transaction) == 1) {
				return filled;
			}
			return 0;
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			var wrapper = current();
			if (wrapper == null) return 0;
			if (!resource.equals(wrapper.getFluid().getVariant())) return 0;
			long drained = wrapper.drain(maxAmount, true).getAmount();
			if (drained <= 0) return 0;
			if (context.exchange(ItemVariant.of(wrapper.getContainer()), 1, transaction) == 1) {
				return drained;
			}
			return 0;
		}

		@Override
		public boolean isResourceBlank() {
			return getResource().isBlank();
		}

		@Override
		public FluidVariant getResource() {
			var wrapper = current();
			if (wrapper == null) return FluidVariant.blank();
			var fluid = wrapper.getFluid();
			return fluid.isEmpty() ? FluidVariant.blank() : fluid.getVariant();
		}

		@Override
		public long getAmount() {
			var wrapper = current();
			return wrapper == null ? 0 : wrapper.getFluid().getAmount();
		}

		@Override
		public long getCapacity() {
			return FluidUnits.BUCKET;
		}

	}

}
