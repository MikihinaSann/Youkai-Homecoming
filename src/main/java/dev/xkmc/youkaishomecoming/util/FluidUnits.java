package dev.xkmc.youkaishomecoming.util;

/**
 * Fluid amounts on Fabric are counted in droplets (Fabric Transfer API: 81000 per bucket), unlike NeoForge's
 * millibuckets. All fluid amounts inside the mod (FluidStack, FluidTank, recipes, data) are droplets;
 * use {@link #mb(long)} wherever the NeoForge code wrote a millibucket literal.
 */
public final class FluidUnits {

	public static final long MB = 81;
	public static final long BUCKET = 1000 * MB;

	/** millibuckets to droplets */
	public static long mb(long millibuckets) {
		return millibuckets * MB;
	}

	/** droplets to whole millibuckets (rounded down) */
	public static long toMb(long droplets) {
		return droplets / MB;
	}

	private FluidUnits() {
	}

}
