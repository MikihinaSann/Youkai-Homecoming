package dev.xkmc.youkaishomecoming.events;

import dev.xkmc.l2library.init.events.GeneralEventHandler;
import dev.xkmc.youkaishomecoming.compat.curios.CuriosManager;
import dev.xkmc.youkaishomecoming.content.block.variants.LeftClickBlock;
import dev.xkmc.youkaishomecoming.content.capability.FrogGodCapability;
import dev.xkmc.youkaishomecoming.content.capability.GrazeCapability;
import dev.xkmc.youkaishomecoming.content.capability.GrazeHelper;
import dev.xkmc.youkaishomecoming.content.capability.KoishiAttackCapability;
import dev.xkmc.danmakuapi.api.DanmakuDamageEvent;
import dev.xkmc.danmakuapi.api.DanmakuTargetEvent;
import dev.xkmc.danmakuapi.api.DanmakuUseEvent;
import dev.xkmc.danmakuapi.api.IDanmakuEntity;
import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.content.item.LaserItem;
import dev.xkmc.danmakuapi.init.DanmakuAPI;
import dev.xkmc.youkaishomecoming.content.entity.rumia.RumiaEntity;
import dev.xkmc.youkaishomecoming.content.entity.youkai.YoukaiEntity;
import dev.xkmc.youkaishomecoming.content.item.curio.hat.FlyingToken;
import dev.xkmc.youkaishomecoming.content.item.curio.hat.TouhouHatItem;
import dev.xkmc.youkaishomecoming.content.item.fluid.SakeFluidWrapper;
import dev.xkmc.danmakuapi.content.spell.item.SpellContainer;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.init.data.TagRef;
import dev.xkmc.youkaishomecoming.init.data.YHDamageTypes;
import dev.xkmc.youkaishomecoming.init.data.YHModConfig;
import dev.xkmc.youkaishomecoming.init.data.YHTagGen;
import dev.xkmc.youkaishomecoming.init.registrate.YHEffects;
import dev.xkmc.youkaishomecoming.init.registrate.YHItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = YoukaisHomecoming.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GeneralEventHandlers {

	@SubscribeEvent
	public static void registerCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
		if (event.getObject().is(Items.GLASS_BOTTLE)) {
			event.addCapability(YoukaisHomecoming.loc("bottle"), new SakeFluidWrapper(event.getObject()));
		}
		if (event.getObject().is(Items.BOWL)) {
			event.addCapability(YoukaisHomecoming.loc("bowl"), new SakeFluidWrapper(event.getObject()));
		}
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		var e = event.player;
		if (e.hasEffect(YHEffects.FAIRY.get()) && CuriosManager.hasAnyWings(e)) {
			FlyingToken.tickFlying(e);
		}
	}

	@SubscribeEvent
	public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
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
			event.setCancellationResult(InteractionResult.CONSUME);
		}
	}

	@SubscribeEvent
	public static void onShieldBlock(ShieldBlockEvent event) {
		if (event.getDamageSource().is(YHDamageTypes.KOISHI)) {
			if (event.getEntity() instanceof Player player) {
				KoishiAttackCapability.HOLDER.get(player).onBlock();
			}
		}
		if (event.getDamageSource().getDirectEntity() instanceof RumiaEntity rumia) {
			rumia.state.onBlocked();
		}
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void collectBlood(LivingDeathEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			SpellContainer.clear(player);
		}
		if (!event.getEntity().getType().is(YHTagGen.FLESH_SOURCE)) return;
		if (event.getSource().getEntity() instanceof LivingEntity le) {
			if (le.getMainHandItem().is(TagRef.TOOLS_KNIVES) &&
					EffectEventHandlers.isYoukai(le))
				spawnBlood(le);
			if (le.getItemBySlot(EquipmentSlot.HEAD).is(YHItems.RUMIA_HAIRBAND.get()))
				spawnBlood(le);
		}
	}

	private static void spawnBlood(LivingEntity le) {
		if (!le.getOffhandItem().is(Items.GLASS_BOTTLE)) return;
		le.getOffhandItem().shrink(1);
		if (le instanceof Player player) {
			player.getInventory().add(YHItems.BLOOD_BOTTLE.asStack(1));
		} else {
			le.spawnAtLocation(YHItems.BLOOD_BOTTLE.asStack(1));
		}
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onDamage(LivingDamageEvent event) {
		if (event.getSource().is(YHDamageTypes.DANMAKU_TYPE) && event.getSource().getEntity() instanceof YoukaiEntity e) {
			LivingEntity le = event.getEntity();
			double min = e.percentageDamage(le);
			if (event.getAmount() < le.getMaxHealth() * min) {
				event.setAmount(le.getMaxHealth() * (float) min);
			}
		}
		if (event.getEntity() instanceof AbstractVillager e &&
				YHModConfig.COMMON.reimuSummonKill.get() &&
				event.getSource().getEntity() instanceof ServerPlayer sp &&
				EffectEventHandlers.isYoukai(sp)
		) {
			GeneralEventHandler.schedule(() -> {
				if (e.isAlive()) {
					ReimuEventHandlers.hurtWarn(sp);
				}
			});

		}
	}

	/**
	 * Applies the host's danmaku targeting rules on the actual hit. The library filters player
	 * danmaku with {@code GrazeHelper.shouldPlayerHurt}, which only knows generic ally/mob rules;
	 * starting a graze session and limiting hits to valid targets during a session used to happen
	 * in {@code IYHDanmaku.hurtTarget}. That hook moved into the library, so it has to be
	 * reconnected here.
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onDanmakuAttack(LivingAttackEvent event) {
		if (!(event.getSource().getDirectEntity() instanceof IDanmakuEntity)) return;
		if (!(event.getSource().getEntity() instanceof Player player)) return;
		if (!GrazeCapability.HOLDER.get(player).shouldHurt(event.getEntity())) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void startTracking(PlayerEvent.StartTracking event) {
		if (event.getTarget() instanceof Frog frog) {
			FrogGodCapability.startTracking(frog, event.getEntity());
		}
	}

	@SubscribeEvent
	public static void onEntityKilled(LivingDeathEvent event) {
		if (event.getEntity() instanceof Villager && YHModConfig.COMMON.reimuSummonKill.get()) {
			if (event.getSource().getEntity() instanceof LivingEntity le) {
				if (EffectEventHandlers.isYoukai(le))
					ReimuEventHandlers.triggerReimuResponse(le, 16, false);
			}
		}
	}

	public static boolean preventPhantomSpawn(ServerPlayer player) {
		return player.hasEffect(YHEffects.SOBER.get()) || CuriosManager.hasHead(player, YHItems.CAMELLIA.get(), false);
	}

	public static boolean supressVibration(Entity self) {
		if (self instanceof TraceableEntity item) {
			if (item.getOwner() instanceof LivingEntity le) {
				self = le;
			}
		}
		if (self instanceof LivingEntity le) {
			return le.hasEffect(YHEffects.UDUMBARA.get());
		}
		return false;
	}

	@SubscribeEvent
	public static void onDanmakuDamage(DanmakuDamageEvent event) {
		LivingEntity user = event.getUser();
		ItemStack stack = user.getItemBySlot(EquipmentSlot.HEAD);
		if (stack.getItem() instanceof TouhouHatItem hat) {
			event.setSource(hat.modifyDamageType(stack, user, event.getBullet(), event.getSource()));
		}
	}

	@SubscribeEvent
	public static void onDanmakuUse(DanmakuUseEvent event) {
		// The hat/effect rule is host policy for the library's preset danmaku. Danmaku items from
		// other mods (for example GensokyoLegacy's coin, dagger, or trident) define their own use
		// rules and must not inherit this gate.
		if (!isLibraryDanmaku(event.getStack())) return;
		Player player = event.getPlayer();
		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		if (!head.is(YHTagGen.TOUHOU_HAT) && !player.getAbilities().instabuild &&
				!EffectEventHandlers.isCharacter(player)) {
			event.setCanceled(true);
			return;
		}
		if (head.is(YHTagGen.TOUHOU_HAT) && head.getItem() instanceof TouhouHatItem hat) {
			DyeColor color = null;
			if (event.getStack().getItem() instanceof DanmakuItem item) color = item.color;
			else if (event.getStack().getItem() instanceof LaserItem item) color = item.color;
			if (color != null && hat.support(color)) {
				event.setCooldown(event.getCooldown() / 2);
				event.setConsume(false);
			}
		}
	}

	/**
	 * Whether the stack is one of the library's own danmaku items. Only those are subject to the
	 * host's hat/character rule; danmaku items registered by other mods keep their own rules.
	 */
	private static boolean isLibraryDanmaku(ItemStack stack) {
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
		return id != null && id.getNamespace().equals(DanmakuAPI.MODID);
	}

	@SubscribeEvent
	public static void onDanmakuTarget(DanmakuTargetEvent event) {
		Player player = event.getPlayer();
		if (GrazeHelper.forbidDanmaku(player)) {
			event.setCanceled(true);
			return;
		}
		LivingEntity target = event.getTarget();
		if (target != null) {
			GrazeHelper.addSession(player, target);
			return;
		}
		if (event.isRequireTarget()) {
			target = GrazeHelper.getTarget(player);
			if (target == null) {
				event.setCanceled(true);
				return;
			}
			event.setTarget(target);
		}
	}

}
