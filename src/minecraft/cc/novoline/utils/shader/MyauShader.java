package cc.novoline.utils.shader;

import cc.novoline.Novoline;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public abstract class MyauShader {
    private static final String vertex = "#version 120\n" +
            "void main(void) {\n" +
            "gl_TexCoord[0] = gl_MultiTexCoord0;\n" +
            "gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n" +
            "}";
    private final Map<String, Integer> uniformLocations = new HashMap<>();
    private final Deque<Integer> previousPrograms = new ArrayDeque<>();
    protected int programId;

    public MyauShader(String fragment) {
        try {
            programId = ShaderProgram.create(vertex, fragment);
            onLink();
        } catch (RuntimeException e) {
            deleteShader();
            Novoline.getLogger().warn("[Shader] Failed to load " + getClass().getSimpleName(), e);
        } catch (Error e) {
            deleteShader();
            throw e;
        }
    }

    public int getUniformLocationCached(String name) {
        return uniformLocations.getOrDefault(name, -1);
    }

    public void setUniform(String name) {
        if (programId != 0) {
            uniformLocations.put(name, GL20.glGetUniformLocation(programId, name));
        }
    }

    public abstract void onLink();

    public abstract void onUse();

    public void use() {
        onUse();
    }

    protected final void bindAndUpdate(Runnable updateUniforms) {
        if (programId == 0) {
            return;
        }
        previousPrograms.push(GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM));
        try {
            GL20.glUseProgram(programId);
            updateUniforms.run();
        } catch (RuntimeException | Error e) {
            stop();
            throw e;
        }
    }

    public void stop() {
        if (!previousPrograms.isEmpty()) {
            GL20.glUseProgram(previousPrograms.pop());
        }
    }

    public void deleteShader() {
        while (!previousPrograms.isEmpty()) {
            stop();
        }
        if (programId != 0) {
            GL20.glDeleteProgram(programId);
            programId = 0;
            uniformLocations.clear();
        }
    }
}
