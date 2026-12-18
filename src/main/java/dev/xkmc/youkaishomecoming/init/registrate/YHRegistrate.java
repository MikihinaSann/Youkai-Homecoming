package dev.xkmc.youkaishomecoming.init.registrate;

import dev.xkmc.l2core.init.reg.registrate.L2Registrate;

/**
 * Registrate of this mod. The NeoForge build registered a "youkaishomecoming" -> "youkaisfeasts"
 * registry alias for every entry; vanilla 1.21.1 / Fabric has no registry alias API, so the
 * legacy namespace is not migrated here.
 */
public class YHRegistrate extends L2Registrate {

	public YHRegistrate(String modid) {
		super(modid);
	}

}
