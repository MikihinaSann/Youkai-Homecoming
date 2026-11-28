package dev.xkmc.youkaishomecoming.content.capability;

import dev.xkmc.danmakuapi.api.GrazeHandler;
import dev.xkmc.fastprojectileapi.entity.GrazingEntity;
import net.minecraft.world.entity.player.Player;

public class YHGrazeHandler implements GrazeHandler {

	@Override
	public void onGraze(Player player, GrazingEntity danmaku) {
		GrazeHelper.graze(player);
	}

	@Override
	public float hitBoxShrink(Player player) {
		return -GrazeHelper.getHitBoxDelta(player);
	}

	@Override
	public boolean forbidDanmaku(Player player) {
		return GrazeHelper.forbidDanmaku(player);
	}

	@Override
	public boolean isInvulnerable(Player player) {
		return GrazeCapability.HOLDER.get(player).isInvul();
	}

}
