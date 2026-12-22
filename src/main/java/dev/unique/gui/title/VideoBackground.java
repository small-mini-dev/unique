package dev.unique.gui.title;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class VideoBackground {
	private static final int WIDTH = 960, HEIGHT = 540, FPS = 15;
	private static final Identifier TEX_ID = Identifier.of("unique", "gui/title_video");
	private static final long START_NS = System.nanoTime();

	private static NativeImageBackedTexture texture;
	private static boolean registered;
	private static String activeFolder = "";
	private static int activeFrames;
	private static int requestedIndex = -1;
	private static int uploadedIndex = -1;
	private static volatile int readyIndex = -1;
	private static volatile int[] readyPixels;
	private static Thread decoder;

	private VideoBackground() {}

	public static boolean isVideo(String name) {
		return "Portal".equals(name) || "Northern Lights".equals(name);
	}

	public static void render(DrawContext ctx, MinecraftClient client, int screenW, int screenH, String name) {
		String folder = "Portal".equals(name) ? "portal" : "aurora";
		int count = "Portal".equals(name) ? 240 : 158;
		if (!folder.equals(activeFolder)) {
			activeFolder = folder;
			activeFrames = count;
			requestedIndex = -1;
			uploadedIndex = -1;
			readyIndex = -1;
		}
		int target = (int) (((System.nanoTime() - START_NS) * FPS / 1_000_000_000L) % activeFrames);
		if (target != requestedIndex) {
			requestedIndex = target;
			scheduleDecode(folder, target);
		}
		ensureTexture(client);
		int ready = readyIndex;
		int[] pixels = readyPixels;
		if (ready != uploadedIndex && pixels != null && pixels.length == WIDTH * HEIGHT && texture != null) {
			NativeImage img = texture.getImage();
			if (img != null) {
				for (int y = 0; y < HEIGHT; y++) {
					int row = y * WIDTH;
					for (int x = 0; x < WIDTH; x++) img.setColorArgb(x, y, pixels[row + x]);
				}
				texture.upload();
				uploadedIndex = ready;
			}
		}
		if (uploadedIndex >= 0) {
			double scale = Math.max(screenW / (double) WIDTH, screenH / (double) HEIGHT);
			int drawW = (int) Math.ceil(WIDTH * scale);
			int drawH = (int) Math.ceil(HEIGHT * scale);
			int drawX = (screenW - drawW) / 2;
			int drawY = (screenH - drawH) / 2;
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEX_ID, drawX, drawY, 0, 0, drawW, drawH, WIDTH, HEIGHT, WIDTH, HEIGHT);
		}
	}

	private static void ensureTexture(MinecraftClient client) {
		if (registered) return;
		registered = true;
		NativeImage blank = new NativeImage(WIDTH, HEIGHT, false);
		texture = new NativeImageBackedTexture(() -> "Unique title video", blank);
		client.getTextureManager().registerTexture(TEX_ID, texture);
	}

	private static synchronized void scheduleDecode(String folder, int index) {
		if (decoder != null && decoder.isAlive()) return;
		decoder = new Thread(() -> {
			int curFolderIndex = index;
			String curFolder = folder;
			while (true) {
				String path = String.format(Locale.ROOT, "/assets/unique/backgrounds/%s/%03d.jpg", curFolder, curFolderIndex);
				try (InputStream in = VideoBackground.class.getResourceAsStream(path)) {
					if (in != null) {
						BufferedImage bi = ImageIO.read(in);
						if (bi != null && bi.getWidth() == WIDTH && bi.getHeight() == HEIGHT) {
							int[] argb = bi.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
							readyPixels = argb;
							readyIndex = curFolderIndex;
						}
					}
				} catch (Exception ignored) {}
				synchronized (VideoBackground.class) {
					if (requestedIndex == curFolderIndex && activeFolder.equals(curFolder)) break;
					curFolderIndex = requestedIndex;
					curFolder = activeFolder;
				}
			}
		}, "Unique-VideoBg");
		decoder.setDaemon(true);
		decoder.start();
	}
}
