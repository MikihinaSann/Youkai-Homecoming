// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.simple;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Fabric port: on NeoForge this class captured the mod event bus and created
 * {@code DeferredRegister}s that waited for the registry events. Fabric has no mod
 * bus or registry events; instead registrations into vanilla registries must happen
 * during the mod initializer, while the registries are still unfrozen.
 * <p>
 * This class is now a plain modid holder. The helpers built on top of it
 * ({@link SR}, {@link DCReg}, {@link CdcReg}) register eagerly, the moment their
 * {@code reg(...)} method is invoked, which is always during static init inside
 * the mod initializer on Fabric.
 */
public final class Reg {

	private final String modid;

	public Reg(String modid) {
		this.modid = modid;
	}

	public String modid() {
		return modid;
	}

	public ResourceLocation loc(String id) {
		return ResourceLocation.fromNamespaceAndPath(modid, id);
	}

	@SuppressWarnings("unchecked")
	public <T> Registry<T> resolve(ResourceKey<Registry<T>> key) {
		var reg = (Registry<T>) BuiltInRegistries.REGISTRY.get(key.location());
		if (reg == null)
			throw new IllegalStateException("Registry " + key.location() + " is not a static registry");
		return reg;
	}

}
