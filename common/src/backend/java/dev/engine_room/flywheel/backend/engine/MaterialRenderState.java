package dev.engine_room.flywheel.backend.engine;

import java.util.Comparator;

import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL33C;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.backend.opengl.GlConst;

import dev.engine_room.flywheel.api.material.DepthTest;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.material.WriteMask;
import dev.engine_room.flywheel.backend.Samplers;
import dev.engine_room.flywheel.backend.gl.GlUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;

public final class MaterialRenderState {
	public static final Comparator<Material> COMPARATOR = MaterialRenderState::compare;

	private MaterialRenderState() {
	}

	public static void setup(Material material) {
		setupTexture(material);
		setupBackfaceCulling(material.backfaceCulling());
		setupPolygonOffset(material.polygonOffset());
		setupDepthTest(material.depthTest());
		setupTransparency(material.transparency());
		setupWriteMask(material.writeMask());
	}

	public static void setupOit(Material material) {
		setupTexture(material);
		setupBackfaceCulling(material.backfaceCulling());
		setupPolygonOffset(material.polygonOffset());
		setupDepthTest(material.depthTest());

		WriteMask mask = material.writeMask();
		boolean writeColor = mask.color();
		GlUtil.stateManager()._colorMask(writeColor ? ColorTargetState.WRITE_ALL : ColorTargetState.WRITE_NONE);
	}

	private static void setupTexture(Material material) {
		TextureHandle texture = Minecraft.getInstance()
				.getTextureManager()
				.getTexture(material.texture());

		FilterMode filterMode = material.blur() ? FilterMode.LINEAR : FilterMode.NEAREST;
		GpuSampler defaultSampler = texture.sampler();
		GpuSampler sampler = RenderSystem.getSamplerCache()
				.getSampler(defaultSampler.getAddressModeU(), defaultSampler.getAddressModeV(), filterMode, filterMode, material.mipmap());

		TextureBinder.bind(Samplers.DIFFUSE.number, texture.textureView(), sampler);
	}

	private static void setupBackfaceCulling(boolean backfaceCulling) {
		var sm = GlUtil.stateManager();
		if (backfaceCulling) {
			sm._enableCull();
		} else {
			sm._disableCull();
		}
	}

	private static void setupPolygonOffset(boolean polygonOffset) {
		var sm = GlUtil.stateManager();
		if (polygonOffset) {
			// MC 26.4 uses reverse-Z depth (near=1.0, far=0.0), so positive bias pulls closer.
			sm._polygonOffset(1.0F, 10.0F);
			sm._enablePolygonOffset();
		} else {
			sm._polygonOffset(0.0F, 0.0F);
			sm._disablePolygonOffset();
		}
	}

	private static void setupDepthTest(DepthTest depthTest) {
		var sm = GlUtil.stateManager();
		// MC 26.4 uses reverse-Z depth (near=1.0, far=0.0), so LESS/LEQUAL map to GL_GREATER/GL_GEQUAL.
		switch (depthTest) {
		case OFF -> {
			sm._disableDepthTest();
		}
		case NEVER -> {
			sm._enableDepthTest();
			sm._depthFunc(GL33C.GL_NEVER);
		}
		case LESS -> {
			sm._enableDepthTest();
			sm._depthFunc(GlConst.GL_GREATER);
		}
		case EQUAL -> {
			sm._enableDepthTest();
			sm._depthFunc(GlConst.GL_EQUAL);
		}
		case LEQUAL -> {
			sm._enableDepthTest();
			sm._depthFunc(GlConst.GL_GEQUAL);
		}
		case GREATER -> {
			sm._enableDepthTest();
			sm._depthFunc(GlConst.GL_LESS);
		}
		case NOTEQUAL -> {
			sm._enableDepthTest();
			sm._depthFunc(GL33C.GL_NOTEQUAL);
		}
		case GEQUAL -> {
			sm._enableDepthTest();
			sm._depthFunc(GlConst.GL_LEQUAL);
		}
		case ALWAYS -> {
			sm._enableDepthTest();
			sm._depthFunc(GlConst.GL_ALWAYS);
		}
		}
	}

