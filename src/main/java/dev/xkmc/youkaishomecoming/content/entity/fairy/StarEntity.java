package dev.xkmc.youkaishomecoming.content.entity.fairy;

import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.danmakuapi.api.IDanmakuEntity;
import dev.xkmc.youkaishomecoming.content.spell.game.TouhouSpellCards;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

@SerialClass
public class StarEntity extends FairyEntity {

	public StarEntity(EntityType<? extends StarEntity> type, Level level) {
		super(type, level);
	}

	@Override
	public void onDanmakuHit(LivingEntity e, IDanmakuEntity danmaku) {
	}

	public void initSpellCard() {
		TouhouSpellCards.setStar(this);
	}

}
