// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.contents.attack;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public interface DamageData {

	DamageSource getSource();

	LivingEntity getTarget();

	@Nullable
	LivingEntity getAttacker();

	float getStrength();

	float getDamageOriginal();

	boolean bypassMagic();

	@Nullable
	PlayerAttackCache getPlayerData();

	interface All extends Attack, Offence, Defence, DefenceMax {
	}

	interface Attack extends PostSetup {
		void setNonCancellable();
	}

	interface Defence extends OffenceMax {
		void addDealtModifier(DamageModifier mod);
	}

	interface DefenceMax extends OffenceMax {
		float getDamageFinal();
	}

	interface Offence extends PostSetup {
		void addHurtModifier(DamageModifier mod);
	}

	interface OffenceMax extends PostSetup {
		float getDamageIncoming();
	}

	interface PostSetup extends DamageData {
		ItemStack getWeapon();
	}

}
