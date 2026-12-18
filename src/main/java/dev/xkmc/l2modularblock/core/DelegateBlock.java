// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2modularblock.core;

import dev.xkmc.l2modularblock.one.BlockEntityBlockMethod;
import dev.xkmc.l2modularblock.type.BlockMethod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class DelegateBlock extends Block {

	public static DelegateBlock newBaseBlock(BlockBehaviour.Properties p, BlockMethod... impl) {
		for (BlockMethod m : impl) {
			if (m instanceof BlockEntityBlockMethod<?>) {
				return new DelegateEntityBlockImpl(p, impl);
			}
		}
		return new DelegateBlockImpl(p, impl);
	}

	protected DelegateBlock(Properties props) {
		super(props);
	}

}