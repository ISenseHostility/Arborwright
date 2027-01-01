package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;

/**
 * Something a player does with the staff, on its way to the server. The server checks everything again.
 *
 * @param kind  the id of a kind of tree, or empty
 * @param shape the id of one of its shapes, or empty
 * @param seed  the seed of the tree that the player saw
 * @param turn  quarter turns
 */
public record StaffAction(Type type, String kind, String shape, BlockPos pos, long seed, int turn) {
	public enum Type {
		CHOOSE, LOAD, UNLOAD, PLACE, UNDO
	}

	/** How far away a tree can be placed. */
	public static final int REACH = 64;
	private static final int UNDOS = 5;
	private static final int TICKS_BETWEEN = 8;

	private record Planted(WeakReference<ServerLevel> level, String kind, boolean free, List<TreeSite.Change> changes) {
	}

	private static final Map<UUID, Deque<Planted>> HISTORY = new HashMap<>();
	private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();

	public static StaffAction choose(TreeKind kind, TreeShape shape) {
		return new StaffAction(Type.CHOOSE, kind.id(), shape.id(), BlockPos.ZERO, 0, 0);
	}

	public static StaffAction load(TreeKind kind) {
		return new StaffAction(Type.LOAD, kind.id(), "", BlockPos.ZERO, 0, 0);
	}

	public static StaffAction unload(TreeKind kind) {
		return new StaffAction(Type.UNLOAD, kind.id(), "", BlockPos.ZERO, 0, 0);
	}

	public static StaffAction place(TreeKind kind, TreeShape shape, BlockPos pos, long seed, int turn) {
		return new StaffAction(Type.PLACE, kind.id(), shape.id(), pos, seed, turn);
	}

	public static StaffAction undo() {
		return new StaffAction(Type.UNDO, "", "", BlockPos.ZERO, 0, 0);
	}

	public void write(FriendlyByteBuf buffer) {
		buffer.writeByte(this.type.ordinal());
		buffer.writeUtf(this.kind, 256);
		buffer.writeUtf(this.shape, 64);
		buffer.writeBlockPos(this.pos);
		buffer.writeLong(this.seed);
		buffer.writeByte(this.turn);
	}

	public static StaffAction read(FriendlyByteBuf buffer) {
		Type type = Type.values()[Math.floorMod(buffer.readByte(), Type.values().length)];
		return new StaffAction(type, buffer.readUtf(256), buffer.readUtf(64), buffer.readBlockPos(), buffer.readLong(), buffer.readByte() & 3);
	}

	/** On the server, in its main thread. */
	public void handle(ServerPlayer player) {
		ItemStack staff = StaffItem.held(player);
		if (staff.isEmpty() || player.isSpectator()) {
			return;
		}
		if (this.type == Type.UNDO) {
			undoLast(player, staff);
			return;
		}
		TreeKind tree = TreeKinds.byId(this.kind);
		if (tree == null) {
			return;
		}
		TreeShape look = tree.shape(this.shape);
		switch (this.type) {
			case CHOOSE -> {
				if (look != null) {
					StaffData.choose(staff, tree, look);
				}
			}
			case LOAD -> {
				Inventory inventory = player.getInventory();
				Item sapling = TreeKinds.sapling(tree);
				int moved = 0;
				for (int i = 0; i < inventory.getContainerSize(); i++) {
					if (inventory.getItem(i).is(sapling)) {
						moved += StaffData.load(staff, inventory.getItem(i));
					}
				}
				if (moved > 0) {
					inventory.setChanged();
					sound(player, 1.1F);
				}
			}
			case UNLOAD -> {
				int count = StaffData.count(staff, tree);
				StaffData.setCount(staff, tree, 0);
				while (count > 0) {
					ItemStack stack = new ItemStack(TreeKinds.sapling(tree));
					stack.setCount(Math.min(count, stack.getMaxStackSize()));
					count -= stack.getCount();
					Compat.give(player, stack);
				}
				sound(player, 0.8F);
			}
			case PLACE -> {
				if (look != null) {
					this.placeTree(player, staff, tree, look);
				}
			}
			default -> {
			}
		}
	}

	private static void sound(ServerPlayer player, float pitch) {
		player.level().playSound(null, player.blockPosition(), Arborwright.rustle(), SoundSource.PLAYERS, 0.8F, pitch);
	}

	private void placeTree(ServerPlayer player, ItemStack staff, TreeKind tree, TreeShape look) {
		ServerLevel level = (ServerLevel) player.level();
		long now = level.getGameTime();
		Long last = LAST.get(player);
		// A game that was changed to send lots of these shouldn't be able to slow down the server.
		if (last != null && now >= last && now - last < TICKS_BETWEEN) {
			return;
		}
		if (!player.getAbilities().mayBuild || !this.pos.closerThan(player.blockPosition(), REACH + 8) || !level.isLoaded(this.pos)) {
			return;
		}
		LAST.put(player, now);
		boolean free = player.getAbilities().instabuild;
		if (!free && !hasSapling(player, staff, tree)) {
			Compat.overlay(player, Component.translatable("message.arborwright.no_saplings", TreeKinds.name(tree)));
			return;
		}
		TreeSite site = TreeSite.survey(level, look.grow(this.seed), this.pos, Rotation.values()[this.turn], spot -> level.isLoaded(spot) && level.mayInteract(player, spot));
		if (!site.canForce()) {
			Compat.overlay(player, Component.translatable("message.arborwright.blocked"));
			return;
		}
		if (!free) {
			takeSapling(player, staff, tree);
		}
		Deque<Planted> history = HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
		history.addLast(new Planted(new WeakReference<>(level), tree.id(), free, site.build(level)));
		if (history.size() > UNDOS) {
			history.removeFirst();
		}
		Grower.celebrate(level, site, level.getRandom());
		Compat.award(player, "staff");
	}

	private static boolean hasSapling(ServerPlayer player, ItemStack staff, TreeKind tree) {
		return StaffData.count(staff, tree) > 0 || find(player, tree) != null;
	}

	/** From the staff, or from the inventory if the staff is out of them. */
	private static void takeSapling(ServerPlayer player, ItemStack staff, TreeKind tree) {
		int count = StaffData.count(staff, tree);
		if (count > 0) {
			StaffData.setCount(staff, tree, count - 1);
		} else {
			find(player, tree).shrink(1);
		}
	}

	private static ItemStack find(ServerPlayer player, TreeKind tree) {
		Inventory inventory = player.getInventory();
		Item sapling = TreeKinds.sapling(tree);
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).is(sapling)) {
				return inventory.getItem(i);
			}
		}
		return null;
	}

	private static void undoLast(ServerPlayer player, ItemStack staff) {
		Deque<Planted> history = HISTORY.get(player.getUUID());
		Planted last = history == null ? null : history.peekLast();
		// Trees in another dimension, or in another world that was open before, are not ours to touch.
		if (last == null || last.level.get() != player.level()) {
			Compat.overlay(player, Component.translatable("message.arborwright.nothing_to_undo"));
			return;
		}
		history.removeLast();
		double undone = TreeSite.undo((ServerLevel) player.level(), last.changes);
		TreeKind tree = TreeKinds.byId(last.kind);
		// No sapling back for a tree that was cut down first.
		if (!last.free && undone > 0.9 && tree != null) {
			StaffData.setCount(staff, tree, Math.min(StaffData.ROOM, StaffData.count(staff, tree) + 1));
		}
		sound(player, 0.7F);
		Compat.overlay(player, Component.translatable("message.arborwright.undone", TreeKinds.name(tree)));
	}
}
