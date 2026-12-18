// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.serial.advancements;

import net.minecraft.advancements.Advancement;

/**
 * Fabric port deviation: the original {@code onBuild} also received a list of NeoForge
 * {@code ICondition}s. Registrate Refabricated's advancement provider never writes
 * Fabric load conditions, so that parameter (and {@code ModLoadedAdv}) was removed.
 */
public interface IAdvBuilder {

	void onBuild(String id, Advancement.Builder builder);

}
