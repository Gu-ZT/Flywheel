package dev.engine_room.flywheel.impl.mixin;

import java.util.Iterator;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.google.common.collect.Iterators;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.visualization.VisualizationHelper;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;

@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
	@ModifyExpressionValue(method = "extractVisibleEntities", at = @At(value = "INVOKE", target = "Ljava/lang/Iterable;iterator()Ljava/util/Iterator;"))
	private Iterator<Entity> flywheel$decideNotToRenderEntity(Iterator<Entity> entities) {
		return Iterators.filter(entities, entity -> !(VisualizationManager.supportsVisualization(entity.level()) && VisualizationHelper.skipVanillaRender(entity)));
	}
}
