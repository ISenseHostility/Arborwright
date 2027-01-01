package io.github.isensehostility.arborwright;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** An item whose methods look the same in every version of Minecraft. */
public abstract class ModItem extends Item {
	protected ModItem(Properties properties) {
		super(properties);
	}

	/** Returns whether that did something. */
	protected boolean onUse(Level level, Player player, InteractionHand hand) {
		return false;
	}

	/** Returns whether that did something. */
	protected boolean onUseOn(UseOnContext context) {
		return false;
	}

	protected void addTooltip(ItemStack stack, Consumer<Component> lines) {
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return this.onUse(level, player, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		return this.onUseOn(context) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		this.addTooltip(stack, lines);
	}
}
