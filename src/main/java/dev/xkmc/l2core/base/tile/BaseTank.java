// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.base.tile;

import dev.xkmc.l2serial.serialization.codec.AliasCollection;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.NonNullList;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

@SerialClass
public class BaseTank implements IFluidHandler, AliasCollection<FluidStack>, Storage<FluidVariant> {

	private final int size;
	private final long capacity;
	private final List<BaseContainerListener> listeners = new ArrayList<>();

	private Predicate<FluidStack> predicate = e -> true;
	private BooleanSupplier allowExtract = () -> true;

	@SerialField
	public NonNullList<FluidStack> list;

	private long click_max;

	private final List<StorageView<FluidVariant>> views = new ArrayList<>();

	/**
	 * Transaction participant handling rollback and commit notification for the Fabric transfer API.
	 * Direct fill/drain calls (outside transactions) notify listeners immediately, as in the NeoForge original.
	 */
	private final SnapshotParticipant<ArrayList<FluidStack>> participant = new SnapshotParticipant<>() {

		@Override
		protected ArrayList<FluidStack> createSnapshot() {
			ArrayList<FluidStack> copy = new ArrayList<>(size);
			for (FluidStack stack : list) {
				copy.add(stack.copy());
			}
			return copy;
		}

		@Override
		protected void readSnapshot(ArrayList<FluidStack> snapshot) {
			for (int i = 0; i < size; i++) {
				list.set(i, snapshot.get(i));
			}
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	};

	public BaseTank(int size, long capacity) {
		this.size = size;
		this.capacity = capacity;
		list = NonNullList.withSize(size, FluidStack.EMPTY);
		for (int i = 0; i < size; i++) {
			views.add(new SlotView(i));
		}
	}

	public BaseTank add(BaseContainerListener listener) {
		listeners.add(listener);
		return this;
	}

	public BaseTank setPredicate(Predicate<FluidStack> predicate) {
		this.predicate = predicate;
		return this;
	}

	public BaseTank setExtract(BooleanSupplier allowExtract) {
		this.allowExtract = allowExtract;
		return this;
	}

	public BaseTank setClickMax(long max) {
		this.click_max = max;
		return this;
	}

	@Override
	public int getTanks() {
		return size;
	}

	@NotNull
	@Override
	public FluidStack getFluidInTank(int tank) {
		return list.get(tank);
	}

	@Override
	public long getTankCapacity(int tank) {
		return capacity;
	}

	@Override
	public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
		return true;
	}

	@Override
	public long fill(FluidStack resource, FluidAction action) {
		long filled = fillInternal(resource, action.execute());
		if (action.execute() && filled > 0) {
			setChanged();
		}
		return filled;
	}

	private long fillInternal(FluidStack resource, boolean execute) {
		if (resource.isEmpty()) return 0;
		if (!predicate.test(resource)) return 0;
		long to_fill = click_max == 0 ? resource.getAmount() : resource.getAmount() >= click_max ? click_max : 0;
		if (to_fill == 0) return 0;
		long filled = 0;
		for (int i = 0; i < size; i++) {
			FluidStack stack = list.get(i);
			if (FluidStack.isSameFluidSameComponents(stack, resource)) {
				long remain = capacity - stack.getAmount();
				long fill = Math.min(to_fill, remain);
				filled += fill;
				to_fill -= fill;
				if (execute) {
					resource.shrink(fill);
					stack.grow(fill);
				}
			} else if (stack.isEmpty()) {
				long fill = Math.min(to_fill, capacity);
				filled += fill;
				to_fill -= fill;
				if (execute) {
					FluidStack rep = resource.copy();
					rep.setAmount(fill);
					list.set(i, rep);
					resource.shrink(fill);
				}
			}
			if (resource.isEmpty() || to_fill == 0) break;
		}
		return filled;
	}

