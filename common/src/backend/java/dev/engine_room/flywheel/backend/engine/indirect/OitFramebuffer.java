package dev.engine_room.flywheel.backend.engine.indirect;

import java.util.List;

import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL46;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.GlConst;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.backend.opengl.GlTexture;

import dev.engine_room.flywheel.backend.NoiseTextures;
import dev.engine_room.flywheel.backend.Samplers;
import dev.engine_room.flywheel.backend.compile.OitPrograms;
import dev.engine_room.flywheel.backend.gl.GlCompat;
import dev.engine_room.flywheel.backend.gl.GlStateTracker;
import dev.engine_room.flywheel.backend.gl.GlTextureUnit;
import dev.engine_room.flywheel.backend.gl.GlUtil;
import net.minecraft.client.Minecraft;

public class OitFramebuffer {
	public static final float[] CLEAR_TO_ZERO = {0, 0, 0, 0};
	public static final int[] DEPTH_RANGE_DRAW_BUFFERS = {GL33C.GL_COLOR_ATTACHMENT0};
	public static final int[] RENDER_TRANSMITTANCE_DRAW_BUFFERS = {GL46.GL_COLOR_ATTACHMENT1, GL46.GL_COLOR_ATTACHMENT2, GL46.GL_COLOR_ATTACHMENT3, GL46.GL_COLOR_ATTACHMENT4};
	public static final int[] ACCUMULATE_DRAW_BUFFERS = {GL46.GL_COLOR_ATTACHMENT5};
	public static final int[] DEPTH_ONLY_DRAW_BUFFERS = {};

	private final OitPrograms programs;
	private final int vao;

	public int fbo = -1;
	public int depthBounds = -1;
	public int coefficients = -1;
	public int accumulate = -1;

	private int lastWidth = -1;
	private int lastHeight = -1;

	public OitFramebuffer(OitPrograms programs) {
		this.programs = programs;
		if (GlCompat.SUPPORTS_DSA) {
			vao = GL46.glCreateVertexArrays();
		} else {
			vao = GL33C.glGenVertexArrays();
		}
	}

