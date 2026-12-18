package dev.xkmc.youkaishomecoming.compat.create;

import com.simibubi.create.content.fluids.spout.FillingBySpout;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Lets a YH fluid container be emptied into any item Create's spout can fill.
 * Create classes are only touched from {@link Impl}, which is loaded only when Create is present.
 */
public record CreateFillingTest(Supplier<ItemStack> result, long amount) {

	private static final String CREATE = "create";

	/**
	 * @param fluid the tank's own fluid stack; executing {@link #result()} shrinks it by {@link #amount()}
	 *              and shrinks {@code bottle} by one, exactly like the spout does.
	 */
	public static Optional<CreateFillingTest> test(Level level, FluidStack fluid, ItemStack bottle) {
		if (!FabricLoader.getInstance().isModLoaded(CREATE)) return Optional.empty();
		if (fluid.isEmpty() || bottle.isEmpty()) return Optional.empty();
		return Impl.test(level, fluid, bottle);
	}

	private static final class Impl {

		private static Optional<CreateFillingTest> test(Level level, FluidStack fluid, ItemStack bottle) {
			var cont = bottle.copyWithCount(1);
			if (!FillingBySpout.canItemBeFilled(level, cont)) return Optional.empty();
			long amount = FillingBySpout.getRequiredAmountForItem(level, cont, toCreate(fluid));
			if (amount <= 0 || amount > fluid.getAmount()) return Optional.empty();
			return Optional.of(new CreateFillingTest(() -> {
				ItemStack ans = FillingBySpout.fillItem(level, amount, bottle, toCreate(fluid));
				fluid.shrink(amount);
				return ans;
			}, amount));
		}

		private static com.simibubi.create.infrastructure.fabric.transfer.fluid.FluidStack toCreate(FluidStack stack) {
			return new com.simibubi.create.infrastructure.fabric.transfer.fluid.FluidStack(stack.getVariant(), stack.getAmount());
		}

	}

}
