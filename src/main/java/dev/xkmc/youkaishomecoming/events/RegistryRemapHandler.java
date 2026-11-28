package dev.xkmc.youkaishomecoming.events;

import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;

/**
 * Remaps the danmaku registries that moved from {@code youkaishomecoming:} to {@code danmaku_api:}.
 * Every migrated id kept its path, so a same-path lookup is enough.
 */
@Mod.EventBusSubscriber(modid = YoukaisHomecoming.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class RegistryRemapHandler {

	private static final String TARGET = "danmaku_api";

	@SubscribeEvent
	public static void onMissingMappings(MissingMappingsEvent event) {
		remap(event, ForgeRegistries.Keys.ITEMS, ForgeRegistries.ITEMS);
		remap(event, ForgeRegistries.Keys.ENTITY_TYPES, ForgeRegistries.ENTITY_TYPES);
		remap(event, ForgeRegistries.Keys.PARTICLE_TYPES, ForgeRegistries.PARTICLE_TYPES);
	}

	private static <T> void remap(MissingMappingsEvent event, ResourceKey<Registry<T>> key, IForgeRegistry<T> registry) {
		for (var mapping : event.getMappings(key, YoukaisHomecoming.MODID)) {
			ResourceLocation old = mapping.getKey();
			T target = registry.getValue(new ResourceLocation(TARGET, old.getPath()));
			if (target != null) {
				mapping.remap(target);
			} else {
				mapping.ignore();
			}
		}
	}

}
