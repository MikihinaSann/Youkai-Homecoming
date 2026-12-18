package dev.xkmc.youkaishomecoming.content.item.food;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import vectorwing.farmersdelight.common.Configuration;

import java.util.List;

public class YHFoodItem extends Item implements DynamicFoodItem {

	private final UseAnim anim;

	public YHFoodItem(Properties props, UseAnim anim) {
		super(props);
		this.anim = anim;
	}

	public YHFoodItem(Properties props) {
		this(props, UseAnim.EAT);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return anim;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		var food = getFoodProperties(stack, player);
		if (food == null) return InteractionResultHolder.pass(stack);
		if (player.canEat(food.canAlwaysEat())) {
			player.startUsingItem(hand);
			return InteractionResultHolder.consume(stack);
		}
		return InteractionResultHolder.fail(stack);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity consumer) {
		var food = getFoodProperties(stack, consumer);
		return food != null ? consumer.eat(level, stack, food) : stack;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> list, TooltipFlag flag) {
		if (Configuration.ENABLE_FOOD_EFFECT_TOOLTIP.get())
			TooltipUtil.getFoodEffects(stack, list);
	}

}
