package dev.unique.render;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.text.Text;
import org.joml.Matrix3x2f;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Drawing and font helpers adapted from Noamm9/NVGRenderer NVG.kt. */
public final class NvgCanvas {
	private record TextureImage(GlTexture source,int image) {}
	private static final Map<Identifier,TextureImage> TEXTURE_IMAGES=new HashMap<>();
	private static final float FONT_SIZE = 8.5f;
	private static final FontRenderContext METRICS = new FontRenderContext(new AffineTransform(), true, true);
	private static final Font FONT = loadFont();
	private static final Font BOLD_FONT = loadFont("rubik-bold.ttf");
	private static Frame frame;

	record Command(float blurRadius, IntConsumer draw) {}
	static final class Frame {
		List<Command> commands = new ArrayList<>();
		int backdropAfter = -1;
		boolean hasBlur;
	}
	private static long vg;
	private static int fontId = -1;
	private static int boldFontId = -1;
	private static ByteBuffer fontBytes;
	private static ByteBuffer boldFontBytes;

	private NvgCanvas() {}

	private static Font loadFont() {
		return loadFont("rubik.ttf");
	}

	private static Font loadFont(String name) {
		try (var input = NvgCanvas.class.getResourceAsStream("/assets/unique/font/" + name)) {
			return Font.createFont(Font.TRUETYPE_FONT, Objects.requireNonNull(input)).deriveFont(FONT_SIZE);
		} catch (Exception e) {
			throw new IllegalStateException("Could not load bundled Rubik", e);
		}
	}

	static long currentContext() { return vg; }

	static long context() {
		if (vg != 0) return vg;
		vg = NanoVGGL3.nvgCreate(NanoVGGL3.NVG_ANTIALIAS);
		if (vg == 0) throw new IllegalStateException("Could not initialize NanoVG");
		try (var input = NvgCanvas.class.getResourceAsStream("/assets/unique/font/rubik.ttf")) {
			byte[] bytes = Objects.requireNonNull(input).readAllBytes();
			fontBytes = MemoryUtil.memAlloc(bytes.length).put(bytes).flip();
			fontId = NanoVG.nvgCreateFontMem(vg, "Rubik", fontBytes, false);
			if (fontId < 0) throw new IllegalStateException("NanoVG rejected Rubik");
			try (var bold = NvgCanvas.class.getResourceAsStream("/assets/unique/font/rubik-bold.ttf")) {
				byte[] data = Objects.requireNonNull(bold).readAllBytes();
				boldFontBytes = MemoryUtil.memAlloc(data.length).put(data).flip();
				boldFontId = NanoVG.nvgCreateFontMem(vg, "Rubik Bold", boldFontBytes, false);
				if (boldFontId < 0) throw new IllegalStateException("NanoVG rejected Rubik Bold");
			}
		} catch (IOException e) {
			close();
			throw new IllegalStateException("Could not read Rubik", e);
		} catch (RuntimeException | LinkageError e) {
			close();
			throw e;
		}
		return vg;
	}

	private static int videoGlId, videoImage;

	public static boolean isActive() {
		return frame != null;
	}

	public static void begin(DrawContext ctx) {
		if (frame != null) throw new IllegalStateException("Nested Unique render frame");
		var next = new Frame();
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		if (w > 0 && h > 0) {
			ctx.state.addSpecialElement(new NvgGuiRenderer.State(0, 0, w, h, null, new ScreenRect(0, 0, w, h), next));
		}
		frame = next;
	}

	public static void end() {
		if (frame == null) return;
		frame.commands = List.copyOf(frame.commands);
		frame = null;
	}

	/** Snapshot the canvas layers recorded so far, e.g. the title scene, instead of the game world. */
	public static void useCanvasBackdrop(DrawContext ctx) {
		if (frame == null) throw new IllegalStateException("Drawing outside a Unique render frame");
		if (frame.backdropAfter >= 0 || frame.hasBlur) {
			throw new IllegalStateException("Choose a Unique backdrop once, before recording glass surfaces");
		}
		frame.backdropAfter = frame.commands.size();
	}

	private static void record(DrawContext ctx, Runnable command) {
		record(ctx, 0, ignored -> command.run());
	}

