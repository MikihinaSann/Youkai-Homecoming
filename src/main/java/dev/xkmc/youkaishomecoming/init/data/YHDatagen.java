package dev.xkmc.youkaishomecoming.init.data;

import com.tterrag.registrate.providers.ProviderType;
import dev.xkmc.youkaishomecoming.content.pot.table.item.TableItemManager;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.init.loot.YHLootGen;
import io.github.fabricators_of_create.porting_lib.data.ExistingFileHelper;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.RegistrySetBuilder;

public class YHDatagen implements DataGeneratorEntrypoint {

	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		ExistingFileHelper helper = ExistingFileHelper.withResourcesFromArg();
		FabricDataGenerator.Pack pack = generator.createPack();
		var reg = YoukaisHomecoming.REGISTRATE;

		// registrate data generators must be added before its root provider is set up
		TableItemManager.prepareData();
		reg.addDataGenerator(ProviderType.BLOCK_TAGS, YHTagGen::onBlockTagGen);
		reg.addDataGenerator(ProviderType.ITEM_TAGS, YHTagGen::onItemTagGen);
		reg.addDataGenerator(ProviderType.ENTITY_TAGS, YHTagGen::onEntityTagGen);
		reg.addDataGenerator(ProviderType.RECIPE, YHRecipeGen::genRecipes);
		reg.addDataGenerator(ProviderType.LANG, YHLangData::genLang);
		reg.addDataGenerator(ProviderType.LOOT, YHLootGen::genLoot);
		reg.addDataGenerator(ProviderType.ADVANCEMENT, YHAdvGen::genAdv);
		reg.addDataGenerator(YHBiomeTagsProvider.TYPE, YHBiomeTagsProvider::genTag);
		reg.setupDatagen(pack, helper);

		pack.addProvider(YHConfigGen::new);
		pack.addProvider((FabricDataOutput output) -> new AdditionalModelProvider(output, YoukaisHomecoming.MODID));
		pack.addProvider(YHDatapackRegistriesGen::new);
	}

	@Override
	public void buildRegistry(RegistrySetBuilder registryBuilder) {
		YHDatapackRegistriesGen.addBootstraps(registryBuilder);
	}

}
