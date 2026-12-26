package dev.engine_room.flywheel.impl.compat;

import org.jspecify.annotations.Nullable;

import dev.engine_room.flywheel.api.visualization.BlockEntityVisualizer;
import dev.engine_room.flywheel.impl.FlwImpl;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SodiumCompat {
	// Sodium API is not yet available for Minecraft 26.4.1; keep stub active=false until Sodium 26.4 releases.
	public static final boolean ACTIVE = false;

	static {
		if (CompatMod.SODIUM.isLoaded) {
			FlwImpl.LOGGER.debug("Detected Sodium (26.4.1 predicate integration disabled pending Sodium 26.4 API)");
		}
	}

	private SodiumCompat() {
	}

	@Nullable
	public static <T extends BlockEntity> Object onSetBlockEntityVisualizer(BlockEntityType<T> type, @Nullable BlockEntityVisualizer<? super T> oldVisualizer, @Nullable BlockEntityVisualizer<? super T> newVisualizer, @Nullable Object predicate) {
		return null;
	}
}
