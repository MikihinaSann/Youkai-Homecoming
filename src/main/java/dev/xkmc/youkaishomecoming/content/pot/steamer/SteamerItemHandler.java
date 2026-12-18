package dev.xkmc.youkaishomecoming.content.pot.steamer;

import dev.xkmc.youkaishomecoming.content.item.food.FoodBlockItem;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Iterator;

/**
 * Item storage of one rack (4 slots, one item each). Items can only be extracted once they finished steaming
 * ({@link RackItemData#mayExtract()}).
 */
public class SteamerItemHandler implements SlottedStorage<ItemVariant> {

	private final SteamerBlockEntity be;
	private final RackData rack;
	private final Slot[] slots = new Slot[4];

	public SteamerItemHandler(SteamerBlockEntity be, RackData rack) {
		this.be = be;
		this.rack = rack;
		for (int i = 0; i < slots.length; i++) {
			slots[i] = new Slot(i);
		}
	}

	@Override
	public int getSlotCount() {
		return slots.length;
	}

	@Override
	public SingleSlotStorage<ItemVariant> getSlot(int slot) {
		return slots[slot];
	}

	@Override
	public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(resource, maxAmount);
		for (var slot : slots) {
			long inserted = slot.insert(resource, maxAmount, transaction);
			if (inserted > 0) return inserted;
		}
		return 0;
	}

	@Override
	public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(resource, maxAmount);
		long extracted = 0;
		for (var slot : slots) {
			extracted += slot.extract(resource, maxAmount - extracted, transaction);
			if (extracted >= maxAmount) break;
		}
		return extracted;
	}

	@Override
	public Iterator<StorageView<ItemVariant>> iterator() {
		return Arrays.<StorageView<ItemVariant>>asList(slots).iterator();
	}

	private class Slot extends SnapshotParticipant<ItemStack> implements SingleSlotStorage<ItemVariant> {

		private final int index;

		private Slot(int index) {
			this.index = index;
		}

		private ItemStack stack() {
			var item = rack.list[index];
			return item == null ? ItemStack.EMPTY : item.stack;
		}

		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			var level = be.getLevel();
			if (level == null || maxAmount < 1) return 0;
			if (resource.getItem() instanceof FoodBlockItem && index != 0) return 0;
			if (!stack().isEmpty()) return 0;
			if (!RackData.isValid(level, resource.toStack())) return 0;
			updateSnapshots(transaction);
			var item = rack.list[index];
			if (item == null) rack.list[index] = item = new RackItemData();
			item.stack = resource.toStack(1);
			item.setChanged();
			return 1;
		}

		@Override
		public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			var item = rack.list[index];
			if (item == null || item.stack.isEmpty() || !resource.matches(item.stack)) return 0;
			if (!item.mayExtract()) return 0;
			int amount = (int) Math.min(maxAmount, item.stack.getCount());
			updateSnapshots(transaction);
			ItemStack remain = item.stack.copy();
			remain.shrink(amount);
			item.stack = remain.isEmpty() ? ItemStack.EMPTY : remain;
			if (item.stack.isEmpty()) item.lastInteractPlayer = null;
			item.setChanged();
			return amount;
		}

		@Override
		public boolean isResourceBlank() {
			return stack().isEmpty();
		}

		@Override
		public ItemVariant getResource() {
			return ItemVariant.of(stack());
		}

		@Override
		public long getAmount() {
			return stack().getCount();
		}

		@Override
		public long getCapacity() {
			return Math.max(1, stack().getCount());
		}

		@Override
		protected ItemStack createSnapshot() {
			return stack();
		}

		@Override
		protected void readSnapshot(ItemStack snapshot) {
			var item = rack.list[index];
			if (item == null) {
				if (snapshot.isEmpty()) return;
				rack.list[index] = item = new RackItemData();
			}
			item.stack = snapshot;
			item.setChanged();
		}

		@Override
		protected void onFinalCommit() {
			be.notifyTile();
		}

	}

}
