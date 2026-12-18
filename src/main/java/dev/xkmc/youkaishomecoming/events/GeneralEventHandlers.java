package dev.xkmc.youkaishomecoming.events;

import dev.xkmc.youkaishomecoming.compat.trinkets.TrinketsManager;
import dev.xkmc.youkaishomecoming.content.block.furniture.LeftClickBlock;
import dev.xkmc.youkaishomecoming.init.registrate.YHEffects;
import dev.xkmc.youkaishomecoming.init.registrate.YHItems;
import io.github.fabricators_of_create.porting_lib.entity.events.player.PlayerInteractEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.item.Items;

public class GeneralEventHandlers {

	public static void init() {
		PlayerInteractEvent.LeftClickBlock.EVENT.register(GeneralEventHandlers::onLeftClickBlock);
	}

	private static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
		if (event.getItemStack().is(Items.DEBUG_STICK)) return;
		var level = event.getLevel();
		var pos = event.getPos();
		var state = level.getBlockState(pos);
		LeftClickBlock block;
		if (state.getBlock() instanceof LeftClickBlock b)
			block = b;
		else if (level.getBlockEntity(pos) instanceof LeftClickBlock b)
			block = b;
		else return;
		if (block.leftClick(state, level, pos, event.getEntity())) {
			event.setCanceled(true);
		}
	}

	public static boolean preventPhantomSpawn(ServerPlayer player) {
		return player.hasEffect(YHEffects.SOBER) || TrinketsManager.hasHead(player, YHItems.CAMELLIA.get(), false);
	}

	public static boolean supressVibration(Entity self) {
		if (self instanceof TraceableEntity item) {
			if (item.getOwner() instanceof LivingEntity le) {
				self = le;
			}
		}
		if (self instanceof LivingEntity le) {
			return le.hasEffect(YHEffects.UDUMBARA);
		}
		return false;
	}

}
