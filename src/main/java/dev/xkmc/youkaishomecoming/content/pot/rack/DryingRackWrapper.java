package dev.xkmc.youkaishomecoming.content.pot.rack;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import java.util.Collections;
import java.util.Iterator;

/**
 * Insertion-only storage of the drying rack: accepts one drying-recipe ingredient at a time into a free slot.
 */
public class DryingRackWrapper extends SnapshotParticipant<DryingRackBlockEntity.Snapshot> implements Storage<ItemVariant> {

	private final DryingRackBlockEntity be;

	public DryingRackWrapper(DryingRackBlockEntity be) {
		this.be = be;
	}

	@Override
	public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(resource, maxAmount);
		if (be.getLevel() == null || maxAmount < 1) return 0;
		var stack = resource.toStack(1);
		var recipe = be.getCookableRecipe(stack);
		if (recipe.isEmpty()) return 0;
		updateSnapshots(transaction);
		if (!be.putFood(stack, recipe.get().value().getCookingTime())) return 0;
		return 1;
	}

	@Override
	public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		return 0;
	}

	@Override
	public boolean supportsExtraction() {
		return false;
	}

	@Override
	public Iterator<StorageView<ItemVariant>> iterator() {
		return Collections.emptyIterator();
	}

	@Override
	protected DryingRackBlockEntity.Snapshot createSnapshot() {
		return be.snapshot();
	}

	@Override
	protected void readSnapshot(DryingRackBlockEntity.Snapshot snapshot) {
		be.restore(snapshot);
	}

	@Override
	protected void onFinalCommit() {
		be.onInventoryChanged();
	}

}
