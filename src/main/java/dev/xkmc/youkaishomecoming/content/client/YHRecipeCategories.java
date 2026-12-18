package dev.xkmc.youkaishomecoming.content.client;

import dev.xkmc.youkaishomecoming.init.registrate.YHBlocks;
import io.github.fabricators_of_create.porting_lib.recipe_book_categories.RecipeBookRegistry;
import net.minecraft.client.RecipeBookCategories;

/**
 * Kettle recipes have no recipe book of their own (no recipe book menu uses them), so they are registered to the
 * generic category to keep the client recipe book from logging unknown recipe categories.
 */
public class YHRecipeCategories {

	public static void initClient() {
		RecipeBookRegistry.registerRecipeCategoryFinder(YHBlocks.KETTLE_RT.get(), e -> RecipeBookCategories.UNKNOWN);
	}

}
