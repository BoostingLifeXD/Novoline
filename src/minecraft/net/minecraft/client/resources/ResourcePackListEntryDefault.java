package net.minecraft.client.resources;

import com.google.gson.JsonParseException;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.data.PackMetadataSection;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.image.BufferedImage;
import java.io.IOException;

public class ResourcePackListEntryDefault extends ResourcePackListEntry {

    private static final Logger LOGGER = LogManager.getLogger();

    private final IResourcePack field_148320_d;
    private final ResourceLocation resourcePackIcon;

    public ResourcePackListEntryDefault(GuiScreenResourcePacks resourcePacksGUIIn) {
        super(resourcePacksGUIIn);
        this.field_148320_d = this.mc.getResourcePackRepository().rprDefaultResourcePack;
        DynamicTexture dynamictexture = null;

        try {
            // The default pack's icon lives at "/pack.png" on the classpath. When that
            // resource is missing getPackImage() returns null rather than throwing,
            // so guard against it explicitly instead of NPE-ing inside DynamicTexture.
            BufferedImage packImage = this.field_148320_d.getPackImage();

            if (packImage != null) {
                dynamictexture = new DynamicTexture(packImage);
            } else {
                LOGGER.warn("Default resource pack is missing its pack.png; falling back to the missing texture");
            }
        } catch (IOException e) {
            LOGGER.warn("Couldn't load default resource pack icon", e);
        } catch (RuntimeException e) {
            LOGGER.warn("Couldn't build default resource pack icon texture", e);
        }

        if (dynamictexture == null) {
            // "unknown_pack" is a real texture shipped with the client, so binding it
            // always succeeds even when the pack.png resource is absent.
            this.resourcePackIcon = new ResourceLocation("textures/misc/unknown_pack.png");
        } else {
            this.resourcePackIcon = this.mc.getTextureManager().getDynamicTextureLocation("texturepackicon", dynamictexture);
        }
    }

    protected int func_183019_a() {
        return 1;
    }

    protected String func_148311_a() {
        try {
            final PackMetadataSection packmetadatasection = this.field_148320_d.getPackMetadata(this.mc.getResourcePackRepository().rprMetadataSerializer, "pack");

            if (packmetadatasection != null) {
                return packmetadatasection.getPackDescription().getFormattedText();
            }
        } catch (JsonParseException | IOException e) {
            LOGGER.error("Couldn't load metadata info", e);
        }

        return EnumChatFormatting.RED + "Missing " + "pack.mcmeta" + " :(";
    }

    protected boolean func_148309_e() {
        return false;
    }

    protected boolean func_148308_f() {
        return false;
    }

    protected boolean func_148314_g() {
        return false;
    }

    protected boolean func_148307_h() {
        return false;
    }

    protected String func_148312_b() {
        return "Default";
    }

    protected void func_148313_c() {
        this.mc.getTextureManager().bindTexture(this.resourcePackIcon);
    }

    protected boolean func_148310_d() {
        return false;
    }

}