	/**
	 * Set up the framebuffer.
	 */
	public void prepare() {
		RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();

		maybeResizeFBO(renderTarget.width, renderTarget.height);

		var sm = GlUtil.stateManager();

		Samplers.COEFFICIENTS.makeActive();
		// Bind zero to state manager to make sure we clear its internal state
		sm._bindTexture(0);
		GL33C.glBindTexture(GL33C.GL_TEXTURE_2D_ARRAY, coefficients);

		Samplers.DEPTH_RANGE.makeActive();
		sm._bindTexture(depthBounds);

		Samplers.NOISE.makeActive();
		sm._bindTexture(NoiseTextures.BLUE_NOISE_ID != -1 ? NoiseTextures.BLUE_NOISE_ID : 0);

		sm._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, fbo);
		GlTexture depthTexture = (GlTexture) renderTarget.getDepthTexture();
		GL33C.glFramebufferTexture(GL33C.GL_FRAMEBUFFER, GL33C.GL_DEPTH_ATTACHMENT, depthTexture != null ? depthTexture.glId() : 0, 0);
	}

	/**
	 * Render out the min and max depth per fragment.
	 */
	public void depthRange() {
		var sm = GlUtil.stateManager();
		// No depth writes, but we'll still use the depth test.
		sm._depthMask(false);
		sm._colorMask(ColorTargetState.WRITE_ALL);
		sm._enableBlend(0);
		sm._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
		sm._blendEquationSeparate(GL33C.GL_MAX, GL33C.GL_MAX);

		float far = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState.depthFar;

		if (GlCompat.SUPPORTS_DSA) {
			GL46.glNamedFramebufferDrawBuffers(fbo, DEPTH_RANGE_DRAW_BUFFERS);
			GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 0, new float[]{-far, -far, 0, 0});
		} else {
			GL33C.glDrawBuffers(DEPTH_RANGE_DRAW_BUFFERS);
			GL33C.glClearColor(-far, -far, 0, 0);
			GlStateManager._clear(GL33C.GL_COLOR_BUFFER_BIT);
		}
	}

	/**
	 * Generate the coefficients to the transmittance function.
	 */
	public void renderTransmittance() {
		var sm = GlUtil.stateManager();
		// No depth writes, but we'll still use the depth test
		sm._depthMask(false);
		sm._colorMask(ColorTargetState.WRITE_ALL);
		sm._enableBlend(0);
		sm._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
		sm._blendEquationSeparate(GL33C.GL_FUNC_ADD, GL33C.GL_FUNC_ADD);

		if (GlCompat.SUPPORTS_DSA) {
			GL46.glNamedFramebufferDrawBuffers(fbo, RENDER_TRANSMITTANCE_DRAW_BUFFERS);

			GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 0, CLEAR_TO_ZERO);
			GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 1, CLEAR_TO_ZERO);
			GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 2, CLEAR_TO_ZERO);
			GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 3, CLEAR_TO_ZERO);
		} else {
			GL33C.glDrawBuffers(RENDER_TRANSMITTANCE_DRAW_BUFFERS);
			GL33C.glClearColor(0, 0, 0, 0);
			GlStateManager._clear(GL33C.GL_COLOR_BUFFER_BIT);
		}
	}

	/**
	 * If any fragment has its transmittance fall off to zero, search the transmittance
	 * function to determine at what depth that occurs and write out to the depth buffer.
	 */
	public void renderDepthFromTransmittance() {
		var sm = GlUtil.stateManager();
		// Only write to depth, not color.
		sm._depthMask(true);
		sm._colorMask(ColorTargetState.WRITE_NONE);
		sm._disableBlend(0);
		sm._depthFunc(GlConst.GL_ALWAYS);

		if (GlCompat.SUPPORTS_DSA) {
			GL46.glNamedFramebufferDrawBuffers(fbo, DEPTH_ONLY_DRAW_BUFFERS);
		} else {
			GL33C.glDrawBuffers(DEPTH_ONLY_DRAW_BUFFERS);
		}

		programs.getOitDepthProgram()
				.bind();

		drawFullscreenQuad();
	}

	/**
	 * Sample the transmittance function and accumulate.
	 */
	public void accumulate() {
		var sm = GlUtil.stateManager();
		// No depth writes, but we'll still use the depth test
		sm._depthMask(false);
		sm._colorMask(ColorTargetState.WRITE_ALL);
		sm._enableBlend(0);
		sm._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
		sm._blendEquationSeparate(GL33C.GL_FUNC_ADD, GL33C.GL_FUNC_ADD);

		if (GlCompat.SUPPORTS_DSA) {
			GL46.glNamedFramebufferDrawBuffers(fbo, ACCUMULATE_DRAW_BUFFERS);

			GL46.glClearNamedFramebufferfv(fbo, GL46.GL_COLOR, 0, CLEAR_TO_ZERO);
		} else {
			GL33C.glDrawBuffers(ACCUMULATE_DRAW_BUFFERS);
			GL33C.glClearColor(0, 0, 0, 0);
			GlStateManager._clear(GL33C.GL_COLOR_BUFFER_BIT);
		}
	}

	/**
	 * Composite the accumulated luminance onto the main framebuffer.
	 */
	public void composite() {
		bindRenderTarget(Minecraft.getInstance().gameRenderer.mainRenderTarget());

		var sm = GlUtil.stateManager();
		sm._depthMask(true);
		sm._colorMask(ColorTargetState.WRITE_ALL);
		sm._enableBlend(0);
		sm._blendFuncSeparate(GlConst.GL_SRC_ALPHA, GlConst.GL_ONE_MINUS_SRC_ALPHA, GlConst.GL_ONE, GlConst.GL_ONE_MINUS_SRC_ALPHA);
		sm._blendEquationSeparate(GL33C.GL_FUNC_ADD, GL33C.GL_FUNC_ADD);
		sm._depthFunc(GlConst.GL_ALWAYS);

		GlTextureUnit.T0.makeActive();
		sm._bindTexture(accumulate);

		programs.getOitCompositeProgram()
				.bind();

		drawFullscreenQuad();

		bindRenderTarget(Minecraft.getInstance().gameRenderer.mainRenderTarget());
	}

	private static void bindRenderTarget(RenderTarget target) {
		GlDevice glDevice = GlUtil.getGlDevice();
		GlTexture colorTexture = (GlTexture) target.getColorTexture();
		FrameBufferAttachment depthAttachment = (GlTexture) target.getDepthTexture();
		int fbo = glDevice.frameBufferCache().getFbo(
				glDevice.directStateAccess(),
				List.of(colorTexture),
				depthAttachment
		);
		glDevice.stateManager()._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, fbo);
		GL33C.glViewport(0, 0, colorTexture.getWidth(0), colorTexture.getHeight(0));
	}

	public void delete() {
		deleteTextures();
		GL33C.glDeleteVertexArrays(vao);
	}

	private void drawFullscreenQuad() {
		// Empty VAO, the actual full screen triangle is generated in the vertex shader
		GlStateTracker.bindVao(vao);

		GL33C.glDrawArrays(GlConst.GL_TRIANGLES, 0, 3);
	}

	private void deleteTextures() {
		var sm = GlUtil.stateManager();
		if (depthBounds != -1) {
			sm._deleteTexture(depthBounds);
		}
		if (coefficients != -1) {
			sm._deleteTexture(coefficients);
		}
		if (accumulate != -1) {
			sm._deleteTexture(accumulate);
		}
		if (fbo != -1) {
			sm._glDeleteFramebuffers(fbo);
		}

		// We sometimes get the same texture ID back when creating new textures,
		// so bind zero to clear the GlStateManager
		Samplers.COEFFICIENTS.makeActive();
		sm._bindTexture(0);
		Samplers.DEPTH_RANGE.makeActive();
		sm._bindTexture(0);
	}

	private void maybeResizeFBO(int width, int height) {
		if (lastWidth == width && lastHeight == height) {
			return;
		}

		lastWidth = width;
		lastHeight = height;

		deleteTextures();

		if (GlCompat.SUPPORTS_DSA) {
			fbo = GL46.glCreateFramebuffers();

			depthBounds = GL46.glCreateTextures(GL46.GL_TEXTURE_2D);
			coefficients = GL46.glCreateTextures(GL46.GL_TEXTURE_2D_ARRAY);
			accumulate = GL46.glCreateTextures(GL46.GL_TEXTURE_2D);

			GL46.glTextureStorage2D(depthBounds, 1, GL33C.GL_RG32F, width, height);
			GL46.glTextureStorage3D(coefficients, 1, GL33C.GL_RGBA16F, width, height, 4);
			GL46.glTextureStorage2D(accumulate, 1, GL33C.GL_RGBA16F, width, height);

			GL46.glNamedFramebufferTexture(fbo, GL33C.GL_COLOR_ATTACHMENT0, depthBounds, 0);
			GL46.glNamedFramebufferTextureLayer(fbo, GL33C.GL_COLOR_ATTACHMENT1, coefficients, 0, 0);
			GL46.glNamedFramebufferTextureLayer(fbo, GL33C.GL_COLOR_ATTACHMENT2, coefficients, 0, 1);
			GL46.glNamedFramebufferTextureLayer(fbo, GL33C.GL_COLOR_ATTACHMENT3, coefficients, 0, 2);
			GL46.glNamedFramebufferTextureLayer(fbo, GL33C.GL_COLOR_ATTACHMENT4, coefficients, 0, 3);
			GL46.glNamedFramebufferTexture(fbo, GL33C.GL_COLOR_ATTACHMENT5, accumulate, 0);
		} else {
			var sm = GlUtil.stateManager();
			fbo = GL46.glGenFramebuffers();

			depthBounds = sm._genTexture();
			coefficients = sm._genTexture();
			accumulate = sm._genTexture();

			GlTextureUnit.T0.makeActive();
			sm._bindTexture(0);

			sm._bindTexture(depthBounds);
			GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RG32F, width, height, 0, GL46.GL_RGBA, GL46.GL_BYTE, 0);

			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MIN_FILTER, GlConst.GL_NEAREST);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MAG_FILTER, GlConst.GL_NEAREST);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_S, GlConst.GL_CLAMP_TO_EDGE);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_T, GlConst.GL_CLAMP_TO_EDGE);

			GL33C.glBindTexture(GL33C.GL_TEXTURE_2D_ARRAY, coefficients);
			GL33C.glTexImage3D(GL33C.GL_TEXTURE_2D_ARRAY, 0, GL33C.GL_RGBA16F, width, height, 4, 0, GL46.GL_RGBA, GL46.GL_BYTE, 0);

			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GlConst.GL_TEXTURE_MIN_FILTER, GlConst.GL_NEAREST);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GlConst.GL_TEXTURE_MAG_FILTER, GlConst.GL_NEAREST);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GlConst.GL_TEXTURE_WRAP_S, GlConst.GL_CLAMP_TO_EDGE);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GlConst.GL_TEXTURE_WRAP_T, GlConst.GL_CLAMP_TO_EDGE);

			sm._bindTexture(accumulate);
			GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA16F, width, height, 0, GL46.GL_RGBA, GL46.GL_BYTE, 0);

			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MIN_FILTER, GlConst.GL_NEAREST);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MAG_FILTER, GlConst.GL_NEAREST);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_S, GlConst.GL_CLAMP_TO_EDGE);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GlConst.GL_TEXTURE_WRAP_T, GlConst.GL_CLAMP_TO_EDGE);

			sm._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, fbo);

			GL46.glFramebufferTexture(GL33C.GL_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0, depthBounds, 0);
			GL46.glFramebufferTextureLayer(GL33C.GL_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT1, coefficients, 0, 0);
			GL46.glFramebufferTextureLayer(GL33C.GL_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT2, coefficients, 0, 1);
			GL46.glFramebufferTextureLayer(GL33C.GL_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT3, coefficients, 0, 2);
			GL46.glFramebufferTextureLayer(GL33C.GL_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT4, coefficients, 0, 3);
			GL46.glFramebufferTexture(GL33C.GL_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT5, accumulate, 0);
		}
	}
}
