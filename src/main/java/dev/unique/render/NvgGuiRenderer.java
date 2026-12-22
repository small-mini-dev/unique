package dev.unique.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlBackend;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.opengl.GL33C;
import org.slf4j.LoggerFactory;

/**
 * Java/Yarn adaptation of Noamm9/NVGRenderer NVGPIP at f4e8272.
 * See THIRD_PARTY/NVGRenderer-LICENSE.txt for Unlicense and Odin BSD notices.
 */
public final class NvgGuiRenderer extends SpecialGuiElementRenderer<NvgGuiRenderer.State> {
	public record State(int x1, int y1, int x2, int y2, ScreenRect scissorArea,
		ScreenRect bounds, NvgCanvas.Frame frame) implements SpecialGuiElementRenderState {
		@Override public float scale() { return 1; }
	}

	private final BackdropBlur blur = new BackdropBlur();
	private boolean blurFailed;

	public NvgGuiRenderer(VertexConsumerProvider.Immediate consumers) { super(consumers); }
	@Override public Class<State> getElementClass() { return State.class; }
	@Override protected String getName() { return "unique_nanovg"; }
	@Override protected float getYOffset(int height, int scale) { return height / 2f; }

	@Override
	protected void render(State state, MatrixStack matrices) {
		var color = RenderSystem.outputColorTextureOverride;
		var depth = RenderSystem.outputDepthTextureOverride;
		if (!(RenderSystem.getDevice() instanceof GlBackend backend) || color == null || depth == null
			|| !(color.texture() instanceof GlTexture texture) || !(depth.texture() instanceof GlTexture depthTexture)) {
			return;
		}
		int w = color.getWidth(0), h = color.getHeight(0);
		int logicalW = state.x2 - state.x1, logicalH = state.y2 - state.y1;
		var frame = state.frame;
		if (w <= 0 || h <= 0 || logicalW <= 0 || logicalH <= 0 || frame.commands.isEmpty()) return;
		float ratio = Math.max(w / (float) logicalW, h / (float) logicalH);
		// One scene image serves every frosted surface. Per-widget radii used to blur the
		// entire framebuffer again on every radius switch, even for a tiny moving label.
		float sharedRadius = 0;
		for (var command : frame.commands) sharedRadius = Math.max(sharedRadius, command.blurRadius());

		try (var guard = new GlState()) {
			int fbo = texture.getOrCreateFramebuffer(backend.getBufferManager(), depthTexture);
			GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, 0);
			GL33C.glBindSampler(0, 0);
			long vg = NvgCanvas.context();
			boolean begun = false;
			boolean captured = false;
			int image = 0;
			try {
				if (frame.hasBlur && frame.backdropAfter < 0 && !blurFailed) {
					var client = MinecraftClient.getInstance();
					if (client.world != null && client.getFramebuffer().getColorAttachment() instanceof GlTexture scene
						&& !scene.isClosed() && scene.getGlId() != texture.getGlId()) {
						captured = capture(vg, scene.getGlId(), w, h);
						if (captured) image = blur.blur(sharedRadius, logicalW, logicalH);
					}
				}
				for (int i = 0; i < frame.commands.size(); i++) {
					if (frame.hasBlur && !blurFailed && i == frame.backdropAfter && begun) {
						NanoVG.nvgEndFrame(vg);
						begun = false;
						captured = capture(vg, texture.getGlId(), w, h);
						if (captured) image = blur.blur(sharedRadius, logicalW, logicalH);
					}
					var command = frame.commands.get(i);
					float radius = command.blurRadius();
					if (!begun) {
						// Raw GL operations leave Mojang's cached state untouched; the guard restores it.
						GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, fbo);
						GL33C.glViewport(0, 0, w, h);
						GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
						GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, 0);
						GL33C.glBindSampler(0, 0);
						GL33C.glBlendEquationSeparate(GL33C.GL_FUNC_ADD, GL33C.GL_FUNC_ADD);
						guard.restoreFramebufferEncoding();
						NanoVG.nvgBeginFrame(vg, logicalW, logicalH, ratio);
						begun = true;
						NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_TOP);
					}
					command.draw().accept(radius > 0 ? image : 0);
				}
				if (begun) NanoVG.nvgEndFrame(vg);
				begun = false;
			} finally {
				if (begun) NanoVG.nvgCancelFrame(vg);
			}
		}
	}

	private boolean capture(long vg, int source, int w, int h) {
		try {
			blur.capture(vg, source, w, h);
			return true;
		} catch (RuntimeException e) {
			blurFailed = true;
			blur.close(vg);
			LoggerFactory.getLogger("unique").warn("Backdrop blur unavailable; drawing tint only", e);
			return false;
		}
	}

	@Override
	public void close() {
		try {
			blur.close(NvgCanvas.currentContext());
			NvgCanvas.close();
		} finally {
			super.close();
		}
	}
}
