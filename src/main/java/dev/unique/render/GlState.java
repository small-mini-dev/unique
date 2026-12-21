package dev.unique.render;

import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

/** NanoVG calls OpenGL directly, so Minecraft's cached state must remain valid. */
final class GlState implements AutoCloseable {
	private final int program = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
	private final int vao = GL33C.glGetInteger(GL33C.GL_VERTEX_ARRAY_BINDING);
	private final int arrayBuffer = GL33C.glGetInteger(GL33C.GL_ARRAY_BUFFER_BINDING);
	private final int unpackBuffer = GL33C.glGetInteger(GL33C.GL_PIXEL_UNPACK_BUFFER_BINDING);
	private final int drawFbo = GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);
	private final int readFbo = GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
	private final int activeTexture = GL33C.glGetInteger(GL33C.GL_ACTIVE_TEXTURE);
	private final int texture0, sampler0;
	private final int[] viewport = new int[4], scissor = new int[4];
	private final boolean blend = GL33C.glIsEnabled(GL33C.GL_BLEND);
	private final boolean cull = GL33C.glIsEnabled(GL33C.GL_CULL_FACE);
	private final boolean depth = GL33C.glIsEnabled(GL33C.GL_DEPTH_TEST);
	private final boolean stencil = GL33C.glIsEnabled(GL33C.GL_STENCIL_TEST);
	private final boolean scissorTest = GL33C.glIsEnabled(GL33C.GL_SCISSOR_TEST);
	private final boolean framebufferSrgb = GL33C.glIsEnabled(GL33C.GL_FRAMEBUFFER_SRGB);
	private final int srcRgb = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_RGB);
	private final int dstRgb = GL33C.glGetInteger(GL33C.GL_BLEND_DST_RGB);
	private final int srcAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_ALPHA);
	private final int dstAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_DST_ALPHA);
	private final int equationRgb = GL33C.glGetInteger(GL33C.GL_BLEND_EQUATION_RGB);
	private final int equationAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_EQUATION_ALPHA);
	private final boolean depthWrite = GL33C.glGetBoolean(GL33C.GL_DEPTH_WRITEMASK);
	private final boolean[] colorWrite = new boolean[4];
	private final int frontFace = GL33C.glGetInteger(GL33C.GL_FRONT_FACE);
	private final int cullFace = GL33C.glGetInteger(GL33C.GL_CULL_FACE_MODE);
	private final int unpackAlignment = GL33C.glGetInteger(GL33C.GL_UNPACK_ALIGNMENT);
	private final int unpackRowLength = GL33C.glGetInteger(GL33C.GL_UNPACK_ROW_LENGTH);
	private final int unpackSkipPixels = GL33C.glGetInteger(GL33C.GL_UNPACK_SKIP_PIXELS);
	private final int unpackSkipRows = GL33C.glGetInteger(GL33C.GL_UNPACK_SKIP_ROWS);
	private final Stencil front = new Stencil(false), back = new Stencil(true);

	GlState() {
		GL33C.glGetIntegerv(GL33C.GL_VIEWPORT, viewport);
		GL33C.glGetIntegerv(GL33C.GL_SCISSOR_BOX, scissor);
		try (var stack = MemoryStack.stackPush()) {
			var mask = stack.malloc(4);
			GL33C.glGetBooleanv(GL33C.GL_COLOR_WRITEMASK, mask);
			for (int i = 0; i < 4; i++) colorWrite[i] = mask.get(i) != 0;
		}
		GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
		texture0 = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
		sampler0 = GL33C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
	}

	void restoreFramebufferEncoding() { enable(GL33C.GL_FRAMEBUFFER_SRGB, framebufferSrgb); }

	@Override
	public void close() {
		GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, readFbo);
		GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, drawFbo);
		GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, unpackBuffer);
		GL33C.glUseProgram(program);
		GL33C.glBindVertexArray(vao);
		GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, arrayBuffer);
		GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
		GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture0);
		GL33C.glBindSampler(0, sampler0);
		GL33C.glActiveTexture(activeTexture);
		GL33C.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
		GL33C.glScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
		GL33C.glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
		GL33C.glBlendEquationSeparate(equationRgb, equationAlpha);
		GL33C.glDepthMask(depthWrite);
		GL33C.glColorMask(colorWrite[0], colorWrite[1], colorWrite[2], colorWrite[3]);
		GL33C.glFrontFace(frontFace);
		GL33C.glCullFace(cullFace);
		GL33C.glPixelStorei(GL33C.GL_UNPACK_ALIGNMENT, unpackAlignment);
		GL33C.glPixelStorei(GL33C.GL_UNPACK_ROW_LENGTH, unpackRowLength);
		GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_PIXELS, unpackSkipPixels);
		GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_ROWS, unpackSkipRows);
		restoreFramebufferEncoding();
		front.restore(GL33C.GL_FRONT);
		back.restore(GL33C.GL_BACK);
		enable(GL33C.GL_BLEND, blend);
		enable(GL33C.GL_CULL_FACE, cull);
		enable(GL33C.GL_DEPTH_TEST, depth);
		enable(GL33C.GL_STENCIL_TEST, stencil);
		enable(GL33C.GL_SCISSOR_TEST, scissorTest);
	}

	private static void enable(int capability, boolean value) {
		if (value) GL33C.glEnable(capability);
		else GL33C.glDisable(capability);
	}

	private static final class Stencil {
		private final int function, reference, valueMask, writeMask, fail, depthFail, pass;
		Stencil(boolean back) {
			function = GL33C.glGetInteger(back ? GL33C.GL_STENCIL_BACK_FUNC : GL33C.GL_STENCIL_FUNC);
			reference = GL33C.glGetInteger(back ? GL33C.GL_STENCIL_BACK_REF : GL33C.GL_STENCIL_REF);
			valueMask = GL33C.glGetInteger(back ? GL33C.GL_STENCIL_BACK_VALUE_MASK : GL33C.GL_STENCIL_VALUE_MASK);
			writeMask = GL33C.glGetInteger(back ? GL33C.GL_STENCIL_BACK_WRITEMASK : GL33C.GL_STENCIL_WRITEMASK);
			fail = GL33C.glGetInteger(back ? GL33C.GL_STENCIL_BACK_FAIL : GL33C.GL_STENCIL_FAIL);
			depthFail = GL33C.glGetInteger(back ? GL33C.GL_STENCIL_BACK_PASS_DEPTH_FAIL : GL33C.GL_STENCIL_PASS_DEPTH_FAIL);
			pass = GL33C.glGetInteger(back ? GL33C.GL_STENCIL_BACK_PASS_DEPTH_PASS : GL33C.GL_STENCIL_PASS_DEPTH_PASS);
		}
		void restore(int face) {
			GL33C.glStencilFuncSeparate(face, function, reference, valueMask);
			GL33C.glStencilMaskSeparate(face, writeMask);
			GL33C.glStencilOpSeparate(face, fail, depthFail, pass);
		}
	}
}
