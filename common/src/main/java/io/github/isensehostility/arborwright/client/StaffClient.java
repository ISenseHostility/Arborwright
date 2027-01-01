package io.github.isensehostility.arborwright.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.isensehostility.arborwright.Arborwright;
import io.github.isensehostility.arborwright.Compat;
import io.github.isensehostility.arborwright.HologramEntity;
import io.github.isensehostility.arborwright.ModContent;
import io.github.isensehostility.arborwright.StaffAction;
import io.github.isensehostility.arborwright.StaffData;
import io.github.isensehostility.arborwright.StaffItem;
import io.github.isensehostility.arborwright.TreeKinds;
import io.github.isensehostility.arborwright.TreeSite;
import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreePlan;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** What the staff does on the player's own computer: the preview, the keys, and telling the server. */
public final class StaffClient {
	public static final KeyMapping TURN = ClientCompat.key("turn", InputConstants.KEY_R);
	public static final KeyMapping SHUFFLE = ClientCompat.key("shuffle", InputConstants.KEY_G);
	public static final KeyMapping UNDO = ClientCompat.key("undo", InputConstants.KEY_Z);
	private static final double SIGHT = 48;

	private static long seed = System.nanoTime();
	private static int turn;
	private static TreeShape planned;
	private static long plannedSeed;
	private static TreePlan plan;
	private static TreeSite site;
	private static int siteTurn;
	private static int age;
	private static HologramEntity hologram;
	private static boolean waitForRelease;
	private static boolean wasHeld;
	private static double scrolled;
	/** The blocks of the tree that was just placed. Looking at it shows no preview, which would only be in the way. */
	private static Map<BlockPos, Block> fresh = Map.of();
	private static BlockPos freshBase;
	private static int freshAge;
	private static boolean admiring;

	private StaffClient() {
	}

	public static void start() {
		Arborwright.useStaff = player -> use(player);
	}

	public static List<KeyMapping> keys() {
		return List.of(TURN, SHUFFLE, UNDO);
	}

