package dev.xkmc.youkaishomecoming.content.spell.spellcard;

import dev.xkmc.danmakuapi.api.DanmakuBullet;
import dev.xkmc.danmakuapi.api.DanmakuLaser;
import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.danmakuapi.content.entity.ItemLaserEntity;
import dev.xkmc.danmakuapi.content.spell.spellcard.CardHolder;
import dev.xkmc.danmakuapi.content.spell.spellcard.SpellCard;
import dev.xkmc.danmakuapi.init.registrate.DanmakuEntities;
import dev.xkmc.fastprojectileapi.collision.EntityStorageHelper;
import dev.xkmc.fastprojectileapi.entity.SimplifiedProjectile;
import dev.xkmc.youkaishomecoming.content.spell.shooter.ShooterData;
import dev.xkmc.youkaishomecoming.content.spell.shooter.ShooterEntity;
import dev.xkmc.youkaishomecoming.init.registrate.YHEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface LivingCardHolder extends CardHolder {

	LivingEntity self();

	LivingEntity shooter();

	@Override
	default Vec3 center() {
		return self().position().add(0, self().getBbHeight() / 2, 0);
	}

	@Override
	default Vec3 forward() {
		var target = target();
		if (target != null) {
			return target.subtract(center()).normalize();
		}
		return self().getForward();
	}

	@Override
	default @Nullable Vec3 target() {
		var le = targetEntity();
		if (le == null) return null;
		return le.position().add(0, le.getBbHeight() / 2, 0);
	}

	@Override
	default @Nullable Vec3 targetVelocity() {
		var le = targetEntity();
		if (le == null) return null;
		return le.getDeltaMovement();
	}

	@Override
	default RandomSource random() {
		return self().getRandom();
	}

	float getDamage(int base);

	@Nullable
	LivingEntity targetEntity();

	@Override
	default ItemBulletEntity prepareDanmaku(int life, Vec3 vec, DanmakuBullet type, DyeColor color) {
		ItemBulletEntity danmaku = new ItemBulletEntity(DanmakuEntities.ITEM_DANMAKU.get(), shooter(), self().level());
		danmaku.setPos(center());
		danmaku.setItem(type.get(color).asStack());
		danmaku.setup(getDamage(type.damage()),
				life, true, true, vec);
		return danmaku;
	}

	@Override
	default ItemLaserEntity prepareLaser(int life, Vec3 pos, Vec3 vec, float len, DanmakuLaser type, DyeColor color) {
		ItemLaserEntity danmaku = new ItemLaserEntity(DanmakuEntities.ITEM_LASER.get(), shooter(), self().level());
		danmaku.setItem(type.get(color).asStack());
		danmaku.setup(getDamage(type.damage()),
				life, len, true, vec);
		danmaku.setPos(pos);
		danmaku.setupLength = type.setupLength();
		return danmaku;
	}

	default ShooterEntity prepareShooter(ShooterData data, SpellCard spell) {
		ShooterEntity ans = new ShooterEntity(YHEntities.SHOOTER.get(), self().level());
		ans.setup(shooter(), targetEntity(), data, spell);
		return ans;
	}

	@Override
	default void shoot(SimplifiedProjectile danmaku) {
		shootEntity(danmaku);
	}

	default void shootEntity(Entity danmaku) {
		if (self().level() instanceof ServerLevel sl)
			EntityStorageHelper.fastAdd(sl, danmaku);
	}

}