	private static void record(DrawContext ctx, float radius, IntConsumer command) {
		if (frame == null) throw new IllegalStateException("Drawing outside a Unique render frame");
		var matrix = new Matrix3x2f(ctx.getMatrices());
		var clip = ctx.scissorStack.peekLast();
		frame.hasBlur |= radius > 0;
		frame.commands.add(new Command(radius, image -> {
			NanoVG.nvgSave(vg);
			try {
				if (clip != null) NanoVG.nvgScissor(vg, clip.getLeft(), clip.getTop(), clip.width(), clip.height());
				NanoVG.nvgTransform(vg, matrix.m00(), matrix.m01(), matrix.m10(), matrix.m11(), matrix.m20(), matrix.m21());
				command.accept(image);
			} finally {
				NanoVG.nvgRestore(vg);
			}
		}));
	}

	private static NVGColor color(int argb, MemoryStack stack) {
		return NVGColor.malloc(stack).r((argb >>> 16 & 255) / 255f).g((argb >>> 8 & 255) / 255f)
			.b((argb & 255) / 255f).a((argb >>> 24) / 255f);
	}

	public static void panel(DrawContext ctx, int x, int y, int w, int h, int r, int argb) {
		if (w <= 0 || h <= 0 || argb >>> 24 == 0) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg, x, y, w, h, Math.clamp(r, 0, Math.min(w, h) / 2));
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgFill(vg);
			}
		});
	}

	/** Smooth rounded navigation arrow without a sharp notch gap. */
	public static void roundedArrow(DrawContext ctx, float cx, float cy, float size, int argb) {
		if (size <= 0 || argb >>> 24 == 0) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				float topY = cy - size * .62f;
				float wingX = size * .52f;
				float wingY = cy + size * .48f;
				float notchY = cy + size * .22f;
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgMoveTo(vg, cx, topY);
				NanoVG.nvgLineTo(vg, cx + wingX, wingY);
				NanoVG.nvgLineTo(vg, cx, notchY);
				NanoVG.nvgLineTo(vg, cx - wingX, wingY);
				NanoVG.nvgClosePath(vg);
				NanoVG.nvgLineJoin(vg, NanoVG.NVG_ROUND);
				NanoVG.nvgLineCap(vg, NanoVG.NVG_ROUND);
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgFill(vg);
				NanoVG.nvgStrokeWidth(vg, 1.4f);
				NanoVG.nvgStrokeColor(vg, color(argb, stack));
				NanoVG.nvgStroke(vg);
			}
		});
	}

	/** Clean rounded-corner play triangle for hovered world/server icons. */
	public static void roundedPlayIcon(DrawContext ctx, float x, float y, float size, int argb) {
		if (size <= 0 || argb >>> 24 == 0) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				float left = x + size * .28f;
				float right = x + size * .80f;
				float top = y + size * .18f;
				float bottom = y + size * .82f;
				float midY = y + size * .50f;
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgMoveTo(vg, left, top);
				NanoVG.nvgLineTo(vg, right, midY);
				NanoVG.nvgLineTo(vg, left, bottom);
				NanoVG.nvgClosePath(vg);
				NanoVG.nvgLineJoin(vg, NanoVG.NVG_ROUND);
				NanoVG.nvgLineCap(vg, NanoVG.NVG_ROUND);
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgFill(vg);
				NanoVG.nvgStrokeWidth(vg, 2.2f);
				NanoVG.nvgStrokeColor(vg, color(argb, stack));
				NanoVG.nvgStroke(vg);
			}
		});
	}

	/** Filled vector artwork, including pre-intersected rounded preview masks. */
	public static void circle(DrawContext ctx,float centerX,float centerY,float radius,int argb) {
		if(!(radius>0)||argb>>>24==0)return;
		record(ctx,()->{
			try(var stack=MemoryStack.stackPush()) {
				NanoVG.nvgBeginPath(vg);NanoVG.nvgCircle(vg,centerX,centerY,radius);
				NanoVG.nvgFillColor(vg,color(argb,stack));NanoVG.nvgFill(vg);
			}
		});
	}

	/** Rounded 2D saturation/brightness field for the clean color picker. */
	public static void colorField(DrawContext ctx, int x, int y, int w, int h, int radius, int hueArgb) {
		if (w <= 0 || h <= 0) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				float r = Math.clamp(radius, 0, Math.min(w, h) / 2f);
				var paint = NVGPaint.malloc(stack);
				NanoVG.nvgLinearGradient(vg, x, y, x + w, y, color(0xFFFFFFFF, stack), color(hueArgb | 0xFF000000, stack), paint);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg, x, y, w, h, r);
				NanoVG.nvgFillPaint(vg, paint);
				NanoVG.nvgFill(vg);
				NanoVG.nvgLinearGradient(vg, x, y, x, y + h, color(0x00000000, stack), color(0xFF000000, stack), paint);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg, x, y, w, h, r);
				NanoVG.nvgFillPaint(vg, paint);
				NanoVG.nvgFill(vg);
			}
		});
	}

	/** Rounded vertical hue spectrum strip with pill caps. */
	public static void hueBar(DrawContext ctx, int x, int y, int w, int h, int radius) {
		if (w <= 0 || h <= 0) return;
		int[] stops = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				float cap = Math.min(w / 2f, h / 2f);
				float cx = x + w / 2f;
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgCircle(vg, cx, y + cap, cap);
				NanoVG.nvgFillColor(vg, color(stops[0], stack));
				NanoVG.nvgFill(vg);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgCircle(vg, cx, y + h - cap, cap);
				NanoVG.nvgFillColor(vg, color(stops[stops.length - 1], stack));
				NanoVG.nvgFill(vg);
				float bodyH = Math.max(1f, h - cap * 2f);
				float seg = bodyH / (stops.length - 1);
				for (int i = 0; i < stops.length - 1; i++) {
					float y0 = y + cap + i * seg;
					float y1 = y0 + seg;
					var paint = NVGPaint.malloc(stack);
					NanoVG.nvgLinearGradient(vg, x, y0, x, y1, color(stops[i], stack), color(stops[i + 1], stack), paint);
					NanoVG.nvgBeginPath(vg);
					NanoVG.nvgRect(vg, x, y0, w, seg + .8f);
					NanoVG.nvgFillPaint(vg, paint);
					NanoVG.nvgFill(vg);
				}
			}
		});
	}

	/** Local floating-point clipping follows hover transforms without a screen-pixel seam. */
	public static void filledPanel(DrawContext ctx,int x,int y,int w,int h,int radius,float fraction,int argb) {
		float amount=Math.clamp(fraction,0,1);
		if(amount<=0||w<=0||h<=0)return;
		if(amount>=1){panel(ctx,x,y,w,h,radius,argb);return;}
		record(ctx,()->{
			try(var stack=MemoryStack.stackPush()) {
				float fill=h*amount;
				NanoVG.nvgIntersectScissor(vg,x-1,y+h-fill,w+2,fill+1);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg,x,y,w,h,Math.min(radius,Math.min(w,h)/2f));
				NanoVG.nvgFillColor(vg,color(argb,stack));
				NanoVG.nvgFill(vg);
			}
		});
	}

	/** Samples a cached GPU copy with nearest filtering and clips the full texture to a rounded rect. */
	public static void roundedFullTexture(DrawContext ctx,Identifier texture,int x,int y,int w,int h,int radius) {
		if(w<=0||h<=0)return;
		record(ctx,()->{
			var source=MinecraftClient.getInstance().getTextureManager().getTexture(texture).getGlTexture();
			if(!(source instanceof GlTexture gl)||gl.isClosed())return;
			TextureImage cached=TEXTURE_IMAGES.get(texture);
			if(cached==null||cached.source()!=gl) {
				if(cached!=null)NanoVG.nvgDeleteImage(vg,cached.image());
				int handle=copyPixelTexture(gl);
				if(handle==0)return;
				cached=new TextureImage(gl,handle);TEXTURE_IMAGES.put(texture,cached);
			}
			try(var stack=MemoryStack.stackPush()) {
				var paint=NVGPaint.malloc(stack);
				NanoVG.nvgImagePattern(vg,x,y,w,h,0,cached.image(),1,paint);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg,x,y,w,h,Math.min(radius,Math.min(w,h)/2f));
				NanoVG.nvgFillPaint(vg,paint);NanoVG.nvgFill(vg);
			}
		});
	}

	/** Samples a cached GPU copy with nearest filtering and clips its UV region to a rounded rect. */
	public static void roundedTexture(DrawContext ctx,Identifier texture,int x,int y,int w,int h,int radius,
			int u,int v,int regionWidth,int regionHeight) {
		if(w<=0||h<=0||regionWidth<=0||regionHeight<=0)return;
		record(ctx,()->{
			var source=MinecraftClient.getInstance().getTextureManager().getTexture(texture).getGlTexture();
			if(!(source instanceof GlTexture gl)||gl.isClosed())return;
			TextureImage cached=TEXTURE_IMAGES.get(texture);
			if(cached==null||cached.source()!=gl) {
				if(cached!=null)NanoVG.nvgDeleteImage(vg,cached.image());
				int handle=copyPixelTexture(gl);
				if(handle==0)return;
				cached=new TextureImage(gl,handle);TEXTURE_IMAGES.put(texture,cached);
			}
			try(var stack=MemoryStack.stackPush()) {
				var paint=NVGPaint.malloc(stack);
				float sx=w/(float)regionWidth,sy=h/(float)regionHeight;
				NanoVG.nvgImagePattern(vg,x-u*sx,y-v*sy,gl.getWidth(0)*sx,gl.getHeight(0)*sy,0,cached.image(),1,paint);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg,x,y,w,h,Math.min(radius,Math.min(w,h)/2f));
				NanoVG.nvgFillPaint(vg,paint);NanoVG.nvgFill(vg);
			}
		});
	}

	private static int copyPixelTexture(GlTexture source) {
		// Native NanoVG accepts null image data for allocation; the Java buffer overload does not.
		int image=NanoVG.nnvgCreateImageRGBA(vg,source.getWidth(0),source.getHeight(0),NanoVG.NVG_IMAGE_NEAREST,0L);
		if(image==0)return 0;
		int read=GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
		int texture=GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
		int fbo=GL33C.glGenFramebuffers();
		try {
			GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER,fbo);
			GL33C.glFramebufferTexture2D(GL33C.GL_READ_FRAMEBUFFER,GL33C.GL_COLOR_ATTACHMENT0,GL33C.GL_TEXTURE_2D,source.getGlId(),0);
			if(GL33C.glCheckFramebufferStatus(GL33C.GL_READ_FRAMEBUFFER)!=GL33C.GL_FRAMEBUFFER_COMPLETE) {
				NanoVG.nvgDeleteImage(vg,image);return 0;
			}
			GL33C.glReadBuffer(GL33C.GL_COLOR_ATTACHMENT0);
			GL33C.glBindTexture(GL33C.GL_TEXTURE_2D,NanoVGGL3.nvglImageHandle(vg,image));
			GL33C.glCopyTexSubImage2D(GL33C.GL_TEXTURE_2D,0,0,0,0,0,source.getWidth(0),source.getHeight(0));
			return image;
		} finally {
			GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER,read);
			GL33C.glBindTexture(GL33C.GL_TEXTURE_2D,texture);
			GL33C.glDeleteFramebuffers(fbo);
		}
	}

	public static void shape(DrawContext ctx, java.awt.Shape shape, int argb) {
		shapeGradient(ctx, shape, 0, 1, argb, argb);
	}

	public static void roundedOutline(DrawContext ctx,int x,int y,int w,int h,int radius,float thickness,int argb) {
		record(ctx, () -> {
			try(var stack=MemoryStack.stackPush()) {
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg,x+.5f,y+.5f,w-1,h-1,radius);
				NanoVG.nvgStrokeWidth(vg,thickness);
				NanoVG.nvgStrokeColor(vg,color(argb,stack));
				NanoVG.nvgStroke(vg);
			}
		});
	}

	public static void shapeGradient(DrawContext ctx, java.awt.Shape shape, float top, float bottom, int from, int to) {
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
                var paint = NVGPaint.malloc(stack);
                NanoVG.nvgLinearGradient(vg,0,top,0,bottom,color(from,stack),color(to,stack),paint);
                NanoVG.nvgFillPaint(vg,paint);
                if(shape instanceof java.awt.geom.RoundRectangle2D box) {
                    NanoVG.nvgBeginPath(vg);
                    NanoVG.nvgRoundedRect(vg,(float)box.getX(),(float)box.getY(),(float)box.getWidth(),(float)box.getHeight(),(float)box.getArcWidth()/2);
                    NanoVG.nvgFill(vg);
                } else if(shape instanceof java.awt.geom.Rectangle2D box) {
                    NanoVG.nvgBeginPath(vg);
                    NanoVG.nvgRect(vg,(float)box.getX(),(float)box.getY(),(float)box.getWidth(),(float)box.getHeight());
                    NanoVG.nvgFill(vg);
                } else {
                    NanoVG.nvgShapeAntiAlias(vg,false);
                    for(var triangle:VectorMesh.triangles(shape)) {
                        NanoVG.nvgBeginPath(vg);
                        NanoVG.nvgMoveTo(vg,triangle[0],triangle[1]);
                        NanoVG.nvgLineTo(vg,triangle[2],triangle[3]);
                        NanoVG.nvgLineTo(vg,triangle[4],triangle[5]);
                        NanoVG.nvgClosePath(vg);
                        NanoVG.nvgFill(vg);
                    }
                }
			}
		});
	}

	/** Frost only the rounded surface. Blur radius is in GUI units and tint alpha is independent. */
	public static void glass(DrawContext ctx, int x, int y, int w, int h, int r, float blurRadius, int tintArgb) {
		glass(ctx,x,y,w,h,r,blurRadius,tintArgb,1);
	}

	public static void glass(DrawContext ctx,int x,int y,int w,int h,int r,float blurRadius,int tintArgb,float backdropBrightness) {
		glass(ctx,x,y,w,h,r,blurRadius,tintArgb,backdropBrightness,true);
	}

	/** Keeps a moving/scaling widget on the HUD's existing screen-space blur pass. */
	public static void glassWithScreenBlur(DrawContext ctx,int x,int y,int w,int h,int r,float screenRadius,int tintArgb) {
		glass(ctx,x,y,w,h,r,screenRadius,tintArgb,1,false);
	}

	private static void glass(DrawContext ctx,int x,int y,int w,int h,int r,float blurRadius,int tintArgb,
			float backdropBrightness,boolean scaleRadius) {
		if (w <= 0 || h <= 0) return;
		float radius = Float.isFinite(blurRadius) ? Math.clamp(blurRadius, 0f, 64f) : 0f;
		if (radius == 0) {
			panel(ctx, x, y, w, h, r, tintArgb);
			return;
		}
		int canvasW = ctx.getScaledWindowWidth(), canvasH = ctx.getScaledWindowHeight();
		float screenRadius=scaleRadius ? radius*(float)Math.sqrt(Math.abs(ctx.getMatrices().determinant())) : radius;
        record(ctx, screenRadius, image -> {
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg, x, y, w, h, Math.clamp(r, 0f, Math.min(w, h) / 2f));
				if (image != 0) {
					// The path is already transformed. Anchor the image to the screen, not to the widget.
					NanoVG.nvgSave(vg);
					try {
						NanoVG.nvgResetTransform(vg);
						var paint = NVGPaint.malloc(stack);
						NanoVG.nvgImagePattern(vg, 0, 0, canvasW, canvasH, 0, image, 1, paint);
						float brightness=Math.clamp(backdropBrightness,0,1);
						paint.innerColor().r(brightness).g(brightness).b(brightness);
						paint.outerColor().r(brightness).g(brightness).b(brightness);
						NanoVG.nvgFillPaint(vg, paint);
						NanoVG.nvgFill(vg);
					} finally {
						NanoVG.nvgRestore(vg);
					}
				}
				if (tintArgb >>> 24 != 0) {
					NanoVG.nvgFillColor(vg, color(tintArgb, stack));
					NanoVG.nvgFill(vg);
				}
			}
		});
	}

	/** Stroke polylines from a 20×20 icon grid. Each path contains x,y pairs. */
	public static void stroke(DrawContext ctx, int x, int y, int size, float strokeWidth, int argb, float[][] paths) {
		if (size <= 0 || !(strokeWidth > 0) || argb >>> 24 == 0) return;
		var geometry = paths.clone();
		for (int i = 0; i < geometry.length; i++) geometry[i] = geometry[i].clone();
		float scale = size / 20f;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgBeginPath(vg);
				for (float[] path : geometry) {
					if (path.length < 4 || path.length % 2 != 0) continue;
					NanoVG.nvgMoveTo(vg, x + path[0] * scale, y + path[1] * scale);
					boolean closed = path.length >= 8 && path[0] == path[path.length - 2] && path[1] == path[path.length - 1];
					for (int i = 2; i < path.length - (closed ? 2 : 0); i += 2) {
						NanoVG.nvgLineTo(vg, x + path[i] * scale, y + path[i + 1] * scale);
					}
					if (closed) NanoVG.nvgClosePath(vg);
				}
				NanoVG.nvgLineCap(vg, NanoVG.NVG_ROUND);
				NanoVG.nvgLineJoin(vg, NanoVG.NVG_ROUND);
				NanoVG.nvgStrokeWidth(vg, strokeWidth * scale);
				NanoVG.nvgStrokeColor(vg, color(argb, stack));
				NanoVG.nvgStroke(vg);
			}
		});
	}

	public static void fill(DrawContext ctx, int x1, int y1, int x2, int y2, int argb) {
		panel(ctx, x1, y1, x2 - x1, y2 - y1, 0, argb);
	}

	public static void gradient(DrawContext ctx, int x1, int y1, int x2, int y2, int top, int bottom) {
		gradient(ctx, x1, y1, x2, y2, top, bottom, false);
	}

	public static void horizontalGradient(DrawContext ctx, int x1, int y1, int x2, int y2, int left, int right) {
		gradient(ctx, x1, y1, x2, y2, left, right, true);
	}

	private static void gradient(DrawContext ctx, int x1, int y1, int x2, int y2, int first, int last, boolean horizontal) {
		if (x2 <= x1 || y2 <= y1) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NVGPaint paint = NVGPaint.malloc(stack);
				NanoVG.nvgLinearGradient(vg, x1, y1, horizontal ? x2 : x1, horizontal ? y1 : y2,
					color(first, stack), color(last, stack), paint);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRect(vg, x1, y1, x2 - x1, y2 - y1);
				NanoVG.nvgFillPaint(vg, paint);
				NanoVG.nvgFill(vg);
			}
		});
	}

	/** Masks out the 4 sharp corners of a square texture so it appears cleanly rounded. */
	public static void cornerMask(DrawContext ctx, int x, int y, int width, int height, int radius, int argb) {
		if (width <= 0 || height <= 0 || argb >>> 24 == 0) return;
		float r = Math.clamp(radius, 0f, Math.min(width, height) / 2f);
		if (r <= 0f) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				float x1 = x;
				float y1 = y;
				float x2 = x + width;
				float y2 = y + height;
				NanoVG.nvgBeginPath(vg);
				// Top-left corner wedge
				NanoVG.nvgMoveTo(vg, x1, y1);
				NanoVG.nvgLineTo(vg, x1, y1 + r);
				NanoVG.nvgArc(vg, x1 + r, y1 + r, r, (float) Math.PI, (float) (1.5 * Math.PI), NanoVG.NVG_CW);
				NanoVG.nvgClosePath(vg);
				// Top-right corner wedge
				NanoVG.nvgMoveTo(vg, x2, y1);
				NanoVG.nvgLineTo(vg, x2 - r, y1);
				NanoVG.nvgArc(vg, x2 - r, y1 + r, r, (float) (-0.5 * Math.PI), 0f, NanoVG.NVG_CW);
				NanoVG.nvgClosePath(vg);
				// Bottom-right corner wedge
				NanoVG.nvgMoveTo(vg, x2, y2);
				NanoVG.nvgLineTo(vg, x2, y2 - r);
				NanoVG.nvgArc(vg, x2 - r, y2 - r, r, 0f, (float) (0.5 * Math.PI), NanoVG.NVG_CW);
				NanoVG.nvgClosePath(vg);
				// Bottom-left corner wedge
				NanoVG.nvgMoveTo(vg, x1, y2);
				NanoVG.nvgLineTo(vg, x1 + r, y2);
				NanoVG.nvgArc(vg, x1 + r, y2 - r, r, (float) (0.5 * Math.PI), (float) Math.PI, NanoVG.NVG_CW);
				NanoVG.nvgClosePath(vg);
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgFill(vg);
			}
		});
	}

	public static int width(String text) {
		return (int) Math.ceil(FONT.getStringBounds(text, METRICS).getWidth());
	}
	public static int width(Text text) {
		return (int) Math.ceil((text.getStyle().isBold() ? BOLD_FONT : FONT).getStringBounds(text.getString(), METRICS).getWidth());
	}

	public static String trim(String text, int limit) {
		if (limit <= 0) return "";
		int end = text.length();
		while (end > 0 && width(text.substring(0, end)) > limit) end = text.offsetByCodePoints(end, -1);
		return text.substring(0, end);
	}

	public static List<String> wrap(String text, int limit) {
		var lines = new ArrayList<String>();
		String line = "";
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && width(next) > limit) {
				lines.add(line);
				line = word;
			} else line = next;
		}
		if (!line.isEmpty()) lines.add(line);
		return lines;
	}

	public static void text(DrawContext ctx, TextRenderer ignored, Text text, int x, int y, int argb, boolean shadow) {
		text(ctx, text.getString(), x, y, argb, text.getStyle().isBold());
	}

	public static void text(DrawContext ctx, TextRenderer ignored, String text, int x, int y, int argb, boolean shadow) {
		text(ctx, text, x, y, argb, false);
	}

	private static void text(DrawContext ctx, String text, int x, int y, int argb, boolean bold) {
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgFontFaceId(vg, bold ? boldFontId : fontId);
				NanoVG.nvgFontSize(vg, FONT_SIZE);
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgText(vg, x, y, text);
			}
		});
	}

	public static void shadowText(DrawContext ctx, TextRenderer font, String text, int x, int y, int color) {
		text(ctx, font, text, x, y, color, false);
	}
	public static void centeredText(DrawContext ctx, TextRenderer font, String text, int x, int y, int color) {
		textCentered(ctx, text, x, y, color);
	}

	public static void blurredBackdrop(DrawContext ctx, int x, int y, int w, int h, int r, int glId, int texW, int texH, int tintArgb, float brightness) {
		if (w <= 0 || h <= 0) return;
		if (glId <= 0) {
			panel(ctx, x, y, w, h, r, tintArgb);
			return;
		}
		int canvasW = ctx.getScaledWindowWidth(), canvasH = ctx.getScaledWindowHeight();
		record(ctx, () -> {
			if (videoGlId != glId) {
				if (videoImage != 0) NanoVG.nvgDeleteImage(vg, videoImage);
				videoGlId = glId;
				videoImage = NanoVGGL3.nvglCreateImageFromHandle(vg, glId, texW, texH, NanoVGGL3.NVG_IMAGE_NODELETE);
			}
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg, x, y, w, h, Math.clamp(r, 0f, Math.min(w, h) / 2f));
				if (videoImage != 0) {
					NanoVG.nvgSave(vg);
					try {
						NanoVG.nvgResetTransform(vg);
						double coverScale = Math.max(canvasW / (double) texW, canvasH / (double) texH);
						float drawW = (float) (texW * coverScale);
						float drawH = (float) (texH * coverScale);
						float drawX = (canvasW - drawW) / 2f;
						float drawY = (canvasH - drawH) / 2f;
						var paint = NVGPaint.malloc(stack);
						NanoVG.nvgImagePattern(vg, drawX, drawY, drawW, drawH, 0, videoImage, 1, paint);
						float b = Math.clamp(brightness, 0, 1);
						paint.innerColor().r(b).g(b).b(b);
						paint.outerColor().r(b).g(b).b(b);
						NanoVG.nvgFillPaint(vg, paint);
						NanoVG.nvgFill(vg);
					} finally {
						NanoVG.nvgRestore(vg);
					}
				}
				if (tintArgb >>> 24 != 0) {
					NanoVG.nvgFillColor(vg, color(tintArgb, stack));
					NanoVG.nvgFill(vg);
				}
			}
		});
	}

	public static void textCentered(DrawContext ctx, String text, float centerX, float top, int argb) {
		if (text == null || text.isEmpty() || argb >>> 24 == 0) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgFontFaceId(vg, fontId);
				NanoVG.nvgFontSize(vg, FONT_SIZE);
				NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_CENTER | NanoVG.NVG_ALIGN_TOP);
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgText(vg, centerX, top, text);
				NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_TOP);
			}
		});
	}

	public static void close() {
		if (vg != 0 && videoImage != 0) NanoVG.nvgDeleteImage(vg, videoImage);
		videoImage = 0;
		videoGlId = 0;
		if(vg!=0)for(var texture:TEXTURE_IMAGES.values())NanoVG.nvgDeleteImage(vg,texture.image());
		TEXTURE_IMAGES.clear();
		if (vg != 0) NanoVGGL3.nvgDelete(vg);
		vg = 0;
		fontId = -1;
		boldFontId = -1;
		if (fontBytes != null) MemoryUtil.memFree(fontBytes);
		fontBytes = null;
		if (boldFontBytes != null) MemoryUtil.memFree(boldFontBytes);
		boldFontBytes = null;
	}
}
