package dev.xkmc.youkaishomecoming.content.effect;

import com.mojang.serialization.Codec;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class MeditationEffect extends EmptyEffect {

	private static final AttachmentType<Long> HASH = AttachmentRegistry.createPersistent(
			YoukaisHomecoming.loc("meditation_hash"), Codec.LONG);

	public MeditationEffect(MobEffectCategory category, int color) {
		super(category, color);
	}

	@Override
	public boolean applyEffectTick(LivingEntity user, int amp) {
		if (user instanceof Player player) {
			long current = player.position().hashCode();
			long prev = player.getAttachedOrElse(HASH, 0L);
			if (current == prev) {
				player.giveExperiencePoints(1);
			}
			player.setAttached(HASH, current);
		}
		return true;
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int tick, int amp) {
		return tick % Math.max(10, 60 / (amp + 1)) == 0;
	}
}
