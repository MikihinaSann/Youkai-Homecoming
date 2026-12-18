package dev.xkmc.youkaishomecoming.init;

import dev.xkmc.youkaishomecoming.content.client.CamelliaHeadDeco;
import dev.xkmc.youkaishomecoming.content.client.CamelliaHeadLayer;
import dev.xkmc.youkaishomecoming.content.client.YHRecipeCategories;
import dev.xkmc.youkaishomecoming.content.entity.boar.BoarModel;
import dev.xkmc.youkaishomecoming.content.entity.boar.BoarModelData;
import dev.xkmc.youkaishomecoming.content.entity.crab.CrabModel;
import dev.xkmc.youkaishomecoming.content.entity.crab.CrabModelData;
import dev.xkmc.youkaishomecoming.content.entity.deer.DeerModel;
import dev.xkmc.youkaishomecoming.content.entity.deer.DeerModelData;
import dev.xkmc.youkaishomecoming.content.entity.lampery.LampreyModel;
import dev.xkmc.youkaishomecoming.content.entity.tuna.TunaModel;
import dev.xkmc.youkaishomecoming.content.item.fluid.BottleTexture;
import dev.xkmc.youkaishomecoming.content.item.fluid.SlipBottleItem;
import dev.xkmc.youkaishomecoming.content.pot.overlay.TileInfoDisplay;
import dev.xkmc.youkaishomecoming.events.ClientEventHandlers;
import dev.xkmc.youkaishomecoming.init.registrate.YHItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;

/**
 * Fabric client entrypoint. Every client concern has its own clearly marked method;
 * add new client hooks as a new method and a call in {@link #onInitializeClient()}.
 */
@Environment(EnvType.CLIENT)
public class YHClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		registerItemProperties();
		registerLayerDefinitions();
		registerWingsLayer();
		// client hooks exposed by other slices
		TileInfoDisplay.initClient();
		YHRecipeCategories.initClient();
		ClientEventHandlers.initClient();
	}

	/**
	 * Item model predicates.
	 */
	private static void registerItemProperties() {
		ItemProperties.register(YHItems.SAKE_BOTTLE.get(), YoukaisHomecoming.loc("slip"),
				(stack, level, user, index) -> SlipBottleItem.texture(stack));
		ItemProperties.register(YHItems.SAKE_BOTTLE.get(), YoukaisHomecoming.loc("bottle"),
				(stack, level, user, index) -> BottleTexture.texture(stack));
	}

	/**
	 * Entity model layer definitions.
	 */
	private static void registerLayerDefinitions() {
		EntityModelLayerRegistry.registerModelLayer(CamelliaHeadDeco.LAYER_LOCATION, CamelliaHeadDeco::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(LampreyModel.LAYER_LOCATION, LampreyModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(TunaModel.LAYER_LOCATION, TunaModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(DeerModel.LAYER_LOCATION, DeerModelData::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(BoarModel.LAYER_LOCATION, BoarModelData::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(CrabModel.LAYER_LOCATION, CrabModelData::createBodyLayer);
	}

	/**
	 * Adds the camellia head layer to every living entity renderer (players included) with a humanoid model.
	 */
	private static void registerWingsLayer() {
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
			if (renderer.getModel() instanceof HumanoidModel<?>) {
				addLayer(renderer, helper, ctx.getModelSet());
			}
		});
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void addLayer(LivingEntityRenderer renderer, LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper helper, EntityModelSet models) {
		helper.register(new CamelliaHeadLayer(renderer, models));
	}

}
