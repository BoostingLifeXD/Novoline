package cc.novoline.utils.shader;

import org.lwjgl.opengl.ContextCapabilities;
import org.lwjgl.opengl.GLContext;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import static org.lwjgl.opengl.GL20.*;

public class GLSLSandboxShader {
    // Menu screens are recreated repeatedly. Share their programs for the life of the GL context.
    private static final Map<ContextCapabilities, Map<String, Program>> PROGRAMS = new WeakHashMap<>();
    private final Program program;

    public GLSLSandboxShader(String fragmentShaderLocation) throws IOException {
        Map<String, Program> programs = PROGRAMS.computeIfAbsent(GLContext.getCapabilities(), key -> new HashMap<>());
        Program cached = programs.get(fragmentShaderLocation);
        if (cached == null) {
            cached = new Program(fragmentShaderLocation);
            programs.put(fragmentShaderLocation, cached);
        }
        this.program = cached;
    }

    public void useShader(int width, int height, float mouseX, float mouseY, float time) {
        width = Math.max(1, width);
        height = Math.max(1, height);
        glUseProgram(program.id);
        glUniform2f(program.resolution, width, height);
        glUniform2f(program.mouse, mouseX / width, 1.0f - mouseY / height);
        glUniform1f(program.time, time);
    }

    private static final class Program {
        private final int id;
        private final int time;
        private final int mouse;
        private final int resolution;

        private Program(String path) throws IOException {
            id = ShaderProgram.create(null, ShaderProgram.readSource(path));
            try {
                time = glGetUniformLocation(id, "time");
                mouse = glGetUniformLocation(id, "mouse");
                resolution = glGetUniformLocation(id, "resolution");
            } catch (RuntimeException | Error e) {
                glDeleteProgram(id);
                throw e;
            }
        }
    }
}
