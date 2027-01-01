package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.tree.Piece;
import io.github.isensehostility.arborwright.tree.Piece.Role;
import io.github.isensehostility.arborwright.tree.TreePlan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;

/**
 * A tree in one spot of the world: which of its blocks fit there and which don't. The game on the player's own computer
 * uses this for the preview and the server for the real tree, so both come to the same answer.
 */
public final class TreeSite {
	/** Changes blocks without the ones next to them noticing, so that nothing pops off or falls halfway through. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	public enum Fate {
		PLACED,
		/** Left out without a problem: a root inside of the ground, or a leaf where another tree has one. */
		SKIPPED,
		/** Something is in the way. */
		BLOCKED
	}

	public record Spot(BlockPos pos, BlockState state, Role role, Fate fate) {
	}

	/** A block that was changed, to be able to undo it. */
	public record Change(BlockPos pos, BlockState before, BlockState after) {
	}

	private final List<Spot> spots;
	private final BlockPos base;
	private final boolean rooted;
	private final int placed;
	private final double woodBlocked;
	private final double restBlocked;

	private TreeSite(List<Spot> spots, BlockPos base, boolean rooted) {
		this.spots = spots;
		this.base = base;
		this.rooted = rooted;
		int placed = 0, wood = 1, rest = 1, woodBlocked = 0, restBlocked = 0;
		for (Spot spot : spots) {
			boolean blocked = spot.fate == Fate.BLOCKED;
			placed += spot.fate == Fate.PLACED ? 1 : 0;
			if (spot.role == Role.WOOD) {
				wood++;
				woodBlocked += blocked ? 1 : 0;
			} else {
				rest++;
				restBlocked += blocked ? 1 : 0;
			}
		}
		this.placed = placed;
		this.woodBlocked = woodBlocked / (double) wood;
		this.restBlocked = restBlocked / (double) rest;
	}

	/** Looks at every block that the tree would take up. The test says where the player may build. */
	public static TreeSite survey(Level level, TreePlan plan, BlockPos base, Rotation turn, Predicate<BlockPos> allowed) {
		Map<Piece, BlockState> states = new HashMap<>();
		Set<BlockPos> taken = new HashSet<>();
		List<AABB> people = new ArrayList<>();
		for (Player player : level.players()) {
			if (!player.isSpectator() && player.blockPosition().closerThan(base, 200)) {
				people.add(player.getBoundingBox());
			}
		}
		List<Spot> spots = new ArrayList<>(plan.spots().size());
		for (TreePlan.Spot spot : plan.spots()) {
			if (spot.piece().role() == Role.LITTER) {
				continue;
			}
			BlockState state = states.computeIfAbsent(spot.piece(), piece -> state(piece, turn));
			if (state == null) {
				continue;
			}
			BlockPos pos = new BlockPos(spot.x(), spot.y(), spot.z()).rotate(turn).offset(base);
			BlockState there = level.getBlockState(pos);
			if (there.getFluidState().is(FluidTags.WATER)) {
				if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
					state = state.setValue(BlockStateProperties.WATERLOGGED, there.getFluidState().isSource());
				} else if (spot.piece().role() == Role.HANGING) {
					continue;
				}
			}
			Fate fate = fate(level, pos, there, state, spot.piece().role(), spot.y());
			if (fate == Fate.PLACED) {
				if (!allowed.test(pos)) {
					fate = Fate.BLOCKED;
				} else if (isSomebodyAt(people, pos)) {
					fate = Fate.SKIPPED;
				}
			}
			if (fate == Fate.PLACED) {
				taken.add(pos);
			}
			spots.add(new Spot(pos, state, spot.piece().role(), fate));
		}
		for (TreePlan.Spot spot : plan.spots()) {
			if (spot.piece().role() == Role.LITTER) {
				BlockState state = states.computeIfAbsent(spot.piece(), piece -> state(piece, turn));
				BlockPos pos = state == null ? null : ground(level, new BlockPos(spot.x(), 0, spot.z()).rotate(turn).offset(base), state);
				if (pos != null && !taken.contains(pos) && allowed.test(pos)) {
					spots.add(new Spot(pos, state, Role.LITTER, Fate.PLACED));
				}
			}
		}
		BlockState start = level.getBlockState(base);
		return new TreeSite(spots, base, !level.isOutsideBuildHeight(base) && allowed.test(base) && (givesWay(start) || isSapling(start)));
	}

	/** Where the foot of a tree goes if someone points at this side of this block. */
	public static BlockPos baseAt(Level level, BlockPos hit, Direction side) {
		BlockState there = level.getBlockState(hit);
		if (isSapling(there) || givesWay(there)) {
			return hit;
		}
		BlockPos pos = hit.relative(side);
		// Next to a cliff, down to the ground. Up in the air it stays where it is, for floating islands and the like.
		for (int i = 0; i < 12 && side != Direction.UP; i++) {
			if (!givesWay(level.getBlockState(pos.below(i + 1)))) {
				return pos.below(i);
			}
		}
		return pos;
	}

	private static boolean isSomebodyAt(List<AABB> people, BlockPos pos) {
		for (AABB person : people) {
			if (person.intersects(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isSapling(BlockState state) {
		return TreeKinds.bySapling(state.getBlock().asItem()) != null;
	}

	/** Air, water, grass, flowers and the like. */
	private static boolean givesWay(BlockState state) {
		if (!state.getFluidState().isEmpty() && !state.getFluidState().is(FluidTags.WATER)) {
			return false;
		}
		return state.isAir() || state.canBeReplaced() || state.is(BlockTags.FLOWERS) || state.is(Blocks.SNOW);
	}

	private static Fate fate(Level level, BlockPos pos, BlockState there, BlockState state, Role role, int height) {
		if (level.isOutsideBuildHeight(pos)) {
			return Fate.BLOCKED;
		}
		if (givesWay(there) || isSapling(there)) {
			return Fate.PLACED;
		}
		if (there.is(BlockTags.LEAVES)) {
			return role == Role.WOOD ? Fate.PLACED : Fate.SKIPPED;
		}
		// The foot of a tree may disappear in a slope.
		return role == Role.FOOTING || height <= 1 || there.is(state.getBlock()) ? Fate.SKIPPED : Fate.BLOCKED;
	}

	/** Finds the ground near this height for something that lies on it, or null. */
	private static BlockPos ground(Level level, BlockPos near, BlockState state) {
		for (int y = 3; y >= -4; y--) {
			BlockPos pos = near.above(y);
			BlockState there = level.getBlockState(pos);
			if (there.isAir() && !level.getBlockState(pos.below()).isAir()) {
				return !level.isOutsideBuildHeight(pos) && !level.getBlockState(pos.below()).is(BlockTags.LEAVES) && state.canSurvive(level, pos) ? pos : null;
			}
		}
		return null;
	}

	/** The real block for a piece, or null if this version of the game doesn't have it. */
	private static BlockState state(Piece piece, Rotation turn) {
		Block block = Compat.block(piece.block());
		if (block == null) {
			return null;
		}
		BlockState state = block.defaultBlockState();
		for (String part : piece.properties().isEmpty() ? new String[0] : piece.properties().split(",")) {
			int split = part.indexOf('=');
			Property<?> property = block.getStateDefinition().getProperty(part.substring(0, split));
			if (property != null) {
				state = with(state, property, part.substring(split + 1));
			}
		}
		return state.rotate(turn);
	}

	private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String name) {
		Optional<T> value = property.getValue(name);
		return value.isPresent() ? state.setValue(property, value.get()) : state;
	}

	public List<Spot> spots() {
		return this.spots;
	}

	public BlockPos base() {
		return this.base;
	}

	/** Enough room for a tree that grows here by itself. */
	public boolean hasRoom() {
		return this.rooted && this.woodBlocked <= 0.05 && this.restBlocked <= 0.25;
	}

	/** Enough room for someone who insists. What doesn't fit is left out. */
	public boolean canForce() {
		return this.rooted && this.placed > 0 && this.woodBlocked <= 0.5;
	}

	/** Puts the tree into the world. */
	public List<Change> build(ServerLevel level) {
		List<Change> changes = new ArrayList<>(this.placed);
		if (isSapling(level.getBlockState(this.base))) {
			change(level, this.base, Blocks.AIR.defaultBlockState(), changes);
		}
		for (Spot spot : this.spots) {
			if (spot.fate == Fate.PLACED) {
				BlockState there = level.getBlockState(spot.pos);
				if (there.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
					// Takes the other half of a tall plant along.
					BlockPos half = there.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? spot.pos.above() : spot.pos.below();
					if (level.getBlockState(half).is(there.getBlock())) {
						change(level, half, Blocks.AIR.defaultBlockState(), changes);
					}
				}
				change(level, spot.pos, spot.state, changes);
			}
		}
		return changes;
	}

	private static void change(ServerLevel level, BlockPos pos, BlockState state, List<Change> changes) {
		BlockState before = level.getBlockState(pos);
		if (level.setBlock(pos, state, QUIETLY)) {
			changes.add(new Change(pos, before, state));
		}
	}

	/** Takes back what is still there. Returns how much of it that was, from 0 to 1. */
	public static double undo(ServerLevel level, List<Change> changes) {
		int undone = 0;
		for (int i = changes.size() - 1; i >= 0; i--) {
			Change change = changes.get(i);
			if (level.isLoaded(change.pos) && level.getBlockState(change.pos).is(change.after.getBlock())) {
				level.setBlock(change.pos, change.before, QUIETLY);
				undone++;
			}
		}
		return changes.isEmpty() ? 0 : undone / (double) changes.size();
	}
}
