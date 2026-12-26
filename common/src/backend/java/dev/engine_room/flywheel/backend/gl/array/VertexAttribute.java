package dev.engine_room.flywheel.backend.gl.array;

import org.lwjgl.opengl.GL33C;

public sealed interface VertexAttribute {
	int byteWidth();

	enum Type {
		FLOAT(java.lang.Float.BYTES, GL33C.GL_FLOAT),
		UBYTE(Byte.BYTES, GL33C.GL_UNSIGNED_BYTE),
		BYTE(Byte.BYTES, GL33C.GL_BYTE),
		USHORT(Short.BYTES, GL33C.GL_UNSIGNED_SHORT),
		SHORT(Short.BYTES, GL33C.GL_SHORT),
		UINT(Integer.BYTES, GL33C.GL_UNSIGNED_INT),
		INT(Integer.BYTES, GL33C.GL_INT),
		;

		private final int size;
		private final int glEnum;

		Type(int size, int glEnum) {
			this.size = size;
			this.glEnum = glEnum;
		}

		public int size() {
			return size;
		}

		public int glEnum() {
			return glEnum;
		}
	}

	/**
	 * A bindable attribute in a vertex array.
	 *
	 * @param type       The type of the attribute, e.g. GL_FLOAT.
	 * @param size       The number of components in the attribute, e.g. 3 for a vec3.
	 * @param normalized Whether the data is normalized.
	 */
	record Float(Type type, int size, boolean normalized) implements VertexAttribute {
		@Override
		public int byteWidth() {
			return size * type.size();
		}
	}

	/**
	 * A bindable attribute in a vertex array.
	 *
	 * @param type The type of the attribute, e.g. GL_INT.
	 * @param size The number of components in the attribute, e.g. 3 for a vec3.
	 */
	record Int(Type type, int size) implements VertexAttribute {
		@Override
		public int byteWidth() {
			return size * type.size();
		}
	}
}
