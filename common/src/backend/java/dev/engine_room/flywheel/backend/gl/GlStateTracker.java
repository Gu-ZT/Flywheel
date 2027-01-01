package dev.engine_room.flywheel.backend.gl;

import org.lwjgl.opengl.GL33C;

import dev.engine_room.flywheel.backend.extension.GlCommandEncoderExtension;
import dev.engine_room.flywheel.backend.gl.buffer.GlBufferType;
import dev.engine_room.flywheel.backend.mixin.GlStateManagerAccessor;

/**
 * Tracks and restores bound GL buffers/VAO/program/FBO/UBO/samplers around Flywheel draws.
 */
public class GlStateTracker {
	private static final int SAVED_UBO_SLOTS = 5;
	private static final int SAVED_SAMPLER_SLOTS = 10;

	private static final int[] BUFFERS = new int[GlBufferType.values().length];
	private static int vao;
	private static int program;

	public static int getBuffer(GlBufferType type) {
		return BUFFERS[type.ordinal()];
	}

	public static int getVertexArray() {
		return vao;
	}

	public static int getProgram() {
		return program;
	}

	public static void _setBuffer(GlBufferType type, int id) {
		BUFFERS[type.ordinal()] = id;
	}

	public static void _setVertexArray(int id) {
		vao = id;
	}

	public static void _setProgram(int id) {
		program = id;
	}

	public static State getRestoreState() {
		int currentVao = GL33C.glGetInteger(GL33C.GL_VERTEX_ARRAY_BINDING);
		int currentProgram = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
		vao = currentVao;
		program = currentProgram;

		GlBufferType[] values = GlBufferType.values();
		int[] snapshot = new int[values.length];
		for (int i = 0; i < values.length; i++) {
			GlBufferType type = values[i];
			if (type == GlBufferType.ARRAY_BUFFER || type == GlBufferType.UNIFORM_BUFFER) {
				int bound = GL33C.glGetInteger(type.glBindingEnum);
				BUFFERS[i] = bound;
				snapshot[i] = bound;
			} else {
				snapshot[i] = BUFFERS[i];
			}
		}

		int readFbo = GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
		int drawFbo = GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);

		int[] uboBindings = new int[SAVED_UBO_SLOTS];
		long[] uboStarts = new long[SAVED_UBO_SLOTS];
		long[] uboSizes = new long[SAVED_UBO_SLOTS];
		for (int i = 0; i < SAVED_UBO_SLOTS; i++) {
			uboBindings[i] = GL33C.glGetIntegeri(GL33C.GL_UNIFORM_BUFFER_BINDING, i);
			uboStarts[i] = GL33C.glGetInteger64i(GL33C.GL_UNIFORM_BUFFER_START, i);
			uboSizes[i] = GL33C.glGetInteger64i(GL33C.GL_UNIFORM_BUFFER_SIZE, i);
		}

		int[] samplers = new int[SAVED_SAMPLER_SLOTS];
		for (int i = 0; i < SAVED_SAMPLER_SLOTS; i++) {
			samplers[i] = GL33C.glGetIntegeri(GL33C.GL_SAMPLER_BINDING, i);
		}

		int activeTexture = ((GlStateManagerAccessor) GlUtil.stateManager()).flywheel$getActiveTexture() + GL33C.GL_TEXTURE0;
		return new State(snapshot, currentVao, currentProgram, activeTexture, readFbo, drawFbo, uboBindings, uboStarts, uboSizes, samplers);
	}

	public static void bindVao(int newVao) {
		if (newVao != GlStateTracker.vao) {
			GL33C.glBindVertexArray(newVao);
			GlStateTracker.vao = newVao;
		}
	}

	public static void bindBuffer(GlBufferType type, int buffer) {
		if (BUFFERS[type.ordinal()] != buffer || type == GlBufferType.ELEMENT_ARRAY_BUFFER) {
			GL33C.glBindBuffer(type.glEnum, buffer);
			BUFFERS[type.ordinal()] = buffer;
		}
	}

	public static void useProgram(int newProgram) {
		if (newProgram != GlStateTracker.program) {
			GL33C.glUseProgram(newProgram);
			GlStateTracker.program = newProgram;
		}
	}

	public record State(
			int[] buffers,
			int vao,
			int program,
			int activeTexture,
			int readFbo,
			int drawFbo,
			int[] uboBindings,
			long[] uboStarts,
			long[] uboSizes,
			int[] samplers
	) implements AutoCloseable {
		public void restore() {
			if (vao != GlStateTracker.vao) {
				GL33C.glBindVertexArray(vao);
				GlStateTracker.vao = vao;
			}

			GlBufferType[] values = GlBufferType.values();

			for (int i = 0; i < values.length; i++) {
				if (buffers[i] != GlStateTracker.BUFFERS[i] && values[i] != GlBufferType.ELEMENT_ARRAY_BUFFER) {
					GL33C.glBindBuffer(values[i].glEnum, buffers[i]);
					GlStateTracker.BUFFERS[i] = buffers[i];
				}
			}

			for (int i = 0; i < uboBindings.length; i++) {
				if (uboBindings[i] != 0 && uboSizes[i] > 0) {
					GL33C.glBindBufferRange(GL33C.GL_UNIFORM_BUFFER, i, uboBindings[i], uboStarts[i], uboSizes[i]);
				} else {
					GL33C.glBindBufferBase(GL33C.GL_UNIFORM_BUFFER, i, uboBindings[i]);
				}
			}

			for (int i = 0; i < samplers.length; i++) {
				GL33C.glBindSampler(i, samplers[i]);
			}

			if (program != GlStateTracker.program) {
				GL33C.glUseProgram(program);
				GlStateTracker.program = program;
			}

			var sm = GlUtil.stateManager();
			if (readFbo == drawFbo) {
				sm._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, drawFbo);
			} else {
				sm._glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, readFbo);
				sm._glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, drawFbo);
			}
			sm._activeTexture(activeTexture);

			if (GlUtil.getGlDevice().createCommandEncoder() instanceof GlCommandEncoderExtension ext) {
				ext.flywheel$invalidatePipelineCache();
			}
		}

		@Override
		public void close() {
			restore();
		}
	}
}
