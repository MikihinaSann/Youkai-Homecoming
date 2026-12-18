package dev.xkmc.youkaishomecoming.content.item.fluid;

import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;

@Environment(EnvType.CLIENT)
public class FluidColorHelper {

	public static int getColor(FluidStack fluidStack) {
		if (YHFluidHandler.of(fluidStack) instanceof IYHFluidItem item) {
			return item.getColor();
		}
		return FluidVariantRendering.getColor(fluidStack.getVariant());
	}

}
