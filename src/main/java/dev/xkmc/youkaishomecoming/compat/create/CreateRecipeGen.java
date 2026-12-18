package dev.xkmc.youkaishomecoming.compat.create;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.Create;
import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.kinetics.mixer.MixingRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.fluid.SizedFluidIngredient;
import com.simibubi.create.infrastructure.fabric.transfer.fluid.FluidStack;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import dev.xkmc.l2core.serial.recipe.ConditionalRecipeWrapper;
import dev.xkmc.youkaishomecoming.content.item.fluid.BottledDrinkSet;
import dev.xkmc.youkaishomecoming.content.item.fluid.IYHFluidHolder;
import dev.xkmc.youkaishomecoming.init.data.TagRef;
import dev.xkmc.youkaishomecoming.init.data.YHTagGen;
import dev.xkmc.youkaishomecoming.init.food.YHDrink;
import dev.xkmc.youkaishomecoming.init.food.YHFood;
import dev.xkmc.youkaishomecoming.init.registrate.YHItems;
import dev.xkmc.youkaishomecoming.util.FluidUnits;
import io.github.fabricators_of_create.porting_lib.tags.Tags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Create recipes for YH fluids (datagen only). Fluid amounts are droplets, like every fluid amount in this mod.
 * The generated recipes carry a {@code fabric:load_conditions} mods-loaded condition on {@code create}.
 * Datagen must run with Create on the runtime classpath, since the recipe serializers are Create's.
 */
public class CreateRecipeGen {

	public static void onRecipeGen(RegistrateRecipeProvider pvd) {
		var out = ConditionalRecipeWrapper.mod(pvd, Create.ID);
		for (var e : YHDrink.values()) {
			bottles(pvd, e);
		}
		bottles(pvd, YHItems.SOY_SAUCE_BOTTLE);
		bottles(pvd, YHItems.MAYONNAISE);
		bottles(pvd, YHItems.CREAM);

		mixing(YHItems.CREAM.item().getId())
				.withFluidIngredients(SizedFluidIngredient.of(Tags.Fluids.MILK, FluidUnits.BUCKET))
				.require(YHTagGen.ICE)
				.output(new FluidStack(YHItems.CREAM.source(), FluidUnits.mb(250)))
				.build(out);

		mixing(YHItems.MAYONNAISE.item().getId())
				.require(YHTagGen.BUTTER)
				.require(TagRef.EGGS)
				.require(Items.SUGAR)
				.output(new FluidStack(YHItems.MAYONNAISE.source(), FluidUnits.mb(500)))
				.build(out);

		mixing(YHFood.BUTTER.item.getId())
				.withFluidIngredients(SizedFluidIngredient.of(YHItems.CREAM.source(), FluidUnits.mb(500)))
				.requiresHeat(HeatCondition.HEATED)
				.output(YHFood.BUTTER.item)
				.build(out);

	}

	private static void bottles(RegistrateRecipeProvider pvd, IYHFluidHolder sake) {
		var out = ConditionalRecipeWrapper.mod(pvd, Create.ID);
		filling(sake.item().getId())
				.withFluidIngredients(SizedFluidIngredient.of(sake.source(), sake.amount()))
				.withItemIngredients(Ingredient.of(sake.getContainer()))
				.output(sake.item())
				.build(out);

		emptying(sake.item().getId().withSuffix("_emptying"))
				.withItemIngredients(Ingredient.of(sake.item()))
				.output(sake.getContainer())
				.output(new FluidStack(sake.source(), sake.amount()))
				.build(out);

		if (sake.bottleSet() instanceof BottledDrinkSet set) {
			filling(set.bottle.getId())
					.withFluidIngredients(SizedFluidIngredient.of(sake.source(), FluidUnits.BUCKET))
					.withItemIngredients(Ingredient.of(YHItems.SAKE_BOTTLE))
					.output(set.bottle)
					.build(out);

			emptying(set.bottle.getId().withSuffix("_emptying"))
					.withItemIngredients(Ingredient.of(set.bottle))
					.output(YHItems.SAKE_BOTTLE)
					.output(new FluidStack(sake.source(), FluidUnits.BUCKET))
					.build(out);
		}
	}

	private static StandardProcessingRecipe.Builder<FillingRecipe> filling(ResourceLocation id) {
		StandardProcessingRecipe.Serializer<FillingRecipe> ser = AllRecipeTypes.FILLING.getSerializer();
		return new StandardProcessingRecipe.Builder<>(ser.factory(), id);
	}

	private static StandardProcessingRecipe.Builder<EmptyingRecipe> emptying(ResourceLocation id) {
		StandardProcessingRecipe.Serializer<EmptyingRecipe> ser = AllRecipeTypes.EMPTYING.getSerializer();
		return new StandardProcessingRecipe.Builder<>(ser.factory(), id);
	}

	private static StandardProcessingRecipe.Builder<MixingRecipe> mixing(ResourceLocation id) {
		StandardProcessingRecipe.Serializer<MixingRecipe> ser = AllRecipeTypes.MIXING.getSerializer();
		return new StandardProcessingRecipe.Builder<>(ser.factory(), id);
	}

}
