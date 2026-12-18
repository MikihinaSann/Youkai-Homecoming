package dev.xkmc.youkaishomecoming.content.pot.base;

import dev.xkmc.l2core.base.tile.BaseTank;
import dev.xkmc.l2core.base.tile.IFluidHandler;
import dev.xkmc.youkaishomecoming.compat.create.CreateFillingTest;
import dev.xkmc.youkaishomecoming.content.item.fluid.SakeBottleItem;
import dev.xkmc.youkaishomecoming.content.item.fluid.SlipBottleItem;
import dev.xkmc.youkaishomecoming.content.item.fluid.YHFluid;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.util.FluidUnits;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public interface FluidItemTile {

	static ItemInteractionResult addFluidOrItem(FluidItemTile be, ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		FluidStack fluid = be.getFluidHandler().getFluidInTank(0);
		boolean hasFluid = false;
		// take YH fluids
		if (fluid.getFluid() instanceof YHFluid sake) {
			if (fluid.getAmount() >= sake.type.amount() && stack.is(sake.type.getContainer())) {
				if (level instanceof ServerLevel sl) {
					be.getFluidHandler().drain(sake.type.amount(), IFluidHandler.FluidAction.EXECUTE);
					player.getInventory().placeItemBackInInventory(sake.type.asStack(1));
					if (!player.isCreative()) {
						stack.shrink(1);
					}
					sl.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7f, 1);
				}
				return ItemInteractionResult.SUCCESS;
			}
			hasFluid = true;
		}
		var mapped = YoukaisHomecoming.FLUID_MAP.getMerged().simpleFluidItems.get(fluid.getFluid());
		if (mapped != null) {
			var cont = mapped.item().getDefaultInstance().getRecipeRemainder();
			if (!cont.isEmpty() && fluid.getAmount() >= mapped.amount()) {
				if (ItemStack.isSameItemSameComponents(stack, cont)) {
					if (level instanceof ServerLevel sl) {
						be.getFluidHandler().drain(mapped.amount(), IFluidHandler.FluidAction.EXECUTE);
						player.getInventory().placeItemBackInInventory(mapped.item().getDefaultInstance());
						if (!player.isCreative()) {
							stack.shrink(1);
						}
						sl.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7f, 1);
					}
					return ItemInteractionResult.SUCCESS;
				}
			}
		}
		// take fluid in create sense
		var fillOpt = CreateFillingTest.test(level, fluid, stack);
		if (fillOpt.isPresent()) {
			if (level instanceof ServerLevel sl) {
				ItemStack ans = fillOpt.get().result().get();
				player.getInventory().placeItemBackInInventory(ans);
				sl.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7f, 1);
				be.notifyTile();
			}
			return ItemInteractionResult.SUCCESS;
		}
		// fill or take fluid via YH items
		if (!hasFluid || stack.getItem() instanceof SlipBottleItem || stack.getItem() instanceof SakeBottleItem) {
			Storage<FluidVariant> opt = FluidStorage.ITEM.find(stack, ContainerItemContext.forPlayerInteraction(player, hand));
			if (opt != null) {
				if ((level instanceof ServerLevel sl) && FluidStorageUtil.interactWithFluidStorage(be.getFluidHandler(), player, hand)) {
					be.notifyTile();
					sl.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7f, 1);
					return ItemInteractionResult.SUCCESS;
				} else {
					return ItemInteractionResult.CONSUME;
				}
			}
		}
		var rev = YoukaisHomecoming.FLUID_MAP.getMerged().reverseMap.get(stack.getItem());
		if (rev != null) {
			var data = YoukaisHomecoming.FLUID_MAP.getMerged().simpleFluidItems.get(rev);
			var attempt = be.getFluidHandler().fill(new FluidStack(rev, data.amount()), IFluidHandler.FluidAction.SIMULATE);
			if (attempt > 0) {
				if (level instanceof ServerLevel sl) {
					be.getFluidHandler().fill(new FluidStack(rev, data.amount()), IFluidHandler.FluidAction.EXECUTE);
					if (!player.isCreative()) {
						var cont = stack.getRecipeRemainder();
						stack.shrink(1);
						if (!cont.isEmpty())
							player.getInventory().placeItemBackInInventory(cont);
					}
					sl.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7f, 1);
				}
				return ItemInteractionResult.SUCCESS;
			}
		}
		// fill water from bottle
		if (stack.is(Items.POTION)) {
			var potion = stack.get(DataComponents.POTION_CONTENTS);
			if (potion != null && potion.is(Potions.WATER)) {
				long water = FluidUnits.mb(250);
				var attempt = be.getFluidHandler().fill(new FluidStack(Fluids.WATER, water), IFluidHandler.FluidAction.SIMULATE);
				if (attempt == water) {
					if (level instanceof ServerLevel sl) {
						be.getFluidHandler().fill(new FluidStack(Fluids.WATER, water), IFluidHandler.FluidAction.EXECUTE);
						if (!player.isCreative()) {
							stack.shrink(1);
							player.getInventory().placeItemBackInInventory(Items.GLASS_BOTTLE.getDefaultInstance());
						}
						sl.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7f, 1);
					}
					return ItemInteractionResult.SUCCESS;
				}
			}
		}
		return addItem(be, stack, level, pos);
	}

	static ItemInteractionResult addItem(FluidItemTile be, ItemStack stack, Level level, BlockPos pos) {
		ItemStack copy = stack.copyWithCount(1);
		if (be.getItemHandler().canAddItem(copy)) {
			if (level instanceof ServerLevel sl) {
				ItemStack remain = be.getItemHandler().addItem(copy);
				if (remain.isEmpty()) {
					stack.shrink(1);
					be.notifyTile();
					sl.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7f, 1);
				}
			}
			return ItemInteractionResult.SUCCESS;
		}
		return ItemInteractionResult.CONSUME;
	}

	BaseTank getFluidHandler();

	SimpleContainer getItemHandler();

	void notifyTile();

	default @Nullable Storage<FluidVariant> getFluidCap(@Nullable Direction dir) {
		return getFluidHandler();
	}


}
