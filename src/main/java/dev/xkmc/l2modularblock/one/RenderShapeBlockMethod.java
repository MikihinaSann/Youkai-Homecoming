// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2modularblock.one;

import dev.xkmc.l2modularblock.type.SingletonBlockMethod;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public interface RenderShapeBlockMethod extends SingletonBlockMethod {

	@Environment(EnvType.CLIENT)
	RenderShape getRenderShape(BlockState state);

}
