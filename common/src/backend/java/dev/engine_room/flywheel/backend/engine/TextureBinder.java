package dev.engine_room.flywheel.backend.engine;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL33C;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlSampler;
import com.mojang.renderpearl.backend.opengl.GlTexture;

import dev.engine_room.flywheel.backend.Samplers;
import dev.engine_room.flywheel.backend.gl.GlUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class TextureBinder {
	public static void bind(int unit, Identifier textureId, @Nullable GpuSampler sampler) {
		GpuTextureView texture = Minecraft.getInstance()
				.getTextureManager()
				.getTexture(textureId)
				.textureView();

		bind(unit, texture, sampler);
	}

	public static void bind(int unit, GpuTextureView textureView, @Nullable GpuSampler sampler) {
		var sm = GlUtil.stateManager();
		sm._activeTexture(GL33C.GL_TEXTURE0 + unit);
		GlTexture texture = (GlTexture) textureView.texture();
		int target;
		if ((texture.usage() & GpuTexture.USAGE_CUBEMAP_COMPATIBLE) != 0) {
			target = GL33C.GL_TEXTURE_CUBE_MAP;
			GL33C.glBindTexture(target, texture.glId());
		} else {
			target = GL33C.GL_TEXTURE_2D;
			sm._bindTexture(texture.glId());
		}

		if (sampler != null) {
			GL33C.glBindSampler(unit, ((GlSampler) sampler).getId());
			GL33C.glTexParameteri(target, GL33C.GL_TEXTURE_BASE_LEVEL, textureView.baseMipLevel());
			GL33C.glTexParameteri(target, GL33C.GL_TEXTURE_MAX_LEVEL, textureView.baseMipLevel() + textureView.mipLevels() - 1);
		}
	}

	public static void bindLightAndOverlay() {
		var gameRenderer = Minecraft.getInstance().gameRenderer;
		GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		bind(Samplers.OVERLAY.number, gameRenderer.overlayTexture().getTextureView(), sampler);
		bind(Samplers.LIGHT.number, gameRenderer.lightmap(), sampler);
	}

	public static void bindRenderTarget(RenderTarget target) {
		GlDevice glDevice = GlUtil.getGlDevice();
		FrameBufferAttachment colorAttachment = (GlTexture) target.getColorTexture();
		FrameBufferAttachment depthAttachment = (GlTexture) target.getDepthTexture();
		int fbo = glDevice.frameBufferCache().getFbo(
				glDevice.directStateAccess(),
				List.of(colorAttachment),
				depthAttachment
		);
		glDevice.stateManager()._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, fbo);
	}
}
