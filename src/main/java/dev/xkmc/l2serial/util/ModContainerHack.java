// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2serial.util;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public class ModContainerHack {

	/**
	 * Fabric replacement: looks up the mod container by id.
	 * NeoForge's version preferred the active container to tolerate wrong-thread
	 * class initialization; Fabric has no mod loading context stack, and vendored
	 * usage always passes the correct mod id.
	 */
	public static ModContainer getMod(String modid) {
		return FabricLoader.getInstance().getModContainer(modid)
				.orElseThrow(() -> new IllegalStateException("Mod container not found for " + modid));
	}

}
