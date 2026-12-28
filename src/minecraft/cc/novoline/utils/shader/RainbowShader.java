package cc.novoline.utils.shader;

public class RainbowShader extends RainbowShaderBase {
    public static RainbowShader INSTANCE = new RainbowShader();

    public RainbowShader() {
        super("rainbow_shader.frag");
    }

    public static RainbowShader begin(boolean enable, float x, float y, float offset) {
        INSTANCE.startShader(enable, x, y, offset);
        return INSTANCE;
    }
}
