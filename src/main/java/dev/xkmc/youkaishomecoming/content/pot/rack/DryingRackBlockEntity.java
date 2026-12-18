package dev.xkmc.youkaishomecoming.content.pot.rack;

import dev.xkmc.youkaishomecoming.init.registrate.YHBlocks;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.block.entity.SyncedBlockEntity;
import vectorwing.farmersdelight.refabricated.inventory.ItemStackHandler;

import java.util.Optional;

public class DryingRackBlockEntity extends SyncedBlockEntity {

	private static final int NUM_SLOTS = 4;

	/**
	 * Complete state of the rack at one moment, used to roll back failed transfer transactions.
	 */
	record Snapshot(ItemStack[] stacks, int[] progress, int[] time) {
	}

	private final ItemStackHandler items = new ItemStackHandler(NUM_SLOTS);
	private final DryingRackWrapper handler = new DryingRackWrapper(this);
	private final int[] cookingProgress = new int[NUM_SLOTS];
	private final int[] cookingTime = new int[NUM_SLOTS];
	private final RecipeManager.CachedCheck<SingleRecipeInput, DryingRackRecipe> quickCheck = RecipeManager.createCheck(YHBlocks.RACK_RT.get());

	public static void register() {
		ItemStorage.SIDED.registerForBlockEntity((be, dir) -> be.getItemCap(dir), YHBlocks.RACK_BE.get());
	}

	public DryingRackBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public static void cookTick(Level level, BlockPos pos, BlockState state, DryingRackBlockEntity be) {
		if (!level.canSeeSky(pos)) return;
		if (!level.isDay()) return;
		if (level.isRainingAt(pos)) return;
		be.cookTick();
	}

	private void cookTick() {
		if (level == null) return;
		BlockPos pos = getBlockPos();
		for (int i = 0; i < items.getSlotCount(); ++i) {
			ItemStack itemstack = items.getStackInSlot(i);
			if (!itemstack.isEmpty()) {
				cookingProgress[i]++;
				if (cookingProgress[i] >= cookingTime[i]) {
					SingleRecipeInput container = new SingleRecipeInput(itemstack);
					ItemStack result = quickCheck.getRecipeFor(container, level)
							.map((r) -> r.value().assemble(container, level.registryAccess())).orElse(itemstack);
					if (result.isItemEnabled(level.enabledFeatures())) {
						Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), result);
						items.setStackInSlot(i, ItemStack.EMPTY);
						inventoryChanged();
						level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(getBlockState()));
					}
				}
			}
		}
	}

	private NonNullList<ItemStack> copyStacks() {
		NonNullList<ItemStack> list = NonNullList.withSize(NUM_SLOTS, ItemStack.EMPTY);
		for (int i = 0; i < NUM_SLOTS; i++) {
			list.set(i, items.getStackInSlot(i));
		}
		return list;
	}

	/**
	 * Drops every stored item at the given position (used when the block is removed).
	 */
	public void dropContents(Level level, BlockPos pos) {
		Containers.dropContents(level, pos, copyStacks());
	}

	@Override
	protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pvd) {
		super.loadAdditional(pTag, pvd);
		NonNullList<ItemStack> list = NonNullList.withSize(NUM_SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(pTag, list, pvd);
		for (int i = 0; i < NUM_SLOTS; i++) {
			items.setStackInSlot(i, list.get(i));
		}
		if (pTag.contains("CookingTimes", 11)) {
			int[] times = pTag.getIntArray("CookingTimes");
			System.arraycopy(times, 0, cookingProgress, 0, Math.min(cookingTime.length, times.length));
		}

		if (pTag.contains("CookingTotalTimes", 11)) {
			int[] times = pTag.getIntArray("CookingTotalTimes");
			System.arraycopy(times, 0, cookingTime, 0, Math.min(cookingTime.length, times.length));
		}

	}

	@Override
	protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pvd) {
		ContainerHelper.saveAllItems(pTag, copyStacks(), true, pvd);
		pTag.putIntArray("CookingTimes", cookingProgress);
		pTag.putIntArray("CookingTotalTimes", cookingTime);
	}

	public CompoundTag getUpdateTag(HolderLookup.Provider pvd) {
		CompoundTag compoundtag = new CompoundTag();
		ContainerHelper.saveAllItems(compoundtag, copyStacks(), true, pvd);
		return compoundtag;
	}

	public Optional<RecipeHolder<DryingRackRecipe>> getCookableRecipe(ItemStack pStack) {
		assert level != null;
		for (int i = 0; i < NUM_SLOTS; i++) {
			if (items.getStackInSlot(i).isEmpty()) {
				return quickCheck.getRecipeFor(new SingleRecipeInput(pStack), level);
			}
		}
		return Optional.empty();
	}

	public boolean placeFood(ItemStack stack, int time) {
		if (!putFood(stack.split(1), time)) return false;
		inventoryChanged();
		return true;
	}

	/**
	 * Puts the item into the first free slot without notifying anyone, returns false if the rack is full.
	 */
	boolean putFood(ItemStack single, int time) {
		for (int i = 0; i < NUM_SLOTS; ++i) {
			if (items.getStackInSlot(i).isEmpty()) {
				cookingTime[i] = time;
				cookingProgress[i] = 0;
				items.setStackInSlot(i, single);
				return true;
			}
		}
		return false;
	}

	Snapshot snapshot() {
		ItemStack[] stacks = new ItemStack[NUM_SLOTS];
		for (int i = 0; i < NUM_SLOTS; i++) {
			stacks[i] = items.getStackInSlot(i);
		}
		return new Snapshot(stacks, cookingProgress.clone(), cookingTime.clone());
	}

	void restore(Snapshot snapshot) {
		for (int i = 0; i < NUM_SLOTS; i++) {
			items.setStackInSlot(i, snapshot.stacks()[i]);
		}
		System.arraycopy(snapshot.progress(), 0, cookingProgress, 0, NUM_SLOTS);
		System.arraycopy(snapshot.time(), 0, cookingTime, 0, NUM_SLOTS);
	}

	void onInventoryChanged() {
		inventoryChanged();
	}

	public ItemStackHandler getInventory() {
		return items;
	}

	/**
	 * Stored item in the given slot, for rendering.
	 */
	public ItemStack getItem(int slot) {
		return items.getStackInSlot(slot);
	}

	public int getSlots() {
		return NUM_SLOTS;
	}

	public @Nullable Storage<ItemVariant> getItemCap(@Nullable Direction dir) {
		if (dir == Direction.DOWN) return null;
		return handler;
	}
}
