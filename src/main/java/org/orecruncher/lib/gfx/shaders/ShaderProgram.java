/*
 * Licensed under the MIT License (MIT).
 *
 * Copyright (c) OreCruncher
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

package org.orecruncher.lib.gfx.shaders;

import java.nio.FloatBuffer;

import org.apache.commons.lang3.StringUtils;
import org.lwjgl.opengl.ARBFragmentShader;
import org.lwjgl.opengl.ARBShaderObjects;
import org.lwjgl.opengl.ARBVertexShader;
import org.lwjgl.opengl.GL11;
import org.orecruncher.lib.Color;
import org.orecruncher.lib.io.Streams;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;

public class ShaderProgram {

	protected final String name;
	protected int programId = 0;
	protected boolean isDrawing = false;

	protected int textureIndex = 0;

	// Each uniform's location, looked up once (it was asked of the driver at every set, every frame); -1 where the
	// shaders declare one the driver left out, as unused
	private static final int UNKNOWN = Integer.MIN_VALUE;
	private final Object2IntOpenHashMap<String> uniforms = new Object2IntOpenHashMap<>();
	private String source = "";

	public ShaderProgram(final String name) {
		if (StringUtils.isEmpty(name))
			this.name = "UNKNOWN";
		else
			this.name = name;
	}

	protected void initialize(final String vertexSrc, final String fragmentSrc) throws ShaderException {

		this.uniforms.clear();
		this.uniforms.defaultReturnValue(UNKNOWN);
		this.source = vertexSrc + "\n" + fragmentSrc;

		// What fails on the way is deleted, not left in the driver; the shader objects go once linked
		int vertShader = 0;
		int fragShader = 0;
		int program = 0;
		try {
			vertShader = createShader(vertexSrc, ARBVertexShader.GL_VERTEX_SHADER_ARB);
			fragShader = createShader(fragmentSrc, ARBFragmentShader.GL_FRAGMENT_SHADER_ARB);

			if (vertShader == 0 || fragShader == 0)
				throw new ShaderException(this.name, "Unable to intialize shader!");

			program = ARBShaderObjects.glCreateProgramObjectARB();
			if (program == 0)
				throw new ShaderException(this.name, "Unable to create the program");

			ARBShaderObjects.glAttachObjectARB(program, vertShader);
			ARBShaderObjects.glAttachObjectARB(program, fragShader);

			ARBShaderObjects.glLinkProgramARB(program);
			if (ARBShaderObjects.glGetObjectParameteriARB(program,
					ARBShaderObjects.GL_OBJECT_LINK_STATUS_ARB) == GL11.GL_FALSE) {
				throw new ShaderException(this.name, getLogInfo(program));
			}

			ARBShaderObjects.glValidateProgramARB(program);
			if (ARBShaderObjects.glGetObjectParameteriARB(program,
					ARBShaderObjects.GL_OBJECT_VALIDATE_STATUS_ARB) == GL11.GL_FALSE) {
				throw new ShaderException(this.name, getLogInfo(program));
			}

			ARBShaderObjects.glDetachObjectARB(program, vertShader);
			ARBShaderObjects.glDetachObjectARB(program, fragShader);
			this.programId = program;
			program = 0;
		} finally {
			if (program != 0)
				ARBShaderObjects.glDeleteObjectARB(program);
			if (vertShader != 0)
				ARBShaderObjects.glDeleteObjectARB(vertShader);
			if (fragShader != 0)
				ARBShaderObjects.glDeleteObjectARB(fragShader);
		}
	}

	public final String getName() {
		return this.name;
	}

	public final int getProgramId() {
		return this.programId;
	}

	public final boolean isValid() {
		return this.programId > 0;
	}

	public final void use() throws ShaderException {
		this.use(null);
	}

	// Declares ShaderException as it used to throw one, so callers that catch it still compile
	@SuppressWarnings("RedundantThrows")
	public final void unUse() throws ShaderException {
		// The program's info log isn't an error report: it keeps the link messages, and some drivers write there on
		// success too. initialize checks the link and validate status.
		ARBShaderObjects.glUseProgramObjectARB(0);
	}

	public final void delete() {
		if (isValid()) {
			ARBShaderObjects.glUseProgramObjectARB(0);
			ARBShaderObjects.glDeleteObjectARB(this.programId);
			this.programId = 0;
			this.uniforms.clear();
		}
	}

	public final void use(final IShaderUseCallback callback) throws ShaderException {

		this.textureIndex = 0;
		ARBShaderObjects.glUseProgramObjectARB(this.programId);

		if (callback != null)
			callback.call(this);
	}

	/**
	 * The uniform's location, or -1 where the driver left out one the shaders declare (unused, which drivers decide
	 * differently): setting it does nothing, as GL does with -1. A name the shaders don't declare is an error.
	 */
	protected final int getUniform(final String name) throws ShaderException {
		if (!isValid())
			throw new ShaderException(this.name, "ShaderProgram is not valid!");

		int id = this.uniforms.getInt(name);
		if (id == UNKNOWN) {
			id = ARBShaderObjects.glGetUniformLocationARB(this.programId, name);
			if (id == -1 && !ShaderSources.declaresUniform(this.source, name))
				throw new ShaderException(this.name, String.format("Unknown uniform '%s'", name));
			this.uniforms.put(name, id);
		}
		return id;
	}

	public void set(final String name, final float... value) throws ShaderException {
		if (value.length == 0 || value.length > 4)
			throw new ShaderException(this.name, "Invalid number of elements");

		// The values as they are: a direct buffer was made for each vector, every frame
		final int id = getUniform(name);
		switch (value.length) {
		case 1:
			ARBShaderObjects.glUniform1fARB(id, value[0]);
			break;
		case 2:
			ARBShaderObjects.glUniform2fARB(id, value[0], value[1]);
			break;
		case 3:
			ARBShaderObjects.glUniform3fARB(id, value[0], value[1], value[2]);
			break;
		default:
			ARBShaderObjects.glUniform4fARB(id, value[0], value[1], value[2], value[3]);
			break;
		}
	}

	public void setMatrix4(final String name, final FloatBuffer matrix) throws ShaderException {
		ARBShaderObjects.glUniformMatrix4ARB(getUniform(name), false, matrix);
	}

	public void set(final String name, final Color color) throws ShaderException {
		this.set(name, color, 1.0F);
	}

	public void set(final String name, final Color color, final float alpha) throws ShaderException {
		this.set(name, color.red, color.green, color.blue, alpha);
	}

	public void set(final String name, final Vec3d vector) throws ShaderException {
		this.set(name, (float) vector.x, (float) vector.y, (float) vector.z);
	}

	public void set(final String name, final Vec3i vector) throws ShaderException {
		this.set(name, vector.getX(), vector.getY(), vector.getZ());
	}

	public void set(final String name, final Vec2f vector) throws ShaderException {
		this.set(name, vector.x, vector.y);
	}

	public void set(final String name, final int value) throws ShaderException {
		final int id = getUniform(name);
		ARBShaderObjects.glUniform1iARB(id, value);
	}

	public void set(final String name, final ResourceLocation texture) throws ShaderException {
		final int textureId = this.textureIndex++;
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit + textureId);
		GlStateManager.enableTexture2D();
		Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
		// The sampler named reads the unit bound: it was never told, so every sampler read unit 0. A name that is no
		// uniform is passed over, as it was; the unit is left active, as it always was, for callers that count on it
		if (isValid()) {
			final int id = ARBShaderObjects.glGetUniformLocationARB(this.programId, name);
			if (id != -1)
				ARBShaderObjects.glUniform1iARB(id, textureId);
		}
	}

	protected void initialize(final ResourceLocation vertexResource, final ResourceLocation fragmentResource)
			throws Exception {
		final String vertex = Streams.readResourceAsString(vertexResource);
		final String fragment = Streams.readResourceAsString(fragmentResource);
		this.initialize(vertex, fragment);
	}

	public static ShaderProgram createProgram(final String name, final ResourceLocation vertex,
			final ResourceLocation fragment) throws Exception {
		final ShaderProgram prog = new ShaderProgram(name);
		prog.initialize(vertex, fragment);
		return prog;
	}

	private int createShader(final String src, final int shaderType) throws ShaderException {
		int shader = 0;
		try {
			shader = ARBShaderObjects.glCreateShaderObjectARB(shaderType);

			if (shader == 0)
				return 0;

			ARBShaderObjects.glShaderSourceARB(shader, src);
			ARBShaderObjects.glCompileShaderARB(shader);

			if (ARBShaderObjects.glGetObjectParameteriARB(shader,
					ARBShaderObjects.GL_OBJECT_COMPILE_STATUS_ARB) == GL11.GL_FALSE)
				throw new ShaderException(this.name, getLogInfo(shader));

			return shader;
		} catch (final Exception exc) {
			ARBShaderObjects.glDeleteObjectARB(shader);
			throw exc;
		}
	}

	private static String getLogInfo(final int obj) {
		return ARBShaderObjects.glGetInfoLogARB(obj,
				ARBShaderObjects.glGetObjectParameteriARB(obj, ARBShaderObjects.GL_OBJECT_INFO_LOG_LENGTH_ARB));
	}

	public static interface IShaderUseCallback {
		void call(final ShaderProgram program) throws ShaderException;
	}
}
