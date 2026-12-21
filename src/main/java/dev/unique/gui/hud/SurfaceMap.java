package dev.unique.gui.hud;

import dev.unique.render.NvgCanvas;
import java.util.Arrays;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

/** Bounded sample of the client's already-loaded surface; no entities or chunk loads. */
public final class SurfaceMap {
	private static final int GRID = 17, STEP = 3, CELL = 3, PERIOD = 8;
	private static final double HALF_SIZE = 25, CORNER = 6;
	private final int[] terrain = new int[GRID * GRID];
	private ClientWorld world;
	private ClientPlayerEntity player;
	private int centerX, centerZ, remaining;

	public void clear() {
		if (world == null) return;
		world = null;
		player = null;
		remaining = 0;
		Arrays.fill(terrain, 0);
	}

	public void tick(ClientWorld nextWorld, ClientPlayerEntity nextPlayer) {
		if (world != nextWorld || player != nextPlayer) {
			clear();
			world = nextWorld;
			player = nextPlayer;
		}
		if (remaining > 0) {
			remaining--;
			return;
		}
		remaining = PERIOD - 1;
		var here = player.getBlockPos();
		centerX = here.getX();
		centerZ = here.getZ();
		var pos = new BlockPos.Mutable();
		// The 48-block bounding span intersects at most four chunks in either axis.
		int firstX = (centerX - GRID / 2 * STEP) >> 4;
		int firstZ = (centerZ - GRID / 2 * STEP) >> 4;
		int cols = ((centerX + GRID / 2 * STEP) >> 4) - firstX + 1;
		int rows = ((centerZ + GRID / 2 * STEP) >> 4) - firstZ + 1;
		var chunks = new WorldChunk[cols * rows];
		var manager = world.getChunkManager();
		for (int dz = 0; dz < rows; dz++) for (int dx = 0; dx < cols; dx++) {
			chunks[dz * cols + dx] = manager.getChunk(firstX + dx, firstZ + dz, ChunkStatus.FULL, false);
		}
		for (int z = 0; z < GRID; z++) for (int x = 0; x < GRID; x++) {
			int i = z * GRID + x;
			terrain[i] = 0;
			int wx = centerX + (x - GRID / 2) * STEP;
			int wz = centerZ + (z - GRID / 2) * STEP;
			var chunk = chunks[((wz >> 4) - firstZ) * cols + ((wx >> 4) - firstX)];
			if (chunk == null) continue;
			int wy = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, wx & 15, wz & 15);
			if (wy < world.getBottomY()) continue;
			pos.set(wx, wy, wz);
			int color = chunk.getBlockState(pos).getMapColor(world, pos).color;
			if (color != 0) terrain[i] = 0x48000000 | (color & 0xFFFFFF);
		}
	}

	public void draw(DrawContext ctx, ClientWorld currentWorld, ClientPlayerEntity currentPlayer, int cx, int cy) {
		if (world != currentWorld || player != currentPlayer || world == null) return;
		double shiftX = centerX + .5 - currentPlayer.getX(), shiftZ = centerZ + .5 - currentPlayer.getZ();
		// Leave the glass face empty until refreshed after a teleport rather than flash old terrain.
		if (Math.abs(shiftX) > 8 || Math.abs(shiftZ) > 8) return;
		for (int z = 0; z < GRID; z++) for (int x = 0; x < GRID; x++) {
			int color = terrain[z * GRID + x];
			if (color == 0) continue;
			int px = (int) Math.round((x - GRID / 2) * CELL + shiftX * CELL / STEP - CELL / 2.0);
			int py = (int) Math.round((z - GRID / 2) * CELL + shiftZ * CELL / STEP - CELL / 2.0);
			double fx=Math.abs(px+CELL/2.0)+CELL/2.0, fy=Math.abs(py+CELL/2.0)+CELL/2.0;
            double qx=Math.max(0,fx-(HALF_SIZE-CORNER)), qy=Math.max(0,fy-(HALF_SIZE-CORNER));
            if(fx>HALF_SIZE || fy>HALF_SIZE || qx*qx+qy*qy>CORNER*CORNER) continue;
			NvgCanvas.fill(ctx, cx + px, cy + py, cx + px + CELL, cy + py + CELL, color);
		}
	}
}
