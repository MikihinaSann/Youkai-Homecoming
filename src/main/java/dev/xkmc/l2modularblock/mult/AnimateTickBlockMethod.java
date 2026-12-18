// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2modularblock.mult;

import dev.xkmc.l2modularblock.type.MultipleBlockMethod;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public interface AnimateTickBlockMethod extends MultipleBlockMethod {

	@Environment(EnvType.CLIENT)
	void animateTick(BlockState state, Level world, BlockPos pos, RandomSource r);

}
