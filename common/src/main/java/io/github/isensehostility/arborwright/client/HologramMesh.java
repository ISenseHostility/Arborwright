package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.HologramEntity;
import io.github.isensehostility.arborwright.TreeSite;
import io.github.isensehostility.arborwright.TreeSite.Fate;
import io.github.isensehostility.arborwright.tree.Piece.Role;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The faces of a see-through tree. They are collected once, and then drawn from here in every frame. */
public final class HologramMesh {
	public interface Corners {
		void add(float x, float y, float z, float u, float v, int color, Direction side);
	}

	private static final Direction[] SIDES = Direction.values();
	/** Per face: four corners with a position and a place in the texture each. */
	private static final int STEP = 20;
	/** How much of a face is there. */
	private static final float ALPHA = 0.48F;
	/** For flat pictures, which are seen from both sides. */
	private static final int FLAT = -1;
	/** How far the red of a block that doesn't fit sticks out of the one that is in its place. */
	private static final float STICK_OUT = 0.01F;

	private static final int RED = 0xFF3A2E;

	private static HologramMesh last;

	private final TreeSite site;
	private float[] corners = new float[STEP * 2048];
	private int[] colors = new int[2048];
	private byte[] sides = new byte[2048];
	private int faces;

	private HologramMesh(TreeSite site) {
		this.site = site;
	}

	/** The faces of the tree that this entity shows, or null. */
	public static HologramMesh of(HologramEntity entity) {
		TreeSite site = entity.site;
		ClientLevel level = Minecraft.getInstance().level;
		if (site == null || level == null) {
			return null;
		}
		if (last == null || last.site != site) {
			last = new HologramMesh(site);
			last.collect(level);
		}
		return last;
	}

	static void forget() {
		last = null;
	}

	private void collect(ClientLevel level) {
		List<TreeSite.Spot> spots = this.site.spots();
		// Faces between two blocks of the tree can't be seen, and there are a lot of them.
		Map<BlockPos, TreeSite.Spot> full = new HashMap<>();
		for (TreeSite.Spot spot : spots) {
			if (spot.fate() != Fate.SKIPPED && isFull(level, spot)) {
				full.put(spot.pos(), spot);
			}
		}
		BlockPos base = this.site.base();
		boolean refused = !this.site.canForce();
		Map<BlockState, TextureAtlasSprite> sprites = new HashMap<>();
		for (TreeSite.Spot spot : spots) {
			if (spot.fate() == Fate.SKIPPED) {
				continue;
			}
			BlockPos pos = spot.pos();
			TextureAtlasSprite sprite = sprites.computeIfAbsent(spot.state(), ClientCompat::sprite);
			int color = refused || spot.fate() == Fate.BLOCKED ? RED : ClientCompat.tint(level, pos, spot.state());
			float x = pos.getX() - base.getX(), y = pos.getY() - base.getY(), z = pos.getZ() - base.getZ();
			if (full.get(pos) == spot) {
				boolean blocked = spot.fate() == Fate.BLOCKED;
				float low = blocked ? -STICK_OUT : 0, high = 1 - low;
				for (Direction side : SIDES) {
					TreeSite.Spot next = full.get(pos.relative(side));
					if (next == null || blocked && next.fate() != Fate.BLOCKED) {
						this.face(side, x, y, z, low, low, low, high, high, high, sprite, color);
					}
				}
				continue;
			}
			VoxelShape shape = spot.state().getShape(level, pos);
			List<AABB> boxes = shape.toAabbs();
			if (isCross(spot, boxes)) {
				this.cross(x, y, z, sprite, color);
				continue;
			}
			for (AABB box : boxes) {
				for (Direction side : SIDES) {
					this.face(side, x, y, z, (float) box.minX, (float) box.minY, (float) box.minZ, (float) box.maxX, (float) box.maxY, (float) box.maxZ, sprite, color);
				}
			}
		}
	}

	private static boolean isFull(ClientLevel level, TreeSite.Spot spot) {
		return spot.state().is(BlockTags.LEAVES) || Block.isShapeFullBlock(spot.state().getShape(level, spot.pos()));
	}

	/** Strands, flowers and the like are made of two flat pictures that cross each other. Vines and fences aren't. */
	private static boolean isCross(TreeSite.Spot spot, List<AABB> boxes) {
		if (spot.role() != Role.HANGING && spot.role() != Role.ACCENT || boxes.size() != 1) {
			return false;
		}
		AABB box = boxes.get(0);
		return box.maxX - box.minX > 0.2 && box.maxZ - box.minZ > 0.2;
	}

