package cc.novoline.utils.shader;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL20;

public class MyauOutlineShader extends MyauShader {
    private static final String shader = String.join(
            "\n",
            "#version 120",
            "uniform sampler2D texture;",
            "uniform vec2 size;",
            "uniform float radius;",
            "void main(void) {",
            "vec4 xy = texture2D(texture, gl_TexCoord[0].xy);",
            "gl_FragColor = vec4(0.0);",
            "if(xy.a == 0.0) {",
            "for (float x = -radius; x <= radius; x++) {",
            "for (float y = -radius; y <= radius; y++) {",
            "vec4 color = texture2D(texture, gl_TexCoord[0].xy + vec2(size.x * x, size.y * y));",
            "if (color.a != 0.0) {",
            "gl_FragColor = color;",
            "}",
            "}",
            "}",
            "}",
            "}"
    );

    public MyauOutlineShader() {
        super(shader);
    }

    @Override
    public void onLink() {
        this.setUniform("texture");
        this.setUniform("size");
        this.setUniform("radius");
    }

    @Override
    public void onUse() {
        bindAndUpdate(() -> {
            GL20.glUniform1i(getUniformLocationCached("texture"), 0);
            float invW = 1.0f / Math.max(1, Minecraft.getInstance().displayWidth);
            float invH = 1.0f / Math.max(1, Minecraft.getInstance().displayHeight);
            GL20.glUniform2f(getUniformLocationCached("size"), invW, invH);
            GL20.glUniform1f(getUniformLocationCached("radius"), 2.0f);
        });
    }
}
