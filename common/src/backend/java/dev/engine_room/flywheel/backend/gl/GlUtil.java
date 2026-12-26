package dev.engine_room.flywheel.backend.gl;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;

import dev.engine_room.flywheel.backend.mixin.GpuDeviceAccessor;

public class GlUtil {
	@Nullable
	public static GlDevice getGlDeviceOrNull() {
		GpuDevice device = RenderSystem.tryGetDevice();
		if (device instanceof FrontendGpuDevice frontend) {
			GpuDeviceBackend backend = ((GpuDeviceAccessor) frontend).flywheel$getBackend();
			if (backend instanceof GlDevice glDevice) {
				return glDevice;
			}
		}
		return null;
	}

	public static boolean isOpenGlBackend() {
		return getGlDeviceOrNull() != null;
	}

	public static GlDevice getGlDevice() {
		GlDevice glDevice = getGlDeviceOrNull();
		if (glDevice == null) {
			throw new IllegalStateException("Active Renderpearl GPU backend is not OpenGL");
		}
		return glDevice;
	}

	public static GlStateManager stateManager() {
		return getGlDevice().stateManager();
	}
}
