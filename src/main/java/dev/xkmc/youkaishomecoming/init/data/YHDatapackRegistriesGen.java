package dev.xkmc.youkaishomecoming.init.data;

import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.init.food.YHCrops;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

import java.util.concurrent.CompletableFuture;

/**
 * Worldgen datapack entries of this mod (biomes, configured and placed features).
 * {@link #addBootstraps} feeds them to the datagen registry lookup, and this provider writes them to json.
 * Biome modifiers are applied in code on Fabric, see {@link YHBiomeModifiers}.
 */
public class YHDatapackRegistriesGen extends FabricDynamicRegistryProvider {

	public static void addBootstraps(RegistrySetBuilder builder) {
		builder.add(Registries.BIOME, YHBiomes::registerBiomes);
		builder.add(Registries.CONFIGURED_FEATURE, ctx -> {
			for (var e : YHCrops.values()) {
				e.registerConfigs(ctx);
			}
		});
		builder.add(Registries.PLACED_FEATURE, ctx -> {
			for (var e : YHCrops.values()) {
				e.registerPlacements(ctx);
			}
			YHBiomes.registerPlacements(ctx);
		});
	}

	public YHDatapackRegistriesGen(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void configure(HolderLookup.Provider registries, Entries entries) {
		addOwn(registries, entries, Registries.CONFIGURED_FEATURE);
		addOwn(registries, entries, Registries.PLACED_FEATURE);
		addOwn(registries, entries, Registries.BIOME);
	}

	private static <T> void addOwn(HolderLookup.Provider registries, Entries entries, ResourceKey<? extends Registry<T>> key) {
		var lookup = registries.lookupOrThrow(key);
		lookup.listElementIds()
				.filter(e -> e.location().getNamespace().equals(YoukaisHomecoming.MODID))
				.forEach(e -> entries.add(lookup, e));
	}

	@Override
	public String getName() {
		return "Youkai's Feasts worldgen entries";
	}

}
