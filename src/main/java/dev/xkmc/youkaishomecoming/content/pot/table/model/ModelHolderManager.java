package dev.xkmc.youkaishomecoming.content.pot.table.model;

import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.util.ArrayList;
import java.util.List;

public class ModelHolderManager {

	public static ModelHolderManager createModelBuilderManager(L2Registrate reg) {
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
			// created reflectively: the client-only class must never be linked (not even verified) on a dedicated server
			try {
				return (ModelHolderManager) Class.forName(ModelHolderManager.class.getPackageName() + ".ClientModelManager")
						.getConstructor(L2Registrate.class).newInstance(reg);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("Cannot create the client model manager", e);
			}
		}
		return new ModelHolderManager(reg);
	}

	protected final L2Registrate owner;
	protected List<TableModelHolder> models = new ArrayList<>();

	ModelHolderManager(L2Registrate reg) {
		this.owner = reg;
	}

	public void register(TableModelHolder builder) {
		models.add(builder);
	}

}