	private void cross(float x, float y, float z, TextureAtlasSprite sprite, int color) {
		float near = 0.1F, far = 0.9F;
		this.quad(null, sprite, color, 0, 0, 1, 1, x + near, y, z + near, x + near, y + 1, z + near, x + far, y + 1, z + far, x + far, y, z + far);
		this.quad(null, sprite, color, 0, 0, 1, 1, x + near, y, z + far, x + near, y + 1, z + far, x + far, y + 1, z + near, x + far, y, z + near);
	}

	private void face(Direction side, float x, float y, float z, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sprite, int color) {
		float l = x + x0, r = x + x1, b = y + y0, t = y + y1, n = z + z0, f = z + z1;
		// The corners go around the face: bottom left, bottom right, top right, top left, seen from outside.
		switch (side) {
			case NORTH -> this.quad(side, sprite, color, 1 - x1, 1 - y1, 1 - x0, 1 - y0, r, b, n, r, t, n, l, t, n, l, b, n);
			case SOUTH -> this.quad(side, sprite, color, x0, 1 - y1, x1, 1 - y0, l, b, f, l, t, f, r, t, f, r, b, f);
			case WEST -> this.quad(side, sprite, color, z0, 1 - y1, z1, 1 - y0, l, b, n, l, t, n, l, t, f, l, b, f);
			case EAST -> this.quad(side, sprite, color, 1 - z1, 1 - y1, 1 - z0, 1 - y0, r, b, f, r, t, f, r, t, n, r, b, n);
			case UP -> this.quad(side, sprite, color, x0, z0, x1, z1, l, t, f, l, t, n, r, t, n, r, t, f);
			case DOWN -> this.quad(side, sprite, color, x0, 1 - z1, x1, 1 - z0, l, b, n, l, b, f, r, b, f, r, b, n);
		}
	}

	/** The corners are bottom left, top left, top right and bottom right of the texture. Without a side, it's seen from both. */
	private void quad(Direction side, TextureAtlasSprite sprite, int color, float u0, float v0, float u1, float v1, float... points) {
		if (this.faces == this.colors.length) {
			this.corners = Arrays.copyOf(this.corners, this.corners.length * 2);
			this.colors = Arrays.copyOf(this.colors, this.faces * 2);
			this.sides = Arrays.copyOf(this.sides, this.faces * 2);
		}
		for (int i = 0; i < 4; i++) {
			int at = this.faces * STEP + i * 5;
			this.corners[at] = points[i * 3];
			this.corners[at + 1] = points[i * 3 + 1];
			this.corners[at + 2] = points[i * 3 + 2];
			this.corners[at + 3] = Mth.lerp(i < 2 ? u0 : u1, sprite.getU0(), sprite.getU1());
			this.corners[at + 4] = Mth.lerp(i == 0 || i == 3 ? v1 : v0, sprite.getV0(), sprite.getV1());
		}
		this.colors[this.faces] = color;
		this.sides[this.faces++] = (byte) (side == null ? FLAT : side.ordinal());
	}

	/** Gives out the corners of all faces that point to the camera, four at a time. The ones on the far side would make the tree look solid. */
	public void forEachCorner(Matrix4f pose, Corners out) {
		// The camera is at 0 0 0 in the pose, so this is where it is for the tree.
		Vector3f camera = new Matrix4f(pose).invert().transformPosition(new Vector3f());
		float pulse = 0.5F + 0.5F * Mth.sin((System.currentTimeMillis() % 2400L) / 2400F * Mth.TWO_PI);
		int alpha = (int) (255 * (ALPHA + 0.12F * pulse)) << 24;
		float shine = 0.3F + 0.16F * pulse;
		for (int i = 0; i < this.faces; i++) {
			Direction side = this.sides[i] == FLAT ? null : SIDES[this.sides[i]];
			if (side != null && this.pointsAway(i * STEP, side, camera)) {
				continue;
			}
			int color = this.colors[i];
			// A bit of light blue on top, so that nobody takes it for a real tree. What doesn't fit stays red.
			float glow = color == RED ? 0 : shine;
			int red = (int) Mth.lerp(glow, color >> 16 & 255, 150), green = (int) Mth.lerp(glow, color >> 8 & 255, 225), blue = (int) Mth.lerp(glow, color & 255, 255);
			int mixed = alpha | red << 16 | green << 8 | blue;
			for (int at = i * STEP, end = at + STEP; at < end; at += 5) {
				out.add(this.corners[at], this.corners[at + 1], this.corners[at + 2], this.corners[at + 3], this.corners[at + 4], mixed, side == null ? Direction.UP : side);
			}
		}
	}

	private boolean pointsAway(int at, Direction side, Vector3f camera) {
		return (camera.x - this.corners[at]) * side.getStepX() + (camera.y - this.corners[at + 1]) * side.getStepY() + (camera.z - this.corners[at + 2]) * side.getStepZ() <= 0;
	}

	public int faces() {
		return this.faces;
	}
}
