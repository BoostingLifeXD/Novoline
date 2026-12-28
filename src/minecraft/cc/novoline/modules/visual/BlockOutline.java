package cc.novoline.modules.visual;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.Render3DEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.utils.RenderUtils;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;

import java.awt.*;

public class BlockOutline extends AbstractModule {

    public BlockOutline(@NotNull ModuleManager moduleManager) {
        super(moduleManager, "BlocksOutline","Blocks Outline",EnumModuleType.VISUALS,"Outlines the block you're looking at");
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || mc.world == null) return;

        BlockPos pos = hit.getBlockPos();
        if (pos == null) return;
        Block block = mc.world.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(mc.world, pos);
        AxisAlignedBB bounds = block.getSelectedBoundingBox(mc.world, pos);
        if (bounds == null) return;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_HINT_BIT | GL11.GL_LIGHTING_BIT
                | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        RenderUtils.pre3D();
        try {
            RenderUtils.setColor(new Color(152, 217, 0));
            GL11.glLineWidth(1);
            RenderGlobal.func_181561_a(bounds.offset(-mc.getRenderManager().renderPosX,
                    -mc.getRenderManager().renderPosY, -mc.getRenderManager().renderPosZ));
        } finally {
            RenderUtils.post3D();
            GL11.glPopAttrib();
        }
    }
}
