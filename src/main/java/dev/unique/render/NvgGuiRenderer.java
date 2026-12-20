package dev.unique.render;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.gl.GlBackend;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.nanovg.NanoVG;

/**
 * Java/Yarn adaptation of Noamm9/NVGRenderer NVGPIP at f4e8272.
 * See THIRD_PARTY/NVGRenderer-LICENSE.txt for Unlicense and Odin BSD notices.
 */
public final class NvgGuiRenderer extends SpecialGuiElementRenderer<NvgGuiRenderer.State> {
	public record State(int x1, int y1, int x2, int y2, ScreenRect scissorArea,
		ScreenRect bounds, List<Runnable> commands) implements SpecialGuiElementRenderState {
		@Override public float scale() { return 1; }
	}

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
			throw new IllegalStateException("Unique NanoVG requires the OpenGL backend");
		}
		int w = color.getWidth(0), h = color.getHeight(0);
		int fbo = texture.getOrCreateFramebuffer(backend.getBufferManager(), depthTexture);
		GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, fbo);
		GlStateManager._viewport(0, 0, w, h);
		try (var stateGuard = new GlState()) {
			GL33C.glBindSampler(0, 0);
			long vg = NvgCanvas.context();
			boolean begun = false;
			try {
				float ratio = w / (float) Math.max(1, state.x2 - state.x1);
				NanoVG.nvgBeginFrame(vg, w / ratio, h / ratio, ratio);
				begun = true;
				NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_TOP);
				for (Runnable command : state.commands) command.run();
				NanoVG.nvgEndFrame(vg);
				begun = false;
			} finally {
				if (begun) NanoVG.nvgCancelFrame(vg);
			}
		}
	}

	@Override
	public void close() {
		super.close();
		NvgCanvas.close();
	}
}
