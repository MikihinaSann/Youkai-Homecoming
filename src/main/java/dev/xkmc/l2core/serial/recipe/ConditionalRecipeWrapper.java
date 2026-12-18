// Vendored from L2 libraries (lcy0x1), ported to Fabric
// Uses Fabric resource conditions: generated recipes carry fabric:load_conditions,
// matching what NeoForge's conditional recipes did with neoforge:conditions.
package dev.xkmc.l2core.serial.recipe;

import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.fabric.impl.datagen.FabricDataGenHelper;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

public record ConditionalRecipeWrapper(RecipeOutput pvd, ResourceCondition... conditions) implements RecipeOutput {

	public static RecipeOutput mod(RecipeOutput pvd, String... modid) {
		return new ConditionalRecipeWrapper(pvd, ResourceConditions.allModsLoaded(modid));
	}

	public static RecipeOutput of(RecipeOutput pvd, ResourceCondition... cond) {
		return new ConditionalRecipeWrapper(pvd, cond);
	}

	@Override
	public Advancement.Builder advancement() {
		return pvd.advancement();
	}

	@Override
	public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement) {
		if (conditions.length > 0) {
			FabricDataGenHelper.addConditions(recipe, conditions);
		}
		pvd.accept(id, recipe, advancement);
	}

}