	/** Called after every tick of the game. */
	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		Player player = minecraft.player;
		ClientLevel level = minecraft.level;
		if (player == null || level == null) {
			hologram = null;
			forgetFresh();
			hide();
			return;
		}
		if (!minecraft.options.keyUse.isDown()) {
			waitForRelease = false;
		}
		ItemStack staff = player.isSpectator() ? ItemStack.EMPTY : StaffItem.held(player);
		if (staff.isEmpty()) {
			wasHeld = false;
			forgetFresh();
			hide();
			return;
		}
		if (!wasHeld) {
			wasHeld = true;
			Compat.overlay(player, StaffData.shape(staff) == null ? Component.translatable("message.arborwright.pick_first") : help());
		}
		keys(player, staff);
		show(player, level, staff);
	}

	private static Component help() {
		return Component.translatable("message.arborwright.help", TURN.getTranslatedKeyMessage(), SHUFFLE.getTranslatedKeyMessage(), UNDO.getTranslatedKeyMessage());
	}

	private static void keys(Player player, ItemStack staff) {
		while (TURN.consumeClick()) {
			turn = turn + 1 & 3;
			forgetFresh();
		}
		while (SHUFFLE.consumeClick()) {
			reshuffle();
			forgetFresh();
		}
		while (UNDO.consumeClick()) {
			Arborwright.toServer.accept(StaffAction.undo());
			forgetFresh();
		}
	}

	/** The same tree, but grown in another way. */
	private static void reshuffle() {
		seed = seed * 6364136223846793005L + 1442695040888963407L;
	}

	private static void hide() {
		site = null;
		plan = null;
		planned = null;
		HologramMesh.forget();
		if (hologram != null) {
			hologram.discard();
			hologram = null;
		}
	}

	private static void remember(TreeSite placed) {
		Map<BlockPos, Block> blocks = new HashMap<>();
		placed.spots().forEach(spot -> blocks.put(spot.pos(), spot.state().getBlock()));
		fresh = blocks;
		freshBase = placed.base();
		freshAge = 0;
	}

	private static void forgetFresh() {
		fresh = Map.of();
		freshBase = null;
		admiring = false;
	}

	private static boolean isFresh(ClientLevel level, BlockPos pos, BlockPos base) {
		// The server needs a moment to place it. If it doesn't, the preview comes back.
		return base.equals(freshBase) && ++freshAge < 40 || fresh.get(pos) == level.getBlockState(pos).getBlock();
	}

	private static void show(Player player, ClientLevel level, ItemStack staff) {
		TreeShape shape = StaffData.shape(staff);
		HitResult hit = player.pick(SIGHT, 1, false);
		if (shape == null || hit.getType() != HitResult.Type.BLOCK) {
			admiring = false;
			hide();
			return;
		}
		BlockHitResult block = (BlockHitResult) hit;
		BlockPos base = TreeSite.baseAt(level, block.getBlockPos(), block.getDirection());
		admiring = isFresh(level, block.getBlockPos(), base);
		if (admiring) {
			hide();
			return;
		}
		if (shape != planned || seed != plannedSeed) {
			plan = shape.grow(seed);
			planned = shape;
			plannedSeed = seed;
			site = null;
		}
		// Looks again now and then, in case someone builds there.
		if (site == null || siteTurn != turn || !site.base().equals(base) || ++age >= 10) {
			site = TreeSite.survey(level, plan, base, Rotation.values()[turn], pos -> level.mayInteract(player, pos));
			siteTurn = turn;
			age = 0;
		}
		if (hologram == null || hologram.isRemoved() || !isIn(hologram, level)) {
			hologram = new HologramEntity(ModContent.hologram, level);
			// The server counts up from 0, so this one is never taken.
			hologram.setId(Integer.MIN_VALUE + 4711);
			hologram.setPos(base.getX(), base.getY(), base.getZ());
			hologram.site = site;
			ClientCompat.add(level, hologram);
		}
		hologram.site = site;
		if (hologram.getX() != base.getX() || hologram.getY() != base.getY() || hologram.getZ() != base.getZ()) {
			hologram.setPos(base.getX(), base.getY(), base.getZ());
			hologram.xo = hologram.xOld = base.getX();
			hologram.yo = hologram.yOld = base.getY();
			hologram.zo = hologram.zOld = base.getZ();
		}
	}

	private static boolean isIn(Entity entity, ClientLevel level) {
		return entity.level() == level;
	}

	/** A right-click with the staff. */
	private static void use(Player player) {
		if (player != Minecraft.getInstance().player || waitForRelease) {
			return;
		}
		// Without this, holding the button a moment too long would plant a whole forest.
		waitForRelease = true;
		ItemStack staff = StaffItem.held(player);
		TreeKind kind = StaffData.kind(staff);
		TreeShape shape = StaffData.shape(staff);
		if (player.isShiftKeyDown() || shape == null) {
			ClientCompat.open(new StaffScreen(staff));
		} else if (admiring) {
			// Shows the preview again instead of planting one tree into another.
			forgetFresh();
		} else if (site == null) {
			Compat.overlay(player, Component.translatable("message.arborwright.too_far"));
		} else if (!site.canForce()) {
			Compat.overlay(player, Component.translatable("message.arborwright.blocked"));
		} else {
			Arborwright.toServer.accept(StaffAction.place(kind, shape, site.base(), plannedSeed, siteTurn));
			remember(site);
			reshuffle();
		}
	}

	/** Returns whether the scrolling was meant for the staff. */
	public static boolean scroll(double amount) {
		Player player = Minecraft.getInstance().player;
		if (player == null || amount == 0 || ClientCompat.isScreenOpen() || player.isSpectator() || !player.isShiftKeyDown()) {
			return false;
		}
		ItemStack staff = StaffItem.held(player);
		TreeKind kind = staff.isEmpty() ? null : StaffData.kind(staff);
		TreeShape shape = staff.isEmpty() ? null : StaffData.shape(staff);
		if (shape == null) {
			return false;
		}
		// Touchpads send lots of tiny steps.
		scrolled += Math.max(-1, Math.min(1, amount));
		if (Math.abs(scrolled) >= 1) {
			List<TreeShape> shapes = kind.shapes();
			choose(staff, kind, shapes.get(Math.floorMod(shapes.indexOf(shape) - (int) Math.signum(scrolled), shapes.size())));
			scrolled = 0;
			Compat.overlay(player, TreeKinds.name(kind, StaffData.shape(staff)));
		}
		return true;
	}

	static void choose(ItemStack staff, TreeKind kind, TreeShape shape) {
		// Here too and not only on the server, so that the preview doesn't have to wait for it.
		StaffData.choose(staff, kind, shape);
		Arborwright.toServer.accept(StaffAction.choose(kind, shape));
		forgetFresh();
	}

	/** For the tests: the tree that is shown right now, or null. */
	public static TreeSite shown() {
		return site;
	}
}
