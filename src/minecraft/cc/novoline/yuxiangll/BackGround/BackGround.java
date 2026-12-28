package cc.novoline.yuxiangll.BackGround;

/**
 * @author yuxiangll
 * @package cc.novoline.yuxiangll.BackGround
 * don't mind
 * @date 2023/7/17 14:09
 */

import org.lwjgl.opengl.GL20;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class BackGround {

    private static final String VERTEX_SHADER_LOCATION = "/assets/minecraft/background/passthrough.vsh";
    private final int programId;
    private final int timeUniform;
    private final int mouseUniform;
    private final int resolutionUniform;
    private boolean deleted;

    public BackGround(String fragmentShaderLocation) throws IOException {
        int program = GL20.glCreateProgram();
        int vertexShader = 0;
        int fragmentShader = 0;
        try {
            vertexShader = createResourceShader(VERTEX_SHADER_LOCATION, GL20.GL_VERTEX_SHADER);
            fragmentShader = createResourceShader(fragmentShaderLocation, GL20.GL_FRAGMENT_SHADER);
            GL20.glAttachShader(program, vertexShader);
            GL20.glAttachShader(program, fragmentShader);
            GL20.glLinkProgram(program);

            if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) {
                String infoLog = GL20.glGetProgramInfoLog(program,
                        GL20.glGetProgrami(program, GL20.GL_INFO_LOG_LENGTH));
                throw new IllegalStateException("Shader failed to link: " + infoLog);
            }

            this.programId = program;
            GL20.glUseProgram(program);
            this.timeUniform = GL20.glGetUniformLocation(program, "time");
            this.mouseUniform = GL20.glGetUniformLocation(program, "mouse");
            this.resolutionUniform = GL20.glGetUniformLocation(program, "resolution");
            GL20.glUseProgram(0);
        } catch (IOException | RuntimeException exception) {
            GL20.glUseProgram(0);
            GL20.glDeleteProgram(program);
            throw exception;
        } finally {
            if (vertexShader != 0) {
                GL20.glDeleteShader(vertexShader);
            }
            if (fragmentShader != 0) {
                GL20.glDeleteShader(fragmentShader);
            }
        }
    }

    public void useShader(int width, int height, float mouseX, float mouseY, float time) {
        if (deleted) {
            throw new IllegalStateException("Shader has been deleted");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Shader dimensions must be positive");
        }

        GL20.glUseProgram(this.programId);
        GL20.glUniform2f(this.resolutionUniform, (float) width, (float) height);
        GL20.glUniform2f(this.mouseUniform, mouseX / (float) width, 1.0F - mouseY / (float) height);
        GL20.glUniform1f(this.timeUniform, time);
    }

    public void delete() {
        if (!deleted) {
            GL20.glDeleteProgram(this.programId);
            deleted = true;
        }
    }

    private int createResourceShader(String resourceLocation, int shaderType) throws IOException {
        if (resourceLocation == null) {
            throw new IOException("Shader resource location is null");
        }

        InputStream inputStream = BackGround.class.getResourceAsStream(resourceLocation);
        if (inputStream == null) {
            throw new IOException("Shader resource not found: " + resourceLocation);
        }

        try (InputStream stream = inputStream) {
            return createShader(stream, shaderType);
        }
    }

    public int createShader(InputStream inputStream, int shaderType) throws IOException {
        String source = this.readStreamToString(inputStream);
        int shader = GL20.glCreateShader(shaderType);
        try {
            GL20.glShaderSource(shader, source);
            GL20.glCompileShader(shader);
            if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
                String infoLog = GL20.glGetShaderInfoLog(shader,
                        GL20.glGetShaderi(shader, GL20.GL_INFO_LOG_LENGTH));
                throw new IllegalStateException("Failed to compile shader: " + infoLog);
            }
            return shader;
        } catch (RuntimeException exception) {
            GL20.glDeleteShader(shader);
            throw exception;
        }
    }

    public String readStreamToString(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            throw new IOException("Shader source stream is null");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[512];

        int read;
        while ((read = inputStream.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, read);
        }

        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

}
