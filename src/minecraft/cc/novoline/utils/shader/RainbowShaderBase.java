package cc.novoline.utils.shader;

import org.lwjgl.opengl.GL20;

import java.io.Closeable;
import java.util.ArrayDeque;
import java.util.Deque;

abstract class RainbowShaderBase extends Shader implements Closeable {
    private static final float[] DISABLED = new float[0];
    private final Deque<float[]> previousUniforms = new ArrayDeque<>();
    private float[] uniforms = new float[3];

    RainbowShaderBase(String fragment) {
        super(fragment);
    }

    final void startShader(boolean enabled, float x, float y, float offset) {
        if (getProgramId() == 0) {
            return;
        }
        if (!enabled) {
            // begin(false) still returns the singleton, so its close must spare the outer scope.
            if (!previousUniforms.isEmpty()) {
                previousUniforms.push(DISABLED);
            }
            return;
        }

        float[] previous = uniforms;
        uniforms = new float[]{x, y, offset};
        try {
            super.startShader();
            previousUniforms.push(previous);
        } catch (RuntimeException | Error e) {
            uniforms = previous;
            throw e;
        }
    }

    @Override
    public void startShader() {
        startShader(true, uniforms[0], uniforms[1], uniforms[2]);
    }

    @Override
    public void stopShader() {
        if (previousUniforms.isEmpty()) {
            return;
        }
        float[] previous = previousUniforms.pop();
        if (previous == DISABLED) {
            return;
        }
        try {
            if (!previousUniforms.isEmpty()) {
                uniforms = previous;
                updateUniforms();
            }
        } finally {
            super.stopShader();
        }
    }

    @Override
    public void setupUniforms() {
        setupUniform("offset");
        setupUniform("strength");
    }

    @Override
    public void updateUniforms() {
        GL20.glUniform2f(getUniform("strength"), uniforms[0], uniforms[1]);
        GL20.glUniform1f(getUniform("offset"), uniforms[2]);
    }

    @Override
    public void close() {
        stopShader();
    }
}
