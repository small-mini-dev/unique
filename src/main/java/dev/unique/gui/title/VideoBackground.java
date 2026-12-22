package dev.unique.gui.title;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class VideoBackground {
	private static final int WIDTH = 1280, HEIGHT = 720, FPS = 30;
	public static final int BLUR_W = 160, BLUR_H = 90;
	private static final int FRAMES = 315;
	private static final Identifier TEX_ID = Identifier.of("unique", "gui/title_video");
	private static final Identifier TEX_BLUR_ID = Identifier.of("unique", "gui/title_video_blur");
	private static final long START_NS = System.nanoTime();

	private static NativeImageBackedTexture texture, blurTexture;
	private static boolean registered;
	private static int requestedIndex = -1;
	private static int uploadedIndex = -1;
	private static int uploadedBlurIndex = -1;
	private static volatile int readyIndex = -1;
	private static volatile int[] readyPixels;
	private static volatile int[] readyBlurPixels;
	private static Thread decoder;

	private VideoBackground() {}

	public static boolean isVideo(String name) {
		return "Northern Lights".equals(name);
	}

	public static int blurGlId() {
		if (uploadedBlurIndex < 0 || blurTexture == null) return 0;
		return blurTexture.getGlTexture() instanceof GlTexture gl ? gl.getGlId() : 0;
	}

	public static void render(DrawContext ctx, MinecraftClient client, int screenW, int screenH, String name) {
		renderFrame(ctx, client, screenW, screenH, false);
	}

	public static void prepareBlur(MinecraftClient client) {
		int target = (int) (((System.nanoTime() - START_NS) * FPS / 1_000_000_000L) % FRAMES);
		if (target != requestedIndex) {
			requestedIndex = target;
			scheduleDecode(target);
		}
		ensureTexture(client);
		int ready = readyIndex;
		if (ready != uploadedBlurIndex && readyBlurPixels != null && readyBlurPixels.length == BLUR_W * BLUR_H && blurTexture != null) {
			NativeImage img = blurTexture.getImage();
			if (img != null) {
				for (int y = 0; y < BLUR_H; y++) {
					int row = y * BLUR_W;
					for (int x = 0; x < BLUR_W; x++) img.setColorArgb(x, y, readyBlurPixels[row + x]);
				}
				blurTexture.upload();
				uploadedBlurIndex = ready;
			}
		}
	}

	private static void renderFrame(DrawContext ctx, MinecraftClient client, int screenW, int screenH, boolean blurred) {
		int target = (int) (((System.nanoTime() - START_NS) * FPS / 1_000_000_000L) % FRAMES);
		if (target != requestedIndex) {
			requestedIndex = target;
			scheduleDecode(target);
		}
		ensureTexture(client);
		int ready = readyIndex;
		if (ready != uploadedBlurIndex && readyBlurPixels != null && readyBlurPixels.length == BLUR_W * BLUR_H && blurTexture != null) {
			NativeImage img = blurTexture.getImage();
			if (img != null) {
				for (int y = 0; y < BLUR_H; y++) {
					int row = y * BLUR_W;
					for (int x = 0; x < BLUR_W; x++) img.setColorArgb(x, y, readyBlurPixels[row + x]);
				}
				blurTexture.upload();
				uploadedBlurIndex = ready;
			}
		}
		if (!blurred && ready != uploadedIndex && readyPixels != null && readyPixels.length == WIDTH * HEIGHT && texture != null) {
			NativeImage img = texture.getImage();
			if (img != null) {
				for (int y = 0; y < HEIGHT; y++) {
					int row = y * WIDTH;
					for (int x = 0; x < WIDTH; x++) img.setColorArgb(x, y, readyPixels[row + x]);
				}
				texture.upload();
				uploadedIndex = ready;
			}
		}
		if (blurred) {
			if (uploadedBlurIndex >= 0) drawCover(ctx, TEX_BLUR_ID, screenW, screenH, BLUR_W, BLUR_H);
		} else {
			if (uploadedIndex >= 0) drawCover(ctx, TEX_ID, screenW, screenH, WIDTH, HEIGHT);
		}
	}

	private static void drawCover(DrawContext ctx, Identifier id, int screenW, int screenH, int texW, int texH) {
		double scale = Math.max(screenW / (double) texW, screenH / (double) texH);
		int drawW = (int) Math.ceil(texW * scale);
		int drawH = (int) Math.ceil(texH * scale);
		int drawX = (screenW - drawW) / 2;
		int drawY = (screenH - drawH) / 2;
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, drawX, drawY, 0, 0, drawW, drawH, texW, texH, texW, texH);
	}

	private static void ensureTexture(MinecraftClient client) {
		if (registered) return;
		registered = true;
		texture = new NativeImageBackedTexture(() -> "Unique title video", new NativeImage(WIDTH, HEIGHT, false));
		blurTexture = new NativeImageBackedTexture(() -> "Unique title video blur", new NativeImage(BLUR_W, BLUR_H, false));
		client.getTextureManager().registerTexture(TEX_ID, texture);
		client.getTextureManager().registerTexture(TEX_BLUR_ID, blurTexture);
	}

	private static int[] downsampleBlur(int[] src) {
		int[] dst = new int[BLUR_W * BLUR_H];
		int sx = WIDTH / BLUR_W, sy = HEIGHT / BLUR_H;
		for (int y = 0; y < BLUR_H; y++) {
			for (int x = 0; x < BLUR_W; x++) {
				int r = 0, g = 0, b = 0, count = 0;
				for (int dy = 0; dy < sy; dy += 2) {
					int row = (y * sy + dy) * WIDTH + x * sx;
					for (int dx = 0; dx < sx; dx += 2) {
						int c = src[row + dx];
						r += (c >>> 16) & 255;
						g += (c >>> 8) & 255;
						b += c & 255;
						count++;
					}
				}
				dst[y * BLUR_W + x] = 0xFF000000 | ((r / count) << 16) | ((g / count) << 8) | (b / count);
			}
		}
		int[] tmp = new int[BLUR_W * BLUR_H];
		for (int pass = 0; pass < 3; pass++) {
			for (int y = 0; y < BLUR_H; y++) {
				int row = y * BLUR_W;
				for (int x = 0; x < BLUR_W; x++) {
					int r = 0, g = 0, b = 0, n = 0;
					for (int k = -3; k <= 3; k++) {
						int nx = Math.clamp(x + k, 0, BLUR_W - 1);
						int c = dst[row + nx];
						r += (c >>> 16) & 255;
						g += (c >>> 8) & 255;
						b += c & 255;
						n++;
					}
					tmp[row + x] = 0xFF000000 | ((r / n) << 16) | ((g / n) << 8) | (b / n);
				}
			}
			for (int y = 0; y < BLUR_H; y++) {
				for (int x = 0; x < BLUR_W; x++) {
					int r = 0, g = 0, b = 0, n = 0;
					for (int k = -3; k <= 3; k++) {
						int ny = Math.clamp(y + k, 0, BLUR_H - 1);
						int c = tmp[ny * BLUR_W + x];
						r += (c >>> 16) & 255;
						g += (c >>> 8) & 255;
						b += c & 255;
						n++;
					}
					dst[y * BLUR_W + x] = 0xFF000000 | ((r / n) << 16) | ((g / n) << 8) | (b / n);
				}
			}
		}
		return dst;
	}

	private static synchronized void scheduleDecode(int index) {
		if (decoder != null && decoder.isAlive()) return;
		decoder = new Thread(() -> {
			int curIndex = index;
			while (true) {
				String path = String.format(Locale.ROOT, "/assets/unique/backgrounds/aurora/%03d.jpg", curIndex);
				try (InputStream in = VideoBackground.class.getResourceAsStream(path)) {
					if (in != null) {
						BufferedImage bi = ImageIO.read(in);
						if (bi != null && bi.getWidth() == WIDTH && bi.getHeight() == HEIGHT) {
							int[] argb = bi.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
							readyPixels = argb;
							readyBlurPixels = downsampleBlur(argb);
							readyIndex = curIndex;
						}
					}
				} catch (Exception ignored) {}
				synchronized (VideoBackground.class) {
					if (requestedIndex == curIndex) break;
					curIndex = requestedIndex;
				}
			}
		}, "Unique-VideoBg");
		decoder.setDaemon(true);
		decoder.start();
	}
}
