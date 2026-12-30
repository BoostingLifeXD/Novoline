package net.minecraft.client.audio;

import net.minecraft.util.ResourceLocation;

import java.net.URL;

public final class SoundResourceTest {
    public static void main(String[] args) {
        ResourceLocation bad = new ResourceLocation("//[invalid", "sounds/broken.ogg");
        if (SoundManager.getURLForSoundResource(bad) != null) {
            throw new AssertionError("malformed URL should skip playback");
        }
        URL url = SoundManager.getURLForSoundResource(new ResourceLocation("example:sounds/ok.ogg"));
        if (!"mcsounddomain:example:sounds/ok.ogg".equals(url.toString())) {
            throw new AssertionError("valid resource URL changed");
        }
        System.out.println("PASS malformed sound recovery");
    }
}
