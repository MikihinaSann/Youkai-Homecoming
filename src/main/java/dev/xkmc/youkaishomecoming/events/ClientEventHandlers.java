package dev.xkmc.youkaishomecoming.events;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.init.registrate.YHEffects;
import io.github.fabricators_of_create.porting_lib.client_events.event.client.MovementInputUpdateCallback;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

@Environment(EnvType.CLIENT)
public class ClientEventHandlers {

	private static float oTilt, tilt;

	public static void initClient() {
		ClientTickEvents.START_CLIENT_TICK.register(client -> onClientTick());
		MovementInputUpdateCallback.EVENT.register(ClientEventHandlers::onInput);
	}

	private static void onClientTick() {
		oTilt = tilt;
		float lv = drunkLevel();
		tilt = Mth.lerp(0.03f, tilt, lv);
	}

	private static void onInput(Player player, Input input) {
		if (oTilt > 0.01) {
			float t = oTilt;
			float time = player.tickCount;
			float movement = t * t * Mth.sin((float) (time / 60 * Math.PI * 2));
			float opt = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
			float scale = Math.abs(input.forwardImpulse) + 0.3f;
			float val = input.leftImpulse + (1.5f - opt) * movement * scale * 2;
			input.leftImpulse = Mth.clamp(val, -1, 1);
		}
	}

	private static float drunkLevel() {
		var cam = Minecraft.getInstance().getCameraEntity();
		if (!(cam instanceof Player player)) return 0;
		var ins = player.getEffect(YHEffects.DRUNK);
		if (ins == null) return 0;
		return Mth.clamp(ins.getAmplifier() * 0.25f, 0, 1);
	}

	public static void drunkView(PoseStack pose, float pTick) {
		var cam = Minecraft.getInstance().getCameraEntity();
		if (!(cam instanceof Player player)) return;
		float t = Mth.lerp(pTick, oTilt, tilt);
		if (t < 0.01) return;
		float time = pTick + player.tickCount;
		float angle = t * t * 45 * Mth.sin((float) (time / 60 * Math.PI * 2));
		float opt = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
		pose.mulPose(Axis.ZP.rotationDegrees(angle * opt));
	}

}
