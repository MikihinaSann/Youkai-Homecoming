// Vendored from L2 libraries (lcy0x1), ported to Fabric
// NeoForge-shaped fluid handler interface backed by Porting-Lib FluidStack.
// Amounts are longs because Porting-Lib FluidStack amounts are longs.
package dev.xkmc.l2core.base.tile;

import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;

public interface IFluidHandler {

	enum FluidAction {
		EXECUTE, SIMULATE;

		public boolean execute() {
			return this == EXECUTE;
		}

		public boolean simulate() {
			return this == SIMULATE;
		}
	}

	int getTanks();

	FluidStack getFluidInTank(int tank);

	long getTankCapacity(int tank);

	boolean isFluidValid(int tank, FluidStack stack);

	long fill(FluidStack resource, FluidAction action);

	FluidStack drain(FluidStack resource, FluidAction action);

	FluidStack drain(long maxDrain, FluidAction action);

}