	private static void setupTransparency(Transparency transparency) {
		var sm = GlUtil.stateManager();
		switch (transparency) {
		case OPAQUE -> {
			sm._disableBlend(0);
		}
		case ADDITIVE -> {
			sm._enableBlend(0);
			sm._blendFuncSeparate(GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE, GlConst.GL_ONE);
		}
		case LIGHTNING -> {
			sm._enableBlend(0);
			sm._blendFuncSeparate(GlConst.GL_SRC_ALPHA, GlConst.GL_ONE, GlConst.GL_SRC_ALPHA, GlConst.GL_ONE);
		}
		case GLINT -> {
			sm._enableBlend(0);
			sm._blendFuncSeparate(GlConst.GL_SRC_COLOR, GlConst.GL_ONE, GlConst.GL_ZERO, GlConst.GL_ONE);
		}
		case CRUMBLING -> {
			sm._enableBlend(0);
			sm._blendFuncSeparate(GlConst.GL_DST_COLOR, GlConst.GL_SRC_COLOR, GlConst.GL_ONE, GlConst.GL_ZERO);
		}
		case TRANSLUCENT -> {
			sm._enableBlend(0);
			sm._blendFuncSeparate(GlConst.GL_SRC_ALPHA, GlConst.GL_ONE_MINUS_SRC_ALPHA, GlConst.GL_ONE, GlConst.GL_ONE_MINUS_SRC_ALPHA);
		}
		}
	}

	private static void setupWriteMask(WriteMask mask) {
		var sm = GlUtil.stateManager();
		sm._depthMask(mask.depth());
		boolean writeColor = mask.color();
		sm._colorMask(writeColor ? ColorTargetState.WRITE_ALL : ColorTargetState.WRITE_NONE);
	}

	public static boolean materialEquals(Material lhs, Material rhs) {
		if (lhs == rhs) {
			return true;
		}

		// Not here because ubershader: useLight, useOverlay, diffuse, fog shader, ambient occlusion
		// Everything in the comparator should be here.
		// @formatter:off
		return lhs.blur() == rhs.blur()
				&& lhs.mipmap() == rhs.mipmap()
				&& lhs.backfaceCulling() == rhs.backfaceCulling()
				&& lhs.polygonOffset() == rhs.polygonOffset()
				&& lhs.depthTest() == rhs.depthTest()
				&& lhs.transparency() == rhs.transparency()
				&& lhs.writeMask() == rhs.writeMask()
				&& lhs.light().source().equals(rhs.light().source())
				&& lhs.texture().equals(rhs.texture())
				&& lhs.cutout().source().equals(rhs.cutout().source())
				&& lhs.shaders().fragmentSource().equals(rhs.shaders().fragmentSource())
				&& lhs.shaders().vertexSource().equals(rhs.shaders().vertexSource());
		// @formatter:on
	}

	public static boolean materialIsAllNonNull(@Nullable Material material) {
		// We do not trust people to give us valid NotNull objects.
		// @formatter:off
		return material != null &&
				material.shaders() != null &&
				material.shaders().fragmentSource() != null &&
				material.shaders().vertexSource() != null &&
				material.fog() != null &&
				material.fog().source() != null &&
				material.cutout() != null &&
				material.cutout().source() != null &&
				material.light() != null &&
				material.light().source() != null &&
				material.texture() != null &&
				material.depthTest() != null &&
				material.transparency() != null &&
				material.writeMask() != null &&
				material.cardinalLightingMode() != null;
		// @formatter:on
	}

	public static int compare(Material lhs, Material rhs) {
		if (lhs == rhs) {
			return 0;
		}

		int cmp;
		cmp = lhs.transparency()
				.compareTo(rhs.transparency());
		if (cmp != 0) {
			return cmp;
		}
		cmp = lhs.light()
				.source()
				.compareTo(rhs.light()
						.source());
		if (cmp != 0) {
			return cmp;
		}
		cmp = lhs.cutout()
				.source()
				.compareTo(rhs.cutout()
						.source());
		if (cmp != 0) {
			return cmp;
		}
		cmp = lhs.shaders()
				.fragmentSource()
				.compareTo(rhs.shaders()
						.fragmentSource());
		if (cmp != 0) {
			return cmp;
		}
		cmp = lhs.shaders()
				.vertexSource()
				.compareTo(rhs.shaders()
						.vertexSource());
		if (cmp != 0) {
			return cmp;
		}
		cmp = lhs.texture()
				.compareTo(rhs.texture());
		if (cmp != 0) {
			return cmp;
		}
		cmp = Boolean.compare(lhs.blur(), rhs.blur());
		if (cmp != 0) {
			return cmp;
		}
		cmp = Boolean.compare(lhs.mipmap(), rhs.mipmap());
		if (cmp != 0) {
			return cmp;
		}
		cmp = Boolean.compare(lhs.backfaceCulling(), rhs.backfaceCulling());
		if (cmp != 0) {
			return cmp;
		}
		cmp = Boolean.compare(lhs.polygonOffset(), rhs.polygonOffset());
		if (cmp != 0) {
			return cmp;
		}
		cmp = lhs.depthTest()
				.compareTo(rhs.depthTest());
		if (cmp != 0) {
			return cmp;
		}
		cmp = lhs.writeMask()
				.compareTo(rhs.writeMask());
		if (cmp != 0) {
			return cmp;
		}
		return 0;
	}
}
