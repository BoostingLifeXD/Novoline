package cc.novoline.utils.shader;

import org.apache.commons.io.IOUtils;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.lwjgl.opengl.GL20.*;

final class ShaderProgram {
    private ShaderProgram() {
    }

    static String readSource(String path) throws IOException {
        try (InputStream stream = ShaderProgram.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new FileNotFoundException(path);
            }
            return IOUtils.toString(stream, StandardCharsets.UTF_8);
        }
    }

    static int create(String vertex, String fragment) {
        int program = glCreateProgram();
        if (program == 0) {
            throw new IllegalStateException("Failed to create shader program");
        }

        int vertexId = 0;
        int fragmentId = 0;
        try {
            if (vertex != null) {
                vertexId = glCreateShader(GL_VERTEX_SHADER);
                compileAndAttach(program, vertexId, vertex);
            }
            fragmentId = glCreateShader(GL_FRAGMENT_SHADER);
            compileAndAttach(program, fragmentId, fragment);
            glLinkProgram(program);
            if (glGetProgrami(program, GL_LINK_STATUS) == 0) {
                throw new IllegalStateException("Shader link failed: " + glGetProgramInfoLog(program, 32768));
            }

            if (vertexId != 0) {
                glDetachShader(program, vertexId);
            }
            glDetachShader(program, fragmentId);
            return program;
        } catch (RuntimeException | Error e) {
            glDeleteProgram(program);
            throw e;
        } finally {
            if (vertexId != 0) {
                glDeleteShader(vertexId);
            }
            if (fragmentId != 0) {
                glDeleteShader(fragmentId);
            }
        }
    }

    private static void compileAndAttach(int program, int shader, String source) {
        if (shader == 0) {
            throw new IllegalStateException("Failed to create shader");
        }
        glShaderSource(shader, source);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == 0) {
            throw new IllegalStateException("Shader compilation failed: " + glGetShaderInfoLog(shader, 32768));
        }
        glAttachShader(program, shader);
    }
}
