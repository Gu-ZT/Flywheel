package dev.engine_room.flywheel.impl;

import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.anvilcraft.lib.v2.config.BoundedDiscrete;
import dev.anvilcraft.lib.v2.config.CollapsibleObject;
import dev.anvilcraft.lib.v2.config.Comment;
import dev.anvilcraft.lib.v2.config.Config;
import dev.anvilcraft.lib.v2.config.ConfigManager;
import dev.anvilcraft.lib.v2.config.ConfigScreenStyle;
import dev.engine_room.flywheel.api.Flywheel;
import dev.engine_room.flywheel.api.backend.Backend;
import dev.engine_room.flywheel.api.backend.BackendManager;
import dev.engine_room.flywheel.backend.BackendConfig;
import dev.engine_room.flywheel.backend.compile.LightSmoothness;
import net.minecraft.IdentifierException;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

public class NeoForgeFlwConfig implements FlwConfig {
	public static final NeoForgeFlwConfig INSTANCE = new NeoForgeFlwConfig();

	public ClientConfig client = new ClientConfig();
	@Nullable
	private ModConfigSpec clientSpec;

	private NeoForgeFlwConfig() {
	}

	public void registerSpecs(ModContainer context) {
		this.client = ConfigManager.register(Flywheel.ID, ClientConfig::new);
		IEventBus modEventBus = context.getEventBus();
		if (modEventBus != null) {
			modEventBus.addListener((ModConfigEvent.Loading event) -> captureSpec(event.getConfig()));
			modEventBus.addListener((ModConfigEvent.Reloading event) -> captureSpec(event.getConfig()));
		}
	}

	private void captureSpec(ModConfig config) {
		if (config.getModId().equals(Flywheel.ID) && config.getType() == ModConfig.Type.CLIENT && config.getSpec() instanceof ModConfigSpec spec) {
			this.clientSpec = spec;
		}
	}

	@SuppressWarnings("unchecked")
	private <T> void persistValue(List<String> path, T value) {
		ModConfigSpec spec = this.clientSpec;
		if (spec != null && spec.isLoaded()) {
			ModConfigSpec.ConfigValue<T> configValue = spec.getValues().get(path);
			if (configValue != null) {
				configValue.set(value);
				spec.save();
			}
		}
	}

	@Override
	public Backend backend() {
		Backend backend = parseBackend(client.backend);
		if (backend == null) {
			client.backend = DEFAULT_BACKEND_STR;
			backend = BackendManager.defaultBackend();
		}

		return backend;
	}

	public void setBackend(String backendStr) {
		client.backend = backendStr;
		persistValue(List.of("backend"), backendStr);
	}

	@Nullable
	private static Backend parseBackend(String value) {
		if (value == null || value.equals(DEFAULT_BACKEND_STR)) {
			return BackendManager.defaultBackend();
		}

		Identifier backendId;
		try {
			backendId = Identifier.parse(value);
		} catch (IdentifierException e) {
			FlwImpl.CONFIG_LOGGER.warn("'backend' value '{}' is not a valid resource id", value);
			return null;
		}

		Backend backend = Backend.REGISTRY.get(backendId);
		if (backend == null) {
			FlwImpl.CONFIG_LOGGER.warn("Backend with ID '{}' is not registered", backendId);
			return null;
		}

		return backend;
	}

	@Override
	public boolean limitUpdates() {
		return client.limitUpdates;
	}

	public void setLimitUpdates(boolean value) {
		client.limitUpdates = value;
		persistValue(List.of("limit_updates"), value);
	}

	@Override
	public int workerThreads() {
		return client.workerThreads;
	}

	@Override
	public BackendConfig backendConfig() {
		return client.flwBackends;
	}

	public LightSmoothness lightSmoothness() {
		return client.flwBackends.lightSmoothness();
	}

	public void setLightSmoothness(LightSmoothness value) {
		client.flwBackends.lightSmoothness = value;
		persistValue(List.of("flw_backends", "light_smoothness"), value);
	}

	@Config(name = Flywheel.ID, type = ModConfig.Type.CLIENT, screenStyle = ConfigScreenStyle.SIDEBAR)
	public static class ClientConfig {
		@Comment("Select the backend to use. Set to \"DEFAULT\" to let Flywheel decide.")
		public String backend = DEFAULT_BACKEND_STR;

		@Comment("Enable or disable instance update limiting with distance.")
		public boolean limitUpdates = true;

		@Comment("The number of worker threads to use. Set to -1 to let Flywheel decide. Set to 0 to disable parallelism. Requires a game restart to take effect.")
		@BoundedDiscrete(min = -1, max = 256)
		public int workerThreads = -1;

		@CollapsibleObject
		@Comment("Config options for Flywheel's built-in backends.")
		public NeoForgeBackendConfig flwBackends = new NeoForgeBackendConfig();
	}

	public static class NeoForgeBackendConfig implements BackendConfig {
		@Comment("How smooth Flywheel's shader-based lighting should be. May have a large performance impact.")
		public LightSmoothness lightSmoothness = LightSmoothness.SMOOTH;

		@Override
		public LightSmoothness lightSmoothness() {
			return lightSmoothness != null ? lightSmoothness : LightSmoothness.SMOOTH;
		}
	}
}
