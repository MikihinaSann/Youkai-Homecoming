package dev.xkmc.youkaishomecoming.events;

import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.init.registrate.YHDanmaku;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The danmaku bullets, lasers and custom spell items live in the library now and are hidden from
 * the vanilla search tab. Put them back into the host's danmaku tab, in the same order the host
 * used to register them.
 */
@Mod.EventBusSubscriber(modid = YoukaisHomecoming.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CreativeTabHandler {

	@SubscribeEvent
	public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() != YHDanmaku.TAB.getKey()) return;
		for (var type : DanmakuItems.Bullet.values())
			for (var color : net.minecraft.world.item.DyeColor.values())
				event.accept(type.get(color).get(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
		for (var type : DanmakuItems.Laser.values())
			for (var color : net.minecraft.world.item.DyeColor.values())
				event.accept(type.get(color).get(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
		event.accept(DanmakuItems.CUSTOM_SPELL_RING.get(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
		event.accept(DanmakuItems.CUSTOM_SPELL_HOMING.get(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
	}

}
