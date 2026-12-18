package dev.xkmc.youkaishomecoming.init.data;

import dev.xkmc.youkaishomecoming.init.food.YHCrops;
import dev.xkmc.youkaishomecoming.init.registrate.YHEntities;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.GenerationStep;

import java.util.function.Predicate;

/**
 * Fabric replacement of the NeoForge biome modifiers (data/youkaisfeasts/neoforge/biome_modifier).
 * Must run after the entities are registered.
 */
public class YHBiomeModifiers {

	public static void init() {
		addSpawn(YHEntities.LAMPREY.get(), BiomeSelectors.tag(YHBiomeTagsProvider.LAMPREY), 5, 3, 5);
		addSpawn(YHEntities.TUNA.get(), BiomeSelectors.tag(YHBiomeTagsProvider.TUNA), 10, 1, 1);
		addSpawn(YHEntities.CRAB.get(), BiomeSelectors.tag(YHBiomeTagsProvider.CRAB), 10, 1, 2);
		addSpawn(YHEntities.DEER.get(), BiomeSelectors.tag(YHBiomeTagsProvider.DEER), 20, 3, 5);
		addSpawn(YHEntities.BOAR.get(), BiomeSelectors.tag(YHBiomeTagsProvider.BOAR), 20, 2, 3);

		addCrop(YHCrops.SOYBEAN, BiomeSelectors.tag(YHBiomeTagsProvider.SOYBEAN));
		addCrop(YHCrops.REDBEAN, BiomeSelectors.tag(YHBiomeTagsProvider.REDBEAN));
		addCrop(YHCrops.TEA, BiomeSelectors.tag(YHBiomeTagsProvider.TEA));
		addCrop(YHCrops.UDUMBARA, BiomeSelectors.tag(YHBiomeTagsProvider.UDUMBARA));
		addCrop(YHCrops.CUCUMBER, BiomeSelectors.tag(YHBiomeTagsProvider.CUCUMBER));

		// grapes: red grows where grapes grow, unless a black/white variant or no grape at all is wanted there
		addCrop(YHCrops.RED_GRAPE, ctx -> ctx.hasTag(YHBiomeTagsProvider.GRAPE) &&
				!ctx.hasTag(YHBiomeTagsProvider.NO_GRAPE) &&
				!ctx.hasTag(YHBiomeTagsProvider.BLACK_GRAPE) &&
				!ctx.hasTag(YHBiomeTagsProvider.WHITE_GRAPE));
		addCrop(YHCrops.BLACK_GRAPE, ctx -> ctx.hasTag(YHBiomeTagsProvider.GRAPE) &&
				ctx.hasTag(YHBiomeTagsProvider.BLACK_GRAPE) &&
				!ctx.hasTag(YHBiomeTagsProvider.NO_GRAPE));
		addCrop(YHCrops.WHITE_GRAPE, ctx -> ctx.hasTag(YHBiomeTagsProvider.GRAPE) &&
				ctx.hasTag(YHBiomeTagsProvider.WHITE_GRAPE) &&
				!ctx.hasTag(YHBiomeTagsProvider.NO_GRAPE));
	}

	private static void addSpawn(EntityType<?> type, Predicate<BiomeSelectionContext> biomes, int weight, int min, int max) {
		BiomeModifications.addSpawn(biomes, type.getCategory(), type, weight, min, max);
	}

	private static void addCrop(YHCrops crop, Predicate<BiomeSelectionContext> biomes) {
		BiomeModifications.addFeature(biomes, GenerationStep.Decoration.VEGETAL_DECORATION, crop.getPlacementKey());
	}

}
