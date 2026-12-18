package dev.xkmc.youkaishomecoming.events;

import dev.xkmc.l2core.base.effects.EffectBuilder;
import dev.xkmc.youkaishomecoming.init.data.YHModConfig;
import dev.xkmc.youkaishomecoming.init.registrate.YHEffects;
import io.github.fabricators_of_create.porting_lib.entity.events.living.MobEffectEvent;
import io.github.fabricators_of_create.porting_lib.entity.events.tick.EntityTickEvent;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class EffectEventHandlers {

	public static void init() {
		EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) ->
				player.hasEffect(YHEffects.SOBER) ? Player.BedSleepingProblem.OTHER_PROBLEM : null);
		EntityTickEvent.Pre.EVENT.register(EffectEventHandlers::onTick);
		MobEffectEvent.Applicable.EVENT.register(EffectEventHandlers::onEffectTest);
	}

	/**
	 * Called from {@link dev.xkmc.youkaishomecoming.mixin.effect.LivingEntityMixin} on {@link LivingEntity#heal}
	 */
	public static float onHeal(LivingEntity entity, float amount) {
		if (entity.hasEffect(YHEffects.BREATHING)) {
			amount *= YHModConfig.COMMON.breathingHealingFactor.get();
		}
		return amount;
	}

	private static void onTick(EntityTickEvent.Pre event) {
		if (!(event.getEntity() instanceof LivingEntity e)) return;
		if (e.hasEffect(YHEffects.THICK) && e.hasEffect(MobEffects.WITHER)) {
			e.removeEffect(MobEffects.WITHER);
		}
		if (e.hasEffect(YHEffects.SMOOTHING) && e.hasEffect(MobEffects.POISON)) {
			e.removeEffect(MobEffects.POISON);
		}
		if (e.hasEffect(YHEffects.REFRESHING) && e.isOnFire()) {
			e.clearFire();
		}
	}

	private static void onEffectTest(MobEffectEvent.Applicable event) {
		if (event.getEffectInstance().getEffect().value() == MobEffects.WITHER.value()) {
			if (event.getEntity().hasEffect(YHEffects.SMOOTHING)) {
				event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
			}
		}
		if (event.getEffectInstance().getEffect().value() == MobEffects.POISON.value()) {
			if (event.getEntity().hasEffect(YHEffects.SMOOTHING)) {
				event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
			}
		}
	}

	public static MobEffectInstance onEat(LivingEntity user, MobEffectInstance ins) {
		var builder = new EffectBuilder(ins);
		int dur = ins.getDuration();
		var enjoy = user.getEffect(YHEffects.ENJOYABLE);
		if (enjoy != null && ins.getEffect().value().isBeneficial()) {
			int lv = enjoy.getAmplifier() + 1;
			builder.setDuration((int) (dur * (1 + 0.2 * lv)));
		}
		return ins;
	}

}
