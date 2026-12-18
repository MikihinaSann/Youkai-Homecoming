package dev.xkmc.youkaishomecoming.content.pot.tank;

import dev.xkmc.l2core.base.tile.BaseBlockEntity;
import dev.xkmc.l2modularblock.tile_api.TickableBlockEntity;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.youkaishomecoming.content.pot.kettle.KettleBlockEntity;
import dev.xkmc.youkaishomecoming.util.FluidUnits;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

@SerialClass
public class CopperFaucetBlockEntity extends BaseBlockEntity implements TickableBlockEntity {

	@SerialField
	protected FluidStack cache = FluidStack.EMPTY;

	public CopperFaucetBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public boolean activate() {
		var level = getLevel();
		if (level == null) return false;
		Direction attached = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
		var srcPos = getBlockPos().relative(attached.getOpposite());
		var dstPos = getBlockPos().below();
		var src = level.getBlockEntity(srcPos);
		var dst = level.getBlockEntity(dstPos);
		if (src == null || dst == null)
			return false;
		if (src instanceof CopperTankBlockEntity tank && dst instanceof KettleBlockEntity kettle) {
			if (!activateHeat(tank, kettle)) return false;
		}
		var fsrc = FluidStorage.SIDED.find(level, srcPos, attached);
		var fdst = FluidStorage.SIDED.find(level, dstPos, Direction.UP);
		if (fsrc == null || fdst == null)
			return false;
		level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(BlockStateProperties.OPEN, true));
		return true;
	}

	private boolean activateHeat(CopperTankBlockEntity tank, KettleBlockEntity kettle) {
		return tank.getHeat() >= 50;
	}

	@Override
	public void tick() {
		if (level == null || level.isClientSide) return;
		if (getBlockState().getValue(BlockStateProperties.OPEN)) {
			if (!tryTransfer()) {
				cache = FluidStack.EMPTY;
				sync();
				level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(BlockStateProperties.OPEN, false));
			}
		}
	}

	private boolean tryTransfer() {
		var level = getLevel();
		if (level == null) return false;
		Direction attached = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
		var srcPos = getBlockPos().relative(attached.getOpposite());
		var dstPos = getBlockPos().below();
		var src = level.getBlockEntity(srcPos);
		var dst = level.getBlockEntity(dstPos);
		if (src == null || dst == null)
			return false;
		if (src instanceof CopperTankBlockEntity tank && dst instanceof KettleBlockEntity kettle) {
			if (!activateHeat(tank, kettle)) return false;
			kettle.prepareforHotWater(50);
		}
		var fsrc = FluidStorage.SIDED.find(level, srcPos, attached);
		var fdst = FluidStorage.SIDED.find(level, dstPos, Direction.UP);
		if (fsrc == null || fdst == null)
			return false;
		// simulate: what can the source give, and how much of it fits into the destination
		var sdrain = simulateExtract(fsrc);
		if (sdrain == null)
			return false;
		long fill;
		try (Transaction t = Transaction.openOuter()) {
			fill = fdst.insert(sdrain.resource(), sdrain.amount(), t);
		}
		if (fill <= 0)
			return false;
		long amount;
		try (Transaction t = Transaction.openOuter()) {
			long drained = fsrc.extract(sdrain.resource(), fill, t);
			if (drained != fill || fdst.insert(sdrain.resource(), drained, t) != drained)
				return false;
			amount = drained;
			t.commit();
		}
		cache = new FluidStack(sdrain.resource(), amount);
		sync();
		if (src instanceof CopperTankBlockEntity tank && dst instanceof KettleBlockEntity kettle) {
			int consume = tank.consumeHeat((int) FluidUnits.toMb(amount));
			if (consume > 0) {
				kettle.heatUp(consume);
			}
		}
		return true;
	}

	private static @Nullable ResourceAmount<FluidVariant> simulateExtract(Storage<FluidVariant> storage) {
		try (Transaction t = Transaction.openOuter()) {
			var ans = StorageUtil.extractAny(storage, FluidUnits.mb(50), t);
			return ans == null || ans.amount() <= 0 ? null : ans;
		}
	}

}
