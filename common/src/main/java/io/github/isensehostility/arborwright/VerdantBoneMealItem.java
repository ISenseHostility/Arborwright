package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.tree.TreeKind;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Turns a planted sapling into a tree that looks like someone built it. */
public class VerdantBoneMealItem extends ModItem {
	public VerdantBoneMealItem(Properties properties) {
		super(properties);
	}

	@Override
	protected boolean onUseOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
			return false;
		}
		TreeKind kind = TreeKinds.bySapling(level.getBlockState(pos).getBlock().asItem());
		if (kind == null) {
			// Everything else just gets bone meal.
			return BoneMealItem.growCrop(stack, level, pos);
		}
		if (level instanceof ServerLevel server) {
			if (Grower.grow(server, pos, kind, level.getRandom(), true, spot -> player == null || level.mayInteract(player, spot))) {
				if (player == null || !player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				if (player != null) {
					Compat.award(player, "verdant");
				}
			} else if (player != null) {
				Compat.overlay(player, Component.translatable("message.arborwright.no_room"));
			}
		}
		return true;
	}

	@Override
	protected void addTooltip(ItemStack stack, Consumer<Component> lines) {
		lines.accept(Component.translatable("item.arborwright.verdant_bone_meal.tip"));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}
}
