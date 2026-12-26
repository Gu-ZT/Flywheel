package dev.engine_room.flywheel.impl.compat;

import java.lang.reflect.Method;

import org.jspecify.annotations.Nullable;

import dev.anvilcraft.lib.v2.rendering.integration.IrisSupport;
import dev.engine_room.flywheel.impl.FlwImpl;

public final class IrisCompat {
	public static final boolean ACTIVE = IrisSupport.isIrisPresent();

	@Nullable
	private static final Method GET_INSTANCE;
	@Nullable
	private static final Method IS_RENDERING_SHADOW_PASS;

	static {
		Method getInstance = null;
		Method isShadowPass = null;
		if (ACTIVE) {
			FlwImpl.LOGGER.debug("Detected Iris (via AnvilLib IrisSupport)");
			try {
				Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
				getInstance = apiClass.getMethod("getInstance");
				isShadowPass = apiClass.getMethod("isRenderingShadowPass");
			} catch (Throwable t) {
				FlwImpl.LOGGER.debug("IrisApi reflection lookup failed for shadow pass check", t);
			}
		}
		GET_INSTANCE = getInstance;
		IS_RENDERING_SHADOW_PASS = isShadowPass;
	}

	private IrisCompat() {
	}

	public static boolean isShaderPackInUse() {
		return ACTIVE && IrisSupport.isShaderEnabled();
	}

	public static boolean isRenderingShadowPass() {
		if (!ACTIVE || GET_INSTANCE == null || IS_RENDERING_SHADOW_PASS == null) {
			return false;
		}
		try {
			Object instance = GET_INSTANCE.invoke(null);
			return Boolean.TRUE.equals(IS_RENDERING_SHADOW_PASS.invoke(instance));
		} catch (Throwable t) {
			return false;
		}
	}
}
