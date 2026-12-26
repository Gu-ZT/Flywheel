package dev.engine_room.flywheel.backend.gl.shader;

import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL46C;

public enum ShaderType {
	VERTEX("vertex", "VERTEX_SHADER", "vert", GL33C.GL_VERTEX_SHADER),
	FRAGMENT("fragment", "FRAGMENT_SHADER", "frag", GL33C.GL_FRAGMENT_SHADER),
	COMPUTE("compute", "COMPUTE_SHADER", "glsl", GL46C.GL_COMPUTE_SHADER),
	;

	public final String name;
	public final String define;
	public final String extension;
	public final int glEnum;

	ShaderType(String name, String define, String extension, int glEnum) {
		this.name = name;
		this.define = define;
		this.extension = extension;
		this.glEnum = glEnum;
	}
}
