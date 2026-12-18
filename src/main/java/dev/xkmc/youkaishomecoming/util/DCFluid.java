package dev.xkmc.youkaishomecoming.util;

import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;

/**
 * Immutable data component wrapper of a fluid stack. Porting-Lib's FluidStack has identity equality,
 * so equality is defined here on fluid, amount and components, which item stacking and
 * Fabric's ItemVariant comparisons rely on.
 */
public final class DCFluid {
	private final FluidStack stack;
	private final int hashCode;

	public DCFluid(FluidStack stack) {
		this.stack = stack;
		this.hashCode = 31 * FluidStack.hashFluidAndComponents(stack) + Long.hashCode(stack.getAmount());
	}

	public FluidStack stack() {
		return this.stack;
	}

	@Override
	public int hashCode() {
		return this.hashCode;
	}

	@Override
	public boolean equals(Object obj) {
		if (obj instanceof DCFluid s) {
			return this.hashCode == s.hashCode && FluidStack.matches(this.stack, s.stack);
		}
		return false;
	}
}
