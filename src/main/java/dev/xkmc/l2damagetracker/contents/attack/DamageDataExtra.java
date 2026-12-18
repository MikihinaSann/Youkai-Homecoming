// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.contents.attack;

import io.github.fabricators_of_create.porting_lib.entity.PartEntity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Damage pipeline state of one LivingEntity#hurt call.
 * Fabric port: driven by dev.xkmc.l2damagetracker.mixin.LivingEntityMixin / PlayerMixin instead of
 * NeoForge LivingIncomingDamageEvent / LivingDamageEvent.Pre.
 */
public class DamageDataExtra implements DamageData.All {

	/**
	 * Called at the start of LivingEntity#hurt, after vanilla immunity checks.
	 *
	 * @return the damage computation, or null if a listener cancelled the damage
	 */
	@Nullable
	public static DamageDataExtra onIncoming(LivingEntity target, DamageSource source, float amount) {
		DamageDataExtra ans = new DamageDataExtra(target, source, amount);
		return ans.runIncoming(amount) ? null : ans;
	}

	/**
	 * Called in LivingEntity#actuallyHurt after armor, resistance and enchantment reduction,
	 * before absorption.
	 */
	public static float onDamage(LivingEntity target, DamageSource source, float amount) {
		DamageDataExtra data = ((LivingEntityDamageExtra) target).l2damagetracker$getDamageStack().peek();
		if (data == null || data.source != source) {
			// damage applied without going through hurt(): late entry, like the original's markLateEntry
			data = new DamageDataExtra(target, source, amount);
		}
		return data.runDamage(amount);
	}

	private final DamageSource source;
	private final LivingEntity target;
	private final float originalDamage;
	private final boolean bypassMagic;
	private final DamageAccumulator offenseModifiers = new DamageAccumulator();
	private final DamageAccumulator defenseModifiers = new DamageAccumulator();

	@Nullable
	private LivingEntity attacker;
	private ItemStack weapon = ItemStack.EMPTY;
	@Nullable
	private PlayerAttackCache player;
	private boolean noCancellation;

	private DamageDataExtra(LivingEntity target, DamageSource source, float originalDamage) {
		this.target = target;
		this.source = source;
		this.originalDamage = originalDamage;
		this.bypassMagic = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.BYPASSES_EFFECTS);
		Entity e = source.getEntity();
		while (true) {
			if (e instanceof PartEntity<?> pe) e = pe.getParent();
			else if (e instanceof EnderDragonPart dp) e = dp.parentMob;
			else break;
		}
		this.attacker = e instanceof LivingEntity le ? le : null;
	}

	@Override
	public boolean bypassMagic() {
		return bypassMagic;
	}

	@Override
	public DamageSource getSource() {
		return source;
	}

	@Override
	public LivingEntity getTarget() {
		return target;
	}

	@Nullable
	@Override
	public LivingEntity getAttacker() {
		return attacker;
	}

	@Override
	public ItemStack getWeapon() {
		return weapon;
	}

	@Override
	public float getStrength() {
		return player == null ? 1 : player.getStrength();
	}

	@Override
	public float getDamageOriginal() {
		return originalDamage;
	}

	@Override
	public float getDamageIncoming() {
		if (!offenseModifiers.maximized) {
			AttackEventHandler.LOGGER.error("incoming damage not calculated yet", new IllegalStateException("incoming damage not calculated yet"));
		}
		return offenseModifiers.getMaximized();
	}

	@Override
	public float getDamageFinal() {
		if (!defenseModifiers.maximized) {
			AttackEventHandler.LOGGER.error("final damage not calculated yet", new IllegalStateException("final damage not calculated yet"));
		}
		return defenseModifiers.getMaximized();
	}

	@Override
	public void addHurtModifier(DamageModifier mod) {
		offenseModifiers.addHurtModifier(mod);
	}

	@Override
	public void addDealtModifier(DamageModifier mod) {
		defenseModifiers.addHurtModifier(mod);
	}

	@Override
	public void setNonCancellable() {
		noCancellation = true;
	}

	@Nullable
	@Override
	public PlayerAttackCache getPlayerData() {
		return player;
	}

	private void setupAttackerProfile(@Nullable LivingEntity entity, @Nullable ItemStack stack) {
		if (attacker == null && entity != null) {
			attacker = entity;
		}
		if (weapon.isEmpty() && stack != null) {
			weapon = stack;
		}
	}

	/**
	 * @return true if cancelled
	 */
	private boolean runIncoming(float amount) {
		if (attacker instanceof Player pl) {
			PlayerAttackCache e = AttackEventHandler.PLAYER.get(pl.getUUID());
			if (e != null) {
				player = e;
				if (!e.getWeapon().isEmpty()) {
					weapon = e.getWeapon();
				}
			}
		}
		var list = AttackEventHandler.getListeners();
		for (AttackListener e : list) {
			e.setupProfile(this, this::setupAttackerProfile);
		}
		boolean cancelled = false;
		for (AttackListener e : list) {
			cancelled |= e.onAttack(this);
		}
		if (cancelled && !noCancellation) {
			return true;
		}
		offenseModifiers.run(amount, e -> e.onHurt(this), e -> e.onHurtMaximized(this));
		return false;
	}

	private float runDamage(float amount) {
		return Math.max(0, defenseModifiers.run(amount, e -> e.onDamage(this), e -> e.onDamageFinalized(this)));
	}

}
