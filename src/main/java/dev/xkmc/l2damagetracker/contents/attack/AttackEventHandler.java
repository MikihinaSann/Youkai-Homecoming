// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.contents.attack;

import io.github.fabricators_of_create.porting_lib.entity.events.player.AttackEntityEvent;
import io.github.fabricators_of_create.porting_lib.entity.events.player.CriticalHitEvent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Fabric port. Player attack / critical hit tracking is hooked into Porting-Lib events when this class
 * is initialized (first call to {@link #register}); the damage pipeline itself is driven by
 * dev.xkmc.l2damagetracker.mixin (l2damagetracker.mixins.json).
 */
public class AttackEventHandler {

	static final Logger LOGGER = LogManager.getLogger("l2damagetracker");

	private static final Map<Integer, AttackListener> LISTENERS = new TreeMap<>();
	static final HashMap<UUID, PlayerAttackCache> PLAYER = new HashMap<>();

	static {
		AttackEntityEvent.EVENT.register(AttackEventHandler::onPlayerAttack);
		CriticalHitEvent.EVENT.register(AttackEventHandler::onCriticalHit);
		ServerTickEvents.END_SERVER_TICK.register(server -> PLAYER.clear());
	}

	public static synchronized void register(int priority, AttackListener entry) {
		while (LISTENERS.containsKey(priority)) {
			priority++;
		}
		LISTENERS.put(priority, entry);
	}

	public static Collection<AttackListener> getListeners() {
		return LISTENERS.values();
	}

	private static void onPlayerAttack(AttackEntityEvent event) {
		var player = event.getEntity();
		if (player.level().isClientSide()) return;
		PlayerAttackCache cache = new PlayerAttackCache();
		PLAYER.put(player.getUUID(), cache);
		cache.setupAttackerProfile(player, player.getMainHandItem());
		cache.pushPlayer(event);
	}

	private static void onCriticalHit(CriticalHitEvent event) {
		var player = event.getEntity();
		if (player.level().isClientSide()) return;
		PlayerAttackCache cache = PLAYER.get(player.getUUID());
		if (cache == null) {
			cache = new PlayerAttackCache();
		}
		PLAYER.put(event.getTarget().getUUID(), cache);
		cache.pushCrit(event);
	}

}
