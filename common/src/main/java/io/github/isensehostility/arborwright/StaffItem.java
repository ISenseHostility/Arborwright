package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Shows a tree before it's there, and then puts it there. What a click does is decided on the player's own computer. */
public class StaffItem extends ModItem {
	public StaffItem(Properties properties) {
		super(properties);
	}

	/** The staff in the player's main hand, or else in the other one, or else nothing. */
	public static ItemStack held(Player player) {
		for (InteractionHand hand : InteractionHand.values()) {
			if (player.getItemInHand(hand).getItem() instanceof StaffItem) {
				return player.getItemInHand(hand);
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	protected boolean onUse(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			Arborwright.useStaff.accept(player);
		}
		return true;
	}

	@Override
	protected boolean onUseOn(UseOnContext context) {
		if (context.getPlayer() == null) {
			return false;
		}
		return this.onUse(context.getLevel(), context.getPlayer(), context.getHand());
	}

	/** Right-click saplings on the staff in an inventory to put them in, like with a bundle. */
	@Override
	public boolean overrideOtherStackedOnMe(ItemStack staff, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
		if (action != ClickAction.SECONDARY || !slot.allowModification(player) || StaffData.load(staff, other) == 0) {
			return false;
		}
		player.playSound(Arborwright.rustle(), 0.8F, 1.1F);
		return true;
	}

	/** The same with the staff in hand and the saplings in the slot. */
	@Override
	public boolean overrideStackedOnOther(ItemStack staff, Slot slot, ClickAction action, Player player) {
		if (action != ClickAction.SECONDARY || !slot.mayPickup(player) || !slot.allowModification(player) || StaffData.load(staff, slot.getItem()) == 0) {
			return false;
		}
		slot.setChanged();
		player.playSound(Arborwright.rustle(), 0.8F, 1.1F);
		return true;
	}

	@Override
	protected void addTooltip(ItemStack staff, Consumer<Component> lines) {
		TreeKind kind = StaffData.kind(staff);
		TreeShape shape = StaffData.shape(staff);
		if (shape != null) {
			lines.accept(Component.translatable("item.arborwright.staff.picked", TreeKinds.name(kind, shape), StaffData.count(staff, kind)));
		}
		lines.accept(Component.translatable("item.arborwright.staff.tip.load"));
		lines.accept(Component.translatable("item.arborwright.staff.tip.menu"));
		lines.accept(Component.translatable("item.arborwright.staff.tip.place"));
	}
}
