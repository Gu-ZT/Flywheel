package dev.engine_room.flywheel.backend;

import java.io.IOException;

import org.lwjgl.opengl.GL33C;

import com.mojang.blaze3d.platform.NativeImage;

import dev.engine_room.flywheel.backend.gl.GlCompat;
import dev.engine_room.flywheel.backend.gl.GlTextureUnit;
import dev.engine_room.flywheel.backend.gl.GlUtil;
import dev.engine_room.flywheel.lib.util.IdentifierUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public class NoiseTextures {
	public static final Identifier NOISE_TEXTURE = IdentifierUtil.id("textures/flywheel/noise/blue.png");

	public static int BLUE_NOISE_ID = -1;

	public static void reload(ResourceManager manager) {
		if (!GlCompat.IS_OPENGL) {
			BLUE_NOISE_ID = -1;
			return;
		}
		if (BLUE_NOISE_ID != -1) {
			GlUtil.stateManager()._deleteTexture(BLUE_NOISE_ID);
			BLUE_NOISE_ID = -1;
		}
		var optional = manager.getResource(NOISE_TEXTURE);

		if (optional.isEmpty()) {
			return;
		}

		try (var is = optional.get().open(); var image = NativeImage.read(is)) {
			var sm = GlUtil.stateManager();
			BLUE_NOISE_ID = sm._genTexture();

			GlTextureUnit.T0.makeActive();
			sm._bindTexture(BLUE_NOISE_ID);

			GL33C.glPixelStorei(GL33C.GL_UNPACK_ALIGNMENT, 1);
			GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_R8, image.getWidth(), image.getHeight(), 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, image.getPixelBytes());
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_REPEAT);
			GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_REPEAT);

			sm._bindTexture(0);
		} catch (IOException e) {
			FlwBackend.LOGGER.error("Failed to load Flywheel blue noise texture", e);
		}
	}
}
