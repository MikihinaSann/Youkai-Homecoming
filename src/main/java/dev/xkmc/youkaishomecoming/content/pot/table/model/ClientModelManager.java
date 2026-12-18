package dev.xkmc.youkaishomecoming.content.pot.table.model;

import com.google.gson.*;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import io.github.fabricators_of_create.porting_lib.models.generators.ItemModelBuilder;
import io.github.fabricators_of_create.porting_lib.models.generators.ModelFile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Environment(EnvType.CLIENT)
public class ClientModelManager extends ModelHolderManager {

	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().setLenient().create();

	public ClientModelManager(L2Registrate reg) {
		super(reg);
		reg.addDataGenerator(ProviderType.ITEM_MODEL, this::genModel);
		PreparableModelLoadingPlugin.register(ClientModelManager::loadAdditionalModels,
				(list, ctx) -> ctx.addModels(list));
	}

	private void genModel(RegistrateItemModelProvider pvd) {
		var wrapped = new Provider(pvd);
		for (var e : models) {
			e.build(wrapped);
		}
	}

	public JsonObject genModelList() {
		JsonObject ans = new JsonObject();
		JsonArray arr = new JsonArray();
		ans.add("entries", arr);
		for (var e : models) {
			for (var x : e.allModels()) {
				arr.add(x.toString());
			}
		}
		return ans;
	}

	private static CompletableFuture<List<ResourceLocation>> loadAdditionalModels(ResourceManager manager, Executor executor) {
		return CompletableFuture.supplyAsync(() -> {
			var index = YoukaisHomecoming.loc("additional_models.json");
			List<ResourceLocation> list = new ArrayList<>();
			var files = manager.getResourceStack(index);
			for (Resource file : files) {
				try (Reader reader = new BufferedReader(new InputStreamReader(file.open(), StandardCharsets.UTF_8))) {
					JsonObject obj = GsonHelper.fromJson(GSON, reader, JsonObject.class);
					JsonArray entryList = obj.get("entries").getAsJsonArray();
					for (JsonElement entry : entryList) {
						ResourceLocation loc = ResourceLocation.tryParse(entry.getAsString());
						if (loc == null) {
							YoukaisHomecoming.LOGGER.error("Couldn't parse model name " + entry.getAsString());
							continue;
						}
						list.remove(loc);
						list.add(loc);
					}
				} catch (RuntimeException | IOException e) {
					YoukaisHomecoming.LOGGER.error("Couldn't read global additional model list {} in data pack {}", index, file.sourcePackId(), e);
				}
			}
			return list;
		}, executor);
	}

	private static class Provider implements TableModelProvider {

		private final RegistrateItemModelProvider pvd;

		private Provider(RegistrateItemModelProvider pvd) {
			this.pvd = pvd;
		}

		@Override
		public TableModelBuilder create(ResourceLocation id, ResourceLocation parent) {
			return new Builder(pvd, id, parent);
		}

	}

	private static class Builder implements TableModelBuilder {

		private final ItemModelBuilder builder;

		private Builder(RegistrateItemModelProvider pvd, ResourceLocation id, ResourceLocation parent) {
			this.builder = pvd.getBuilder(id.toString())
					.parent(new ModelFile.UncheckedModelFile(parent))
					.renderType("cutout");
		}

		@Override
		public void tex(String layer, ResourceLocation tex) {
			builder.texture(layer, tex);
		}
	}

}
