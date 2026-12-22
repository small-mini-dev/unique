package dev.unique.render;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;

/** A clean snapshot and two separable blur passes, owned by a single GUI renderer. */
final class BackdropBlur {
	private static final int CAPTURE = 0, HORIZONTAL = 1, VERTICAL = 2;
	private final int[] textures = new int[3];
	private final int[] framebuffers = new int[3];
	private int width, height, program, vao, sampler, image, stepUniform;
	private long ownerVg;
	private int tapsUniform, countUniform, centerUniform;
	private BlurKernel kernel=BlurKernel.of(1);

	void capture(long vg, int sourceTexture, int frameWidth, int frameHeight) {
		initialize();
		resize(vg, (frameWidth + 1) / 2, (frameHeight + 1) / 2);
		draw(sourceTexture, CAPTURE, 0, 0);
	}

	int blur(float radius, int logicalWidth, int logicalHeight) {
		// Cover every source texel. Sparse, radius-scaled taps produce a grid at large radii.
		kernel=BlurKernel.of(radius*1.5f*(width/(float)logicalWidth+height/(float)logicalHeight));
		draw(textures[CAPTURE], HORIZONTAL, 1f/width, 0);
		draw(textures[HORIZONTAL], VERTICAL, 0, 1f/height);
		return image;
	}

	private void draw(int input, int output, float dx, float dy) {
		GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, framebuffers[output]);
		GL33C.glViewport(0, 0, width, height);
		GL33C.glDisable(GL33C.GL_BLEND);
		GL33C.glDisable(GL33C.GL_DEPTH_TEST);
		GL33C.glDisable(GL33C.GL_STENCIL_TEST);
		GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
		GL33C.glDisable(GL33C.GL_CULL_FACE);
		GL33C.glDisable(GL33C.GL_FRAMEBUFFER_SRGB);
		GL33C.glColorMask(true, true, true, true);
		GL33C.glUseProgram(program);
		GL33C.glBindVertexArray(vao);
		GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
		GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, input);
		GL33C.glBindSampler(0, sampler);
		GL33C.glUniform2f(stepUniform, dx, dy);
		GL33C.glUniform2fv(tapsUniform,kernel.taps());
		GL33C.glUniform1i(countUniform,kernel.pairs());
		GL33C.glUniform1f(centerUniform,kernel.center());
		GL33C.glDrawArrays(GL33C.GL_TRIANGLES, 0, 3);
	}

	private void initialize() {
		if (program != 0) return;
		int vertex = 0, fragment = 0, candidate = 0;
		try {
			vertex = shader(GL33C.GL_VERTEX_SHADER, "backdrop.vert");
			fragment = shader(GL33C.GL_FRAGMENT_SHADER, "backdrop.frag");
			candidate = GL33C.glCreateProgram();
			GL33C.glAttachShader(candidate, vertex);
			GL33C.glAttachShader(candidate, fragment);
			GL33C.glLinkProgram(candidate);
			if (GL33C.glGetProgrami(candidate, GL33C.GL_LINK_STATUS) == GL33C.GL_FALSE) {
				throw new IllegalStateException("Unique backdrop program: " + GL33C.glGetProgramInfoLog(candidate));
			}
			GL33C.glUseProgram(candidate);
			GL33C.glUniform1i(GL33C.glGetUniformLocation(candidate, "source"), 0);
			stepUniform = GL33C.glGetUniformLocation(candidate, "stepUv");
			tapsUniform=GL33C.glGetUniformLocation(candidate,"taps[0]");
			countUniform=GL33C.glGetUniformLocation(candidate,"pairCount");
			centerUniform=GL33C.glGetUniformLocation(candidate,"centerWeight");
			vao = GL33C.glGenVertexArrays();
			sampler = GL33C.glGenSamplers();
			GL33C.glSamplerParameteri(sampler, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR);
			GL33C.glSamplerParameteri(sampler, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
			GL33C.glSamplerParameteri(sampler, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
			GL33C.glSamplerParameteri(sampler, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
			program = candidate;
			candidate = 0;
		} finally {
			if (candidate != 0) GL33C.glDeleteProgram(candidate);
			if (vertex != 0) GL33C.glDeleteShader(vertex);
			if (fragment != 0) GL33C.glDeleteShader(fragment);
		}
	}

	private static int shader(int type, String name) {
		String source;
		try (var input = BackdropBlur.class.getResourceAsStream("/assets/unique/shaders/" + name)) {
			if (input == null) throw new IOException("Resource not found: " + name);
			source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new IllegalStateException("Could not load Unique backdrop shader", e);
		}
		int shader = GL33C.glCreateShader(type);
		GL33C.glShaderSource(shader, source);
		GL33C.glCompileShader(shader);
		if (GL33C.glGetShaderi(shader, GL33C.GL_COMPILE_STATUS) == GL33C.GL_TRUE) return shader;
		String log = GL33C.glGetShaderInfoLog(shader);
		GL33C.glDeleteShader(shader);
		throw new IllegalStateException("Unique backdrop shader " + name + ": " + log);
	}

	private void resize(long vg, int w, int h) {
		if (w == width && h == height && vg == ownerVg) return;
		freeTargets(vg);
		ownerVg = vg;
		for (int i = 0; i < textures.length; i++) {
			textures[i] = GL33C.glGenTextures();
			GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, textures[i]);
			GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA8, w, h, 0,
				GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, 0L);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
			framebuffers[i] = GL33C.glGenFramebuffers();
			GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, framebuffers[i]);
			GL33C.glFramebufferTexture2D(GL33C.GL_DRAW_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0,
				GL33C.GL_TEXTURE_2D, textures[i], 0);
			if (GL33C.glCheckFramebufferStatus(GL33C.GL_DRAW_FRAMEBUFFER) != GL33C.GL_FRAMEBUFFER_COMPLETE) {
				throw new IllegalStateException("Incomplete Unique backdrop framebuffer");
			}
		}
		// The GL texture remains ours; NanoVG must not delete it while removing its image wrapper.
		image = NanoVGGL3.nvglCreateImageFromHandle(vg, textures[VERTICAL], w, h,
			NanoVG.NVG_IMAGE_FLIPY | NanoVGGL3.NVG_IMAGE_NODELETE);
		if (image == 0) throw new IllegalStateException("Could not register Unique backdrop texture in NanoVG");
		width = w;
		height = h;
	}

	private void freeTargets(long vg) {
		if (image != 0 && vg != 0) NanoVG.nvgDeleteImage(vg, image);
		image = 0;
		for (int i = 0; i < textures.length; i++) {
			if (framebuffers[i] != 0) GL33C.glDeleteFramebuffers(framebuffers[i]);
			if (textures[i] != 0) GL33C.glDeleteTextures(textures[i]);
			framebuffers[i] = 0;
			textures[i] = 0;
		}
		width = height = 0;
	}

	void close(long vg) {
		freeTargets(vg);
		if (sampler != 0) GL33C.glDeleteSamplers(sampler);
		if (vao != 0) GL33C.glDeleteVertexArrays(vao);
		if (program != 0) GL33C.glDeleteProgram(program);
		program = vao = sampler = 0;
	}
}
