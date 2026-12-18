package dev.xkmc.youkaishomecoming.content.block.plant;

import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.registry.ModBlocks;

/**
 * Replacement for NeoForge's {@code BlockState#canSustainPlant}, which does not exist on Fabric:
 * farmland (including rich soil farmland) and rich soil sustain crops.
 */
public class CropSoil {

	public static boolean sustains(BlockState soil) {
		return soil.getBlock() instanceof FarmBlock || soil.is(ModBlocks.RICH_SOIL.get());
	}

}
