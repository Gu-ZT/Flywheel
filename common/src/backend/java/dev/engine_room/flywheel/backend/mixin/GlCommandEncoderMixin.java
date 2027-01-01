package dev.engine_room.flywheel.backend.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.mojang.renderpearl.backend.opengl.GlCommandEncoder;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;

import dev.engine_room.flywheel.backend.extension.GlCommandEncoderExtension;

@Mixin(GlCommandEncoder.class)
abstract class GlCommandEncoderMixin implements GlCommandEncoderExtension {
	@Shadow
	@Nullable
	private GlRenderPipeline lastPipeline;

	@Override
	public void flywheel$invalidatePipelineCache() {
		this.lastPipeline = null;
	}
}
