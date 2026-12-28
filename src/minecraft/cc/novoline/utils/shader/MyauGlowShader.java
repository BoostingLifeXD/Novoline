package cc.novoline.utils.shader;

import org.lwjgl.opengl.GL20;

import java.awt.*;

public class MyauGlowShader extends MyauShader {
    private static final String shader = String.join(
            "\n",
            "#version 120",
            "uniform sampler2D texture;",
            "uniform vec4 color;",
            "void main() {",
            "vec4 st = texture2D(texture, gl_TexCoord[0].st);",
            "gl_FragColor = vec4(color.rgb, st.a > 0.0 ? color.a : 0.0);",
            "}"
    );

    public MyauGlowShader() {
        super(shader);
    }

    @Override
    public void onLink() {
        this.setUniform("texture");
        this.setUniform("color");
    }

    @Override
    public void onUse() {
        bindAndUpdate(() -> {
            GL20.glUniform1i(getUniformLocationCached("texture"), 0);
            GL20.glUniform4f(getUniformLocationCached("color"), 1.0f, 1.0f, 1.0f, 1.0f);
        });
    }

    public void W(Color color) {
        if (programId == 0) {
            return;
        }
        GL20.glUniform4f(
                this.getUniformLocationCached("color"),
                (float) color.getRed() / 255.0F,
                (float) color.getGreen() / 255.0F,
                (float) color.getBlue() / 255.0F,
                (float) color.getAlpha() / 255.0F
        );
    }
}