	@NotNull
	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		FluidStack ans = drainInternal(resource, action.execute());
		if (action.execute() && !ans.isEmpty()) {
			setChanged();
		}
		return ans;
	}

	private FluidStack drainInternal(FluidStack resource, boolean execute) {
		if (resource.isEmpty()) return resource;
		if (!allowExtract.getAsBoolean()) return FluidStack.EMPTY;
		long to_drain = resource.getAmount();
		if (click_max > 0) {
			if (to_drain < click_max) return FluidStack.EMPTY;
			to_drain = click_max;
		}
		long drained = 0;
		for (int i = 0; i < size; i++) {
			FluidStack stack = list.get(i);
			if (FluidStack.isSameFluidSameComponents(stack, resource)) {
				long remain = stack.getAmount();
				long drain = Math.min(to_drain, remain);
				drained += drain;
				to_drain -= drain;
				if (execute) {
					stack.shrink(drain);
				}
			}
			if (to_drain == 0) break;
		}
		FluidStack ans = resource.copy();
		ans.setAmount(drained);
		return ans;
	}

	@NotNull
	@Override
	public FluidStack drain(long maxDrain, FluidAction action) {
		FluidStack ans = drainInternal(maxDrain, action.execute());
		if (action.execute() && !ans.isEmpty()) {
			setChanged();
		}
		return ans;
	}

	private FluidStack drainInternal(long maxDrain, boolean execute) {
		if (!allowExtract.getAsBoolean()) return FluidStack.EMPTY;
		FluidStack ans = null;
		long to_drain = maxDrain;
		if (click_max > 0) {
			if (to_drain < click_max) return FluidStack.EMPTY;
			to_drain = click_max;
		}
		long drained = 0;
		for (int i = 0; i < size; i++) {
			FluidStack stack = list.get(i);
			if (!stack.isEmpty() && (ans == null || FluidStack.isSameFluidSameComponents(stack, ans))) {
				long remain = stack.getAmount();
				long drain = Math.min(to_drain, remain);
				drained += drain;
				to_drain -= drain;
				if (ans == null) {
					ans = stack.copy();
				}
				if (execute) {
					stack.shrink(drain);
				}
			}
			if (to_drain == 0) break;
		}
		if (ans == null) {
			return FluidStack.EMPTY;
		}
		ans.setAmount(drained);
		return ans;
	}

	public void setChanged() {
		listeners.forEach(BaseContainerListener::notifyTile);
	}

	// Fabric Transfer API

	@Override
	public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
		if (resource.isBlank() || maxAmount <= 0) return 0;
		long filled = fillInternal(new FluidStack(resource, maxAmount), false);
		if (filled <= 0) return 0;
		participant.updateSnapshots(transaction);
		return fillInternal(new FluidStack(resource, maxAmount), true);
	}

	@Override
	public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
		if (resource.isBlank() || maxAmount <= 0) return 0;
		FluidStack sim = drainInternal(new FluidStack(resource, maxAmount), false);
		if (sim.isEmpty()) return 0;
		participant.updateSnapshots(transaction);
		return drainInternal(new FluidStack(resource, maxAmount), true).getAmount();
	}

	@Override
	public Iterator<StorageView<FluidVariant>> iterator() {
		return views.iterator();
	}

	private class SlotView implements StorageView<FluidVariant> {

		private final int slot;

		private SlotView(int slot) {
			this.slot = slot;
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			FluidStack inSlot = list.get(slot);
			if (resource.isBlank() || maxAmount <= 0) return 0;
			if (inSlot.isEmpty() || !inSlot.getVariant().equals(resource)) return 0;
			if (!allowExtract.getAsBoolean()) return 0;
			long toDrain = maxAmount;
			if (click_max > 0) {
				if (toDrain < click_max) return 0;
				toDrain = click_max;
			}
			long drain = Math.min(toDrain, inSlot.getAmount());
			if (drain <= 0) return 0;
			participant.updateSnapshots(transaction);
			inSlot.shrink(drain);
			return drain;
		}

		@Override
		public boolean isResourceBlank() {
			return list.get(slot).isEmpty();
		}

		@Override
		public FluidVariant getResource() {
			FluidStack inSlot = list.get(slot);
			return inSlot.isEmpty() ? FluidVariant.blank() : inSlot.getVariant();
		}

		@Override
		public long getAmount() {
			return list.get(slot).getAmount();
		}

		@Override
		public long getCapacity() {
			return capacity;
		}
	}

	// AliasCollection

	@Override
	public List<FluidStack> getAsList() {
		return list;
	}

	@Override
	public void clear() {
		for (int i = 0; i < size; i++) {
			list.set(i, FluidStack.EMPTY);
		}
	}

	@Override
	public void set(int n, int i, FluidStack elem) {
		list.set(i, elem);
	}

	@Override
	public Class<FluidStack> getElemClass() {
		return FluidStack.class;
	}

	public boolean isEmpty() {
		for (FluidStack stack : list) {
			if (!stack.isEmpty())
				return false;
		}
		return true;
	}
}
