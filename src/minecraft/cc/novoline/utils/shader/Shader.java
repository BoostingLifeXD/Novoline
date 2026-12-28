package cc.novoline.utils.shader;

import cc.novoline.Novoline;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public abstract class Shader {
    private int program;
    private final Deque<Integer> previousPrograms = new ArrayDeque<>();
    private final Map<String, Integer> uniformsMap = new HashMap<>();
    private boolean uniformsReady;

    public Shader(final String fragmentShader) {
        String base = "/assets/minecraft/liquidbounce/shader/";
        try {
            program = ShaderProgram.create(ShaderProgram.readSource(base + "vertex.vert"),
                    ShaderProgram.readSource(base + "fragment/" + fragmentShader));
        } catch (IOException | RuntimeException e) {
            Novoline.getLogger().warn("[Shader] Failed to load " + fragmentShader, e);
            return;
        }
        Novoline.getLogger().info("[Shader] Successfully loaded: " + fragmentShader);
    }

    public void startShader() {
        if (program == 0) {
            return;
        }

        int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL11.glPushMatrix();
        previousPrograms.push(previous);
        try {
            GL20.glUseProgram(program);
            if (!uniformsReady) {
                setupUniforms();
                uniformsReady = true;
            }
            updateUniforms();
        } catch (RuntimeException | Error e) {
            if (!uniformsReady) {
                uniformsMap.clear();
            }
            restoreProgram();
            throw e;
        }
    }

    public void stopShader() {
        if (!previousPrograms.isEmpty()) {
            restoreProgram();
        }
    }

    private void restoreProgram() {
        try {
            GL20.glUseProgram(previousPrograms.pop());
        } finally {
            GL11.glPopMatrix();
        }
    }

    public void deleteShader() {
        while (!previousPrograms.isEmpty()) {
            stopShader();
        }
        if (program != 0) {
            GL20.glDeleteProgram(program);
            program = 0;
            uniformsMap.clear();
        }
    }

    public abstract void setupUniforms();

    public abstract void updateUniforms();

    public void setUniform(final String uniformName, final int location) {
        uniformsMap.put(uniformName, location);
    }

    public void setupUniform(final String uniformName) {
        if (program != 0) {
            setUniform(uniformName, GL20.glGetUniformLocation(program, uniformName));
        }
    }

    public int getUniform(final String uniformName) {
        return uniformsMap.getOrDefault(uniformName, -1);
    }

    public int getProgramId() {
        return program;
    }
}
