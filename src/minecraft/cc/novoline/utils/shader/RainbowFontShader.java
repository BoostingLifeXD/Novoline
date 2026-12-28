package cc.novoline.utils.shader;

public class RainbowFontShader extends RainbowShaderBase {
    public static RainbowFontShader INSTANCE = new RainbowFontShader();

    public RainbowFontShader() {
        super("rainbow_font_shader.frag");
    }

    public static RainbowFontShader begin(boolean enable, float x, float y, float offset) {
        INSTANCE.startShader(enable, x, y, offset);
        return INSTANCE;
    }
}
