package dev.xkmc.youkaishomecoming.compat.terrablender;

import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;
import terrablender.api.TerraBlenderApi;

/**
 * TerraBlender (Fabric) entrypoint: declared under the {@code "terrablender"} entrypoint in fabric.mod.json,
 * TerraBlender calls {@link #onTerraBlenderInitialized()} when it is installed. Never reference this class otherwise.
 */
public class Terrablender implements TerraBlenderApi {

	@Override
	public void onTerraBlenderInitialized() {
		registerBiomes();
	}

	private static void registerBiomes() {
		Regions.register(new GensokyoRegion(YoukaisHomecoming.loc("overworld"), 2));
		SurfaceRuleManager.addSurfaceRules(SurfaceRuleManager.RuleCategory.OVERWORLD, YoukaisHomecoming.MODID,
				GensokyoSurfaceRules.buildRules());
	}
}
