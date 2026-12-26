package dev.engine_room.flywheel.backend.gl;

import org.lwjgl.opengl.GL33C;

import dev.engine_room.flywheel.backend.gl.buffer.GlBufferType;
import dev.engine_room.flywheel.backend.mixin.GlStateManagerAccessor;

/**
 * Tracks and restores bound GL buffers/VAO/program around Flywheel draws.
 */
public class GlStateTracker {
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

		int activeTexture = ((GlStateManagerAccessor) GlUtil.stateManager()).flywheel$getActiveTexture() + GL33C.GL_TEXTURE0;
		return new State(snapshot, currentVao, currentProgram, activeTexture);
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

	public record State(int[] buffers, int vao, int program, int activeTexture) implements AutoCloseable {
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

			if (program != GlStateTracker.program) {
				GL33C.glUseProgram(program);
				GlStateTracker.program = program;
			}

			GlUtil.stateManager()._activeTexture(activeTexture);
		}

		@Override
		public void close() {
			restore();
		}
	}
}
