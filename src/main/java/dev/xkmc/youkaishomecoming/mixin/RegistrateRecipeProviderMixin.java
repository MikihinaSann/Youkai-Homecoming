package dev.xkmc.youkaishomecoming.mixin;

import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;

import java.util.concurrent.CompletableFuture;

/**
 * Registrate Refabricated's recipe provider is both a FabricRecipeProvider (protected getRecipeIdentifier) and a
 * RecipeOutput; Fabric API's datagen mixins call getRecipeIdentifier on the output through the RecipeOutput side
 * and fail with IllegalAccessError for every vanilla recipe builder saved to it. Widening the override fixes it.
 * Only ever loaded while running data generation.
 */
@Mixin(RegistrateRecipeProvider.class)
public abstract class RegistrateRecipeProviderMixin extends FabricRecipeProvider {

	private RegistrateRecipeProviderMixin(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
		super(output, lookup);
	}

	@Override
	public ResourceLocation getRecipeIdentifier(ResourceLocation id) {
		return super.getRecipeIdentifier(id);
	}

}
