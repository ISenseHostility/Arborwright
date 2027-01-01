import io.github.isensehostility.arborwright.tree.Piece;
import io.github.isensehostility.arborwright.tree.TreeCatalog;
import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreePlan;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Takes pictures of the trees without starting the game, with the textures from a Minecraft jar and from the mod.
 *
 * sheet    <minecraft.jar> <output folder> [kind ...]   one picture per kind, to judge the shapes (seeds: -Dseeds=3)
 * icons    <minecraft.jar> <output folder>              the pictures in the staff's menu
 * row      <minecraft.jar> <output.png> kind/shape[/seed] ...   trees side by side on grass, for the README
 */
public final class TreePictures {
	private static final Map<String, Integer> TINTS = new HashMap<>();
	private static final Map<String, Integer> STAND_INS = Map.of("willow_leaves", 0xA3BE3C, "red_maple_leaves", 0xC8321E, "orange_maple_leaves", 0xE67A1E, "golden_maple_leaves", 0xF0BC30, "willow_strands", 0xA3BE3C, "willow_strands_tip", 0xA3BE3C);
	private static final double[] SUN = unit(0.55, 0.9, 0.35);
	private static ZipFile jar;
	private static final Map<String, int[]> TEXTURES = new HashMap<>();

	static {
		for (String name : new String[]{"oak_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "vine"}) {
			TINTS.put(name, 0x6FA32F);
		}
		TINTS.put("spruce_leaves", 0x619961);
		TINTS.put("birch_leaves", 0x80A755);
		TINTS.put("leaf_litter", 0xA06B3C);
		TINTS.put("grass_block_top", 0x86B453);
	}

	public static void main(String[] args) throws IOException {
		System.setProperty("java.awt.headless", "true");
		jar = new ZipFile(args[1]);
		List<String> rest = List.of(args).subList(3, args.length);
		switch (args[0]) {
			case "sheet" -> sheets(Path.of(args[2]), rest);
			case "icons" -> icons(Path.of(args[2]));
			case "row" -> row(Path.of(args[2]), rest);
			default -> throw new IllegalArgumentException(args[0]);
		}
	}

	private static void sheets(Path folder, List<String> kinds) throws IOException {
		Files.createDirectories(folder);
		int seeds = Integer.getInteger("seeds", 2), size = Integer.getInteger("size", 330);
		for (TreeKind kind : TreeCatalog.KINDS) {
			if (!kinds.isEmpty() && !kinds.contains(kind.id())) {
				continue;
			}
			int count = kind.shapes().size();
			BufferedImage sheet = new BufferedImage(size * count, (size + 16) * seeds, BufferedImage.TYPE_INT_RGB);
			Graphics2D g = sheet.createGraphics();
			g.setFont(new Font("SansSerif", Font.PLAIN, 12));
			for (int i = 0; i < count; i++) {
				TreeShape shape = kind.shapes().get(i);
				for (int seed = 0; seed < seeds; seed++) {
					long start = System.nanoTime();
					TreePlan plan = shape.grow(seed + 1);
					long time = (System.nanoTime() - start) / 1000000;
					g.drawImage(new Scene(plan, true).picture(size, size, 0.6 + seed * 1.9, 0.24, 0, 2), i * size, seed * (size + 16), null);
					g.drawString(kind.id() + "/" + shape.id() + "  " + (plan.maxX() - plan.minX() + 1) + "x" + (plan.maxY() + 1) + "  " + plan.spots().size() + " blocks, " + time + " ms", i * size + 4, (seed + 1) * (size + 16) - 4);
				}
			}
			ImageIO.write(sheet, "png", folder.resolve(kind.id() + ".png").toFile());
		}
	}

	private static void icons(Path folder) throws IOException {
		int size = Integer.getInteger("size", 96);
		Files.createDirectories(folder);
		for (TreeKind kind : TreeCatalog.KINDS) {
			for (TreeShape shape : kind.shapes()) {
				ImageIO.write(new Scene(shape.grow(1), false).picture(size, size, 0.6, 0.22, 0, 4), "png", folder.resolve(kind.id() + "_" + shape.id() + ".png").toFile());
			}
		}
	}

	private static void row(Path file, List<String> names) throws IOException {
		Map<Long, Piece> all = new HashMap<>();
		int at = 0;
		TreePlan last = null;
		for (String name : names) {
			String[] parts = name.split("/");
			TreeKind kind = TreeCatalog.KINDS.stream().filter(k -> k.id().equals(parts[0])).findFirst().orElseThrow();
			TreePlan plan = kind.shape(parts[1]).grow(parts.length > 2 ? Long.parseLong(parts[2]) : 1);
			at += last == null ? 0 : last.maxX() - plan.minX() + 1;
			for (TreePlan.Spot spot : plan.spots()) {
				all.put(Scene.key(spot.x() + at, spot.y(), spot.z()), spot.piece());
			}
			last = plan;
		}
		ImageIO.write(new Scene(all, true).picture(Integer.getInteger("width", 1600), Integer.getInteger("height", 700), Double.parseDouble(System.getProperty("yaw", "0.25")), 0.16, 0xA9D4F5, 3), "png", file.toFile());
	}

	private static double[] unit(double x, double y, double z) {
		double length = Math.sqrt(x * x + y * y + z * z);
		return new double[]{x / length, y / length, z / length};
	}

	private static synchronized int[] texture(String name) {
		return TEXTURES.computeIfAbsent(name, key -> {
			BufferedImage image = null;
			try {
				for (String place : new String[]{"branding/textures/block/", "common/src/main/resources/assets/arborwright/textures/block/"}) {
					if (image == null && Files.exists(Path.of(place + key + ".png"))) {
						image = ImageIO.read(Path.of(place + key + ".png").toFile());
					}
				}
				Integer tint = TINTS.get(key);
				if (image == null) {
					String source = STAND_INS.containsKey(key) ? key.contains("strands") ? "weeping_vines" : "oak_leaves" : key;
					tint = STAND_INS.getOrDefault(key, tint);
					var entry = jar.getEntry("assets/minecraft/textures/block/" + source + ".png");
					if (entry == null) {
						throw new IOException("no texture " + key);
					}
					try (InputStream in = jar.getInputStream(entry)) {
						image = ImageIO.read(in);
					}
				}
				int[] pixels = new int[256];
				for (int i = 0; i < 256; i++) {
					int c = image.getRGB(i % 16, i / 16);
					if (tint != null) {
						c = c & 0xFF000000 | (c >> 16 & 255) * (tint >> 16 & 255) / 255 << 16 | (c >> 8 & 255) * (tint >> 8 & 255) / 255 << 8 | (c & 255) * (tint & 255) / 255;
					}
					pixels[i] = c;
				}
				return pixels;
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	/** Blocks in a grid, and a camera that looks at them. */
	private static final class Scene {
		private final int x0, y0, z0, w, h, d;
		private final Cell[] cells;
		private final boolean ground;

		private record Cell(int shape, int[] side, int[] top, int[] bottom, String properties) {
		}

		static long key(int x, int y, int z) {
			return (long) (x + 2048) << 24 | (long) (y + 512) << 12 | z + 2048;
		}

		Scene(TreePlan plan, boolean ground) {
			this(map(plan), ground);
		}

		private static Map<Long, Piece> map(TreePlan plan) {
			Map<Long, Piece> blocks = new HashMap<>();
			for (TreePlan.Spot spot : plan.spots()) {
				blocks.merge(key(spot.x(), spot.y(), spot.z()), spot.piece(), (a, b) -> a.role() == Piece.Role.LITTER ? b : a);
			}
			return blocks;
		}

		Scene(Map<Long, Piece> blocks, boolean ground) {
			int[] low = {999, 0, 999}, high = {-999, 1, -999};
			for (long key : blocks.keySet()) {
				int[] p = {(int) (key >> 24) - 2048, (int) (key >> 12 & 4095) - 512, (int) (key & 4095) - 2048};
				for (int i = 0; i < 3; i++) {
					low[i] = Math.min(low[i], p[i]);
					high[i] = Math.max(high[i], p[i]);
				}
			}
			low[1] = 0;
			this.x0 = low[0];
			this.y0 = low[1];
			this.z0 = low[2];
			this.w = high[0] - low[0] + 1;
			this.h = high[1] - low[1] + 1;
			this.d = high[2] - low[2] + 1;
			this.cells = new Cell[this.w * this.h * this.d];
			this.ground = ground;
			blocks.forEach((key, piece) -> {
				int x = (int) (key >> 24) - 2048 - this.x0, y = (int) (key >> 12 & 4095) - 512 - this.y0, z = (int) (key & 4095) - 2048 - this.z0;
				if (y >= 0) {
					this.cells[(y * this.d + z) * this.w + x] = cell(piece);
				}
			});
		}

		private static Cell cell(Piece piece) {
			String name = piece.block().substring(piece.block().indexOf(':') + 1), p = piece.properties();
			int shape = 0;
			String side = name, top = null;
			if (name.endsWith("_wood")) {
				side = name.replace("_wood", "_log");
			} else if (name.endsWith("_hyphae")) {
				side = name.replace("_hyphae", "_stem");
			} else if (name.endsWith("_fence")) {
				shape = 1;
				side = name.startsWith("pale") ? "pale_oak_planks" : name.replace("_fence", "_planks");
			} else if (name.equals("mangrove_roots")) {
				side = "mangrove_roots_side";
				top = "mangrove_roots_top";
			} else if (name.endsWith("mushroom_block")) {
				shape = 4;
				top = "mushroom_block_inside";
			} else if (name.equals("vine")) {
				shape = 3;
			} else if (piece.role() == Piece.Role.LITTER) {
				shape = 5;
				side = name.equals("pale_moss_carpet") ? "pale_moss_carpet" : name;
			} else if (piece.role() == Piece.Role.HANGING) {
				shape = 2;
				if (name.equals("cave_vines") || name.equals("cave_vines_plant")) {
					side = p.contains("berries=true") ? name + "_lit" : name;
				} else if (name.equals("mangrove_propagule")) {
					side = "mangrove_propagule_hanging";
				} else if (name.equals("willow_strands") || name.equals("pale_hanging_moss")) {
					side = p.contains("tip=true") ? name + "_tip" : name;
				}
			}
			int[] sides = texture(side), tops = top == null ? sides : texture(top);
			return new Cell(shape, sides, tops, tops, p);
		}

		private Cell at(int x, int y, int z) {
			return x < 0 || y < 0 || z < 0 || x >= this.w || y >= this.h || z >= this.d ? null : this.cells[(y * this.d + z) * this.w + x];
		}

		BufferedImage picture(int width, int height, double yaw, double pitch, int sky, int samples) {
			double[] look = {-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch)};
			double[] right = {Math.cos(yaw), 0, -Math.sin(yaw)};
			double[] up = {right[1] * look[2] - right[2] * look[1], right[2] * look[0] - right[0] * look[2], right[0] * look[1] - right[1] * look[0]};
			double low = 1e9, high = -1e9, left = 1e9, far = -1e9;
			double cx = this.w / 2.0, cz = this.d / 2.0;
			for (int i = 0; i < this.cells.length; i++) {
				if (this.cells[i] == null) {
					continue;
				}
				double x = i % this.w + 0.5 - cx, z = i / this.w % this.d + 0.5 - cz, y = i / this.w / this.d + 0.5;
				double a = x * right[0] + z * right[2], b = x * up[0] + y * up[1] + z * up[2];
				low = Math.min(low, b);
				high = Math.max(high, b);
				left = Math.min(left, a);
				far = Math.max(far, a);
			}
			double scale = Math.max((far - left + 2) / width, (high - low + 2.5) / height), ma = (far + left) / 2, mb = (high + low) / 2;
			BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
			IntStream.range(0, height).parallel().forEach(py -> {
				for (int px = 0; px < width; px++) {
					double[] sum = new double[4];
					for (int s = 0; s < samples * samples; s++) {
						double a = ma + (px + (s % samples + 0.5) / samples - width / 2.0) * scale, b = mb - (py + (s / samples + 0.5) / samples - height / 2.0) * scale;
						double[] from = new double[3];
						for (int i = 0; i < 3; i++) {
							from[i] = right[i] * a + up[i] * b - look[i] * 300;
						}
						from[0] += cx;
						from[2] += cz;
						double[] color = this.trace(from, look);
						if (color == null && sky != 0) {
							double t = py / (double) height;
							color = new double[]{(sky >> 16 & 255) * (1 - t * 0.0) + 40 * t, (sky >> 8 & 255) + 25 * t, (sky & 255)};
						} else if (color == null && this.ground) {
							color = new double[]{186, 215, 240};
						}
						if (color != null) {
							for (int i = 0; i < 3; i++) {
								sum[i] += Math.min(255, color[i]);
							}
							sum[3]++;
						}
					}
					if (sum[3] > 0) {
						int alpha = (int) Math.round(255 * sum[3] / (samples * samples));
						image.setRGB(px, py, alpha << 24 | (int) (sum[0] / sum[3]) << 16 | (int) (sum[1] / sum[3]) << 8 | (int) (sum[2] / sum[3]));
					}
				}
			});
			return image;
		}

		/** The color that a ray ends up at, or null. */
		private double[] trace(double[] from, double[] way) {
			double[] hit = this.march(from, way, false);
			if (hit != null) {
				double light = 0.42 + 0.58 * Math.max(0, hit[4]) * this.sun(hit[1], hit[2], hit[3]);
				double deep = this.open(hit[1], hit[2], hit[3]);
				int c = (int) hit[0];
				double f = light * (0.55 + 0.45 * deep) * 1.22;
				return new double[]{(c >> 16 & 255) * f * 1.02, (c >> 8 & 255) * f, (c & 255) * f * (1.06 - 0.1 * light)};
			}
			if (this.ground && way[1] < 0) {
				double t = -from[1] / way[1], x = from[0] + way[0] * t, z = from[2] + way[2] * t;
				int c = texture("grass_block_top")[(int) (frac(z) * 16) * 16 + (int) (frac(x) * 16)];
				double f = (0.5 + 0.5 * this.sun(x, 0.01, z)) * 1.1;
				double out = Math.max(Math.abs(x - this.w / 2.0) / (this.w / 2.0 + 60), Math.abs(z - this.d / 2.0) / (this.d / 2.0 + 60));
				if (out > 1) {
					return null;
				}
				return new double[]{(c >> 16 & 255) * f, (c >> 8 & 255) * f, (c & 255) * f};
			}
			return null;
		}

		private double sun(double x, double y, double z) {
			return this.march(new double[]{x + SUN[0] * 0.01, y + SUN[1] * 0.01, z + SUN[2] * 0.01}, SUN, true) == null ? 1 : 0.28;
		}

		/** How much open sky there is around a spot. */
		private double open(double x, double y, double z) {
			int free = 0, all = 0;
			int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
			for (int dx = -2; dx <= 2; dx += 2) {
				for (int dz = -2; dz <= 2; dz += 2) {
					for (int dy = 0; dy <= 4; dy += 2) {
						all++;
						Cell cell = this.at(bx + dx, by + dy, bz + dz);
						free += cell == null || cell.shape != 0 ? 1 : 0;
					}
				}
			}
			return Math.min(1, free / (double) all * 1.5);
		}

		private static double frac(double v) {
			return v - Math.floor(v);
		}

		/** Goes from block to block. Returns the color, the spot and how much the surface faces the sun. */
		private double[] march(double[] from, double[] way, boolean shadow) {
			double t = 0;
			double[] size = {this.w, this.h, this.d};
			double out = 1e9;
			for (int i = 0; i < 3; i++) {
				if (Math.abs(way[i]) < 1e-9) {
					if (from[i] < 0 || from[i] > size[i]) {
						return null;
					}
					continue;
				}
				double a = -from[i] / way[i], b = (size[i] - from[i]) / way[i];
				t = Math.max(t, Math.min(a, b));
				out = Math.min(out, Math.max(a, b));
			}
			if (t >= out) {
				return null;
			}
			t += 1e-6;
			int[] p = new int[3], step = new int[3];
			double[] next = new double[3];
			for (int i = 0; i < 3; i++) {
				double v = from[i] + way[i] * t;
				p[i] = (int) Math.floor(v);
				step[i] = way[i] > 0 ? 1 : -1;
				next[i] = Math.abs(way[i]) < 1e-9 ? 1e9 : ((way[i] > 0 ? p[i] + 1 : p[i]) - from[i]) / way[i];
			}
			int side = 0;
			double entry = t;
			for (int i = 0; i < 3; i++) {
				double a = way[i] > 0 ? -from[i] / way[i] : (size[i] - from[i]) / way[i];
				if (Math.abs(a - t) < 1e-4) {
					side = i;
				}
			}
			boolean started = shadow;
			while (t < out) {
				Cell cell = started ? null : this.at(p[0], p[1], p[2]);
				started = false;
				if (cell != null) {
					double[] hit = this.hit(cell, p, from, way, entry, side, Math.min(next[0], Math.min(next[1], next[2])));
					if (hit != null) {
						return hit;
					}
				}
				int i = next[0] < next[1] ? next[0] < next[2] ? 0 : 2 : next[1] < next[2] ? 1 : 2;
				entry = t = next[i];
				side = i;
				p[i] += step[i];
				next[i] += Math.abs(1 / way[i]);
			}
			return null;
		}

		private double[] hit(Cell cell, int[] p, double[] from, double[] way, double entry, int side, double exit) {
			switch (cell.shape) {
				case 0, 4 -> {
					double[] q = spot(from, way, entry);
					double u = side == 0 ? frac(q[2]) : frac(q[0]), v = side == 1 ? frac(q[2]) : 1 - frac(q[1]);
					int[] texture = side != 1 ? cell.side : way[1] < 0 ? cell.top : cell.bottom;
					if (cell.shape == 4) {
						String name = side == 1 ? way[1] < 0 ? "up" : "down" : side == 0 ? way[0] < 0 ? "east" : "west" : way[2] < 0 ? "south" : "north";
						texture = cell.properties.contains(name + "=true") ? cell.side : cell.bottom;
					}
					return pixel(texture, u, v, q, side, way);
				}
				case 1 -> {
					double[] best = box(cell, p, from, way, 0.375, 0, 0.375, 0.625, 1, 0.625, null);
					for (double[] rail : new double[][]{{0.75, 0.9375}, {0.375, 0.5625}}) {
						best = cell.properties.contains("north=true") ? box(cell, p, from, way, 0.4375, rail[0], 0, 0.5625, rail[1], 0.4, best) : best;
						best = cell.properties.contains("south=true") ? box(cell, p, from, way, 0.4375, rail[0], 0.6, 0.5625, rail[1], 1, best) : best;
						best = cell.properties.contains("west=true") ? box(cell, p, from, way, 0, rail[0], 0.4375, 0.4, rail[1], 0.5625, best) : best;
						best = cell.properties.contains("east=true") ? box(cell, p, from, way, 0.6, rail[0], 0.4375, 1, rail[1], 0.5625, best) : best;
					}
					return best;
				}
				case 2 -> {
					for (int k = 0; k < 2; k++) {
						// The planes x = z and x = 1 - z.
						double nx = k == 0 ? 1 : 1, nz = k == 0 ? -1 : 1, off = k == 0 ? p[0] - p[2] : p[0] + p[2] + 1;
						double along = way[0] * nx + way[2] * nz;
						double t = (off - from[0] * nx - from[2] * nz) / along;
						if (Math.abs(along) > 1e-9 && t >= entry && t <= exit) {
							double[] q = spot(from, way, t);
							double[] hit = pixel(cell.side, frac(q[0]), 1 - frac(q[1]), q, 1, way);
							if (hit != null) {
								return hit;
							}
						}
					}
					return null;
				}
				case 3 -> {
					double[] best = null;
					for (String name : new String[]{"north", "south", "west", "east"}) {
						if (cell.properties.contains(name + "=true")) {
							int axis = name.equals("north") || name.equals("south") ? 2 : 0;
							double plane = p[axis] + (name.equals("north") || name.equals("west") ? 0.05 : 0.95);
							double t = (plane - from[axis]) / way[axis];
							if (t >= entry && t <= exit) {
								double[] q = spot(from, way, t);
								double[] hit = pixel(cell.side, axis == 0 ? frac(q[2]) : frac(q[0]), 1 - frac(q[1]), q, axis, way);
								best = hit == null ? best : hit;
							}
						}
					}
					return best;
				}
				default -> {
					double t = (p[1] + 0.05 - from[1]) / way[1];
					if (t < entry || t > exit) {
						return null;
					}
					double[] q = spot(from, way, t);
					return pixel(cell.side, frac(q[0]), frac(q[2]), q, 1, new double[]{0, -1, 0});
				}
			}
		}

		private static double[] spot(double[] from, double[] way, double t) {
			return new double[]{from[0] + way[0] * t, from[1] + way[1] * t, from[2] + way[2] * t};
		}

		private static double[] box(Cell cell, int[] p, double[] from, double[] way, double x1, double y1, double z1, double x2, double y2, double z2, double[] best) {
			double[] low = {p[0] + x1, p[1] + y1, p[2] + z1}, high = {p[0] + x2, p[1] + y2, p[2] + z2};
			double in = -1e9, out = 1e9;
			int side = 0;
			for (int i = 0; i < 3; i++) {
				double a = (low[i] - from[i]) / way[i], b = (high[i] - from[i]) / way[i];
				if (Math.min(a, b) > in) {
					in = Math.min(a, b);
					side = i;
				}
				out = Math.min(out, Math.max(a, b));
			}
			if (in > out || in < 0) {
				return best;
			}
			double[] q = spot(from, way, in);
			double[] hit = pixel(cell.side, side == 0 ? frac(q[2]) : frac(q[0]), side == 1 ? frac(q[2]) : 1 - frac(q[1]), q, side, way);
			if (best != null && hit != null) {
				double was = 0, now = 0;
				for (int i = 0; i < 3; i++) {
					was += (best[i + 1] - from[i]) * way[i];
					now += (hit[i + 1] - from[i]) * way[i];
				}
				return was < now ? best : hit;
			}
			return hit == null ? best : hit;
		}

		private static double[] pixel(int[] texture, double u, double v, double[] q, int side, double[] way) {
			int c = texture[Math.min(15, (int) (v * 16)) * 16 + Math.min(15, (int) (u * 16))];
			if (c >>> 24 < 30) {
				return null;
			}
			double sign = way[side] > 0 ? -1 : 1;
			return new double[]{c & 0xFFFFFF, q[0] + (side == 0 ? sign * 0.002 : 0), q[1] + (side == 1 ? sign * 0.002 : 0), q[2] + (side == 2 ? sign * 0.002 : 0), sign * SUN[side] * 1.15 + 0.12};
		}
	}
}
