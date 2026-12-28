package cc.novoline.modules.visual;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.Render3DEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.PlayerManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.utils.RenderUtils;
import net.minecraft.entity.player.EntityPlayer;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.opengl.GL11;

public class Tracers extends AbstractModule {

    @Property("only-tar")
    BooleanProperty only_tar = PropertyFactory.booleanFalse();

    public Tracers(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Tracers", EnumModuleType.VISUALS);
        Manager.put(new Setting("TC_ONLY_TAR", "Targets Only", SettingType.CHECKBOX, this, only_tar));
    }

    @EventTarget
    public void on3DRender(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;
        boolean bobbing = mc.gameSettings.viewBobbing;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            mc.gameSettings.viewBobbing = false;
            mc.entityRenderer.setupCameraTransform(event.getPartialTicks(), 2);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);

            for (EntityPlayer player : mc.world.getPlayerEntities()) {
                if (!player.isEntityAlive() || player == mc.player || player.isInvisible()) continue;
                boolean target = novoline.getPlayerManager().hasType(player.getName(), PlayerManager.EnumPlayerType.TARGET);
                if (only_tar.get() && !target) continue;
                final double posX = player.lastTickPosX + (player.posX - player.lastTickPosX) * event.getPartialTicks() - mc.getRenderManager().renderPosX;
                final double posY = player.lastTickPosY + (player.posY - player.lastTickPosY) * event.getPartialTicks() - mc.getRenderManager().renderPosY;
                final double posZ = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * event.getPartialTicks() - mc.getRenderManager().renderPosZ;
                double[] color = target ? new double[]{1.0D, 0.0D, 0.0D} : new double[]{1.0D, 1.0D, 1.0D};
                RenderUtils.drawLine(player, color, posX, posY + player.getEyeHeight(), posZ);
            }
        } finally {
            mc.gameSettings.viewBobbing = bobbing;
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}